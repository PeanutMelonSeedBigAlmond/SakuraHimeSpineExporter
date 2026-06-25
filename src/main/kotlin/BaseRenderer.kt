import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.g2d.PolygonSpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.utils.ScreenUtils
import com.esotericsoftware.spine.*
import java.io.Closeable
import java.io.File
import java.util.logging.Logger

abstract class BaseRenderer(
    protected val skelFile: File,
    protected val atlasFile: File,
    protected val outputDirectory: File,
    protected val fps: Int
) : AnimationState.AnimationStateListener, Closeable {
    protected var eventListener: GdxRendererEventListener? = null

    protected var width = 0
    protected var height = 0

    private val camera: OrthographicCamera
    private val batch: PolygonSpriteBatch
    private val renderer: SkeletonRenderer

    private val atlas: TextureAtlas
    private val skeleton: Skeleton
    private val state: AnimationState

    private var fbo: FrameBuffer? = null

    private val animations = ArrayDeque<Animation>()
    private var currentRenderingAnimation: Animation? = null

    private var animationDuration = 0f
    private var currentFrame = 0
    private var lastTime = 0f

    private val ffmpegEncoder: FFmpegEncoder
    private var isClosed = false

    private val logger = Logger.getLogger(GdxRenderer::class.java.name)

    init {
        if (!skelFile.exists()) {
            throw IllegalArgumentException("Skeleton file does not exist: ${skelFile.absolutePath}")
        }
        if (!atlasFile.exists()) {
            throw IllegalArgumentException("Atlas file does not exist: ${atlasFile.absolutePath}")
        }
        if (!outputDirectory.exists()) {
            outputDirectory.mkdirs()
        }

        this.ffmpegEncoder = FFmpegEncoder(fps)
        atlas = TextureAtlas(atlasFile.absolutePath)
        batch = PolygonSpriteBatch()
        camera = OrthographicCamera()
        val skeletonData = loadSkeleton(atlas, skelFile)
        skeleton = Skeleton(skeletonData)
        val stateData = AnimationStateData(skeletonData)
        animations.addAll(skeletonData.animations)
        renderer = SkeletonRenderer().apply { premultipliedAlpha = true }
        state = AnimationState(stateData)
    }

    protected abstract fun getViewportParams(
        skeleton: Skeleton,
        state: AnimationState,
        animation: Animation,
        fps: Int
    ): ViewportParams

    /**
     * 开始渲染动画，必须在构造后显式调用
     */
    fun start() {
        startNextAnimation()
    }

    override fun close() {
        if (isClosed) return
        isClosed = true
        this.ffmpegEncoder.close()
        this.fbo?.dispose()
        this.batch.dispose()
        this.atlas.dispose()
    }

    override fun event(entry: AnimationState.TrackEntry, event: Event) {
        eventListener?.onAnimationEvent(entry, event, currentFrame)
        println("Event: name=${entry.animation.name}, time=${event.time}, frame=${currentFrame}")
    }

    private fun startNextAnimation() {
        if (animations.isEmpty()) {
            eventListener?.onRendererComplete(skelFile, atlasFile)
            return
        }

        batch.flush() // 强制刷新批处理缓存，防止在连续渲染动画时，上一个贴图的上下文污染新动画

        val animation = animations.removeFirst()
        currentRenderingAnimation = animation
        animationDuration = animation.duration

        currentFrame = 0
        lastTime = 0f

        state.clearTracks()

        val viewportParams = getViewportParams(skeleton, state, animation, fps)
        width = viewportParams.width.toInt()
        height = viewportParams.height.toInt()

        fbo?.dispose()
        fbo = FrameBuffer(Pixmap.Format.RGBA8888, width, height, false)

        camera.setToOrtho(false, viewportParams.width, viewportParams.height)
        camera.position.set(viewportParams.centerX, viewportParams.centerY, 0f)
        camera.update()
        batch.projectionMatrix = camera.combined

        // 重置骨骼状态用于实际渲染
        skeleton.setToSetupPose()
        skeleton.setSlotsToSetupPose()
        state.clearTracks()
        state.setAnimation(0, animation.name, false)
        state.update(0f)
        state.addListener(this)
        state.apply(skeleton)
        skeleton.updateWorldTransform()

        val spineFileName = atlasFile.nameWithoutExtension
        val outputFile = File(outputDirectory, "${spineFileName}_${animation.name}.mp4")

        logger.info("Starting export: file name: $spineFileName, animation: ${animation.name}, duration: ${animationDuration}s")
        ffmpegEncoder.start(outputFile.absolutePath, width, height)
    }

    fun loop() {
        if (currentRenderingAnimation == null || fbo == null) return

        renderFrame()
        writeFrameToFFmpeg()

        if (isAnimationComplete()) {
            finishCurrentAnimation()
        } else {
            advanceToNextFrame()
        }
    }

    private fun renderFrame() {
        fbo!!.begin()
        ScreenUtils.clear(Color(0f, 0f, 0f, 0f))
        batch.projectionMatrix = camera.combined
        batch.begin()
        renderer.draw(batch, skeleton)
        batch.end()
    }

    private fun writeFrameToFFmpeg() {
        val rawPixmap = Pixmap.createFromFrameBuffer(0, 0, width, height)
        val pixels = rawPixmap.pixels
        ffmpegEncoder.writeFrame(pixels)
        rawPixmap.dispose()
        fbo!!.end()
    }

    private fun isAnimationComplete(): Boolean {
        return currentFrame >= animationDuration * fps
    }

    private fun finishCurrentAnimation() {
        ffmpegEncoder.close()
        state.removeListener(this)
        startNextAnimation()
    }

    private fun advanceToNextFrame() {
        currentFrame++
        val currentTime = currentFrame / fps.toFloat()
        val delta = currentTime - lastTime
        lastTime = currentTime

        state.update(delta)
        state.apply(skeleton)
        skeleton.updateWorldTransform()
    }


    protected fun loadSkeleton(atlas: TextureAtlas, skeletonFile: File): SkeletonData {
        return when (skeletonFile.extension) {
            "skel" -> {
                val binaryData = SkeletonBinary(atlas).also { it.scale = 1f }
                binaryData.readSkeletonData(Gdx.files.internal(skeletonFile.absolutePath))
            }

            "json" -> {
                val jsonData = SkeletonJson(atlas).also { it.scale = 1f }
                jsonData.readSkeletonData(Gdx.files.internal(skeletonFile.absolutePath))
            }

            else -> {
                throw IllegalArgumentException("Unsupported skeleton file format: ${skeletonFile.absolutePath}")
            }
        }
    }


    fun setGdxRendererEventListener(eventListener: GdxRendererEventListener?) {
        this.eventListener = eventListener
    }

    override fun start(entry: AnimationState.TrackEntry) {

    }

    override fun interrupt(entry: AnimationState.TrackEntry) {

    }

    override fun end(entry: AnimationState.TrackEntry) {

    }

    override fun dispose(entry: AnimationState.TrackEntry) {

    }

    override fun complete(entry: AnimationState.TrackEntry) {

    }

    protected data class ViewportParams(
        val width: Float,
        val height: Float,
        val centerX: Float,
        val centerY: Float,
    )
}