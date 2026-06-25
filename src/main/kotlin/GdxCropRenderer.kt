import com.esotericsoftware.spine.Animation
import com.esotericsoftware.spine.AnimationState
import com.esotericsoftware.spine.Skeleton
import java.io.File

class GdxCropRenderer : BaseRenderer {
    constructor(skeleFile: File, atlasFile: File, outputDirectory: File, fps: Int, width: Int, height: Int) : super(
        skeleFile,
        atlasFile,
        outputDirectory,
        fps
    ) {
        this.width = width
        this.height = height
    }

    override fun getViewportParams(
        skeleton: Skeleton,
        state: AnimationState,
        animation: Animation,
        fps: Int
    ): ViewportParams {
        skeleton.setToSetupPose()
        skeleton.setSlotsToSetupPose()// 将骨骼恢复到初始 Setup 姿态，确保所有默认附件和材质被正确加载，防止在连续渲染动画时，后续动画丢失纹理

        state.setAnimation(0, animation.name, false)
        state.update(0f)
        state.apply(skeleton)
        skeleton.updateWorldTransform()

        val rootBone = skeleton.rootBone
        val centerX = rootBone.worldY
        val centerY = rootBone.worldX

        return ViewportParams(width.toFloat(), height.toFloat(), centerX, centerY)
    }
}