import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.esotericsoftware.spine.AnimationState
import com.esotericsoftware.spine.Event
import java.io.File
import java.util.logging.Logger

class ExportApplication(
    workDir: File
) : ApplicationAdapter(), GdxRendererEventListener {
    private val outputDir = File(workDir, "Output")
    private val spineDir = File(workDir, "Spine")
    private val modelFilenames = ArrayDeque<String>()

    private var currentRenderer: BaseRenderer? = null

    private val logger = Logger.getLogger(ExportApplication::class.java.name)

    override fun create() {
        val atlasFiles = spineDir.listFiles { it.extension == "atlas" }
        atlasFiles?.forEach {
            val skelFile = File(spineDir, it.nameWithoutExtension + ".skel")
            if (!skelFile.exists()) return@forEach
            modelFilenames.add(it.nameWithoutExtension)
        }

        if (modelFilenames.isNotEmpty()) {
            if (!outputDir.exists()) {
                outputDir.mkdirs()
            }
        }
    }

    override fun render() {
        if (currentRenderer == null) {
            if (modelFilenames.isEmpty()) {
                logger.info("All models have been processed. Exiting application.")
                Gdx.app.exit()
                return
            }

            val filename = modelFilenames.removeFirst()
            currentRenderer = /*GdxRenderer(
                File(spineDir, "$filename.skel"),
                File(spineDir, "$filename.atlas"),
                outputDir,
                30
            )*/
                GdxCropRenderer(
                    File(spineDir, "$filename.skel"),
                    File(spineDir, "$filename.atlas"),
                    outputDir,
                    30,
                    1920, 1080
                )
            currentRenderer!!.setGdxRendererEventListener(this)
            currentRenderer!!.start()
        }
        currentRenderer!!.loop()
    }

    override fun onError(e: Exception) {
        logger.severe("Error during rendering: ${e.message}")
        e.printStackTrace()
        Gdx.app.exit()
    }

    override fun onRendererComplete(skelFile: File, atlasFile: File) {
        logger.info("Rendering complete for: ${skelFile.nameWithoutExtension}")
        currentRenderer?.close()
        currentRenderer = null
    }

    override fun onAnimationEvent(entry: AnimationState.TrackEntry, event: Event, frameIndex: Int) {

    }
}