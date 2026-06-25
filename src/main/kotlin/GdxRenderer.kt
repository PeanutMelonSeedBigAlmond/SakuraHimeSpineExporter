import com.esotericsoftware.spine.Animation
import com.esotericsoftware.spine.AnimationState
import com.esotericsoftware.spine.Skeleton
import java.io.File
import kotlin.math.ceil

class GdxRenderer : BaseRenderer {
    constructor(skeleFile: File, atlasFile: File, outputDirectory: File, fps: Int) : super(
        skeleFile,
        atlasFile,
        outputDirectory,
        fps
    )

    override fun getViewportParams(
        skeleton: Skeleton,
        state: AnimationState,
        animation: Animation,
        fps: Int
    ): ViewportParams {
        // 预扫描：计算整个动画的包围盒
        val bounds = AnimationBoundsCalculator.compute(skeleton, state, animation, fps)
        // 确保宽高为偶数（H.264 编码器要求），向上取偶，最小 2*2px
        val width = ((ceil(bounds.width).toInt() + 1) and -2).coerceAtLeast(2)
        val height = ((ceil(bounds.height).toInt() + 1) and -2).coerceAtLeast(2)
        // 设置相机：以包围盒中心为原点
        val centerX = bounds.x + bounds.width / 2f
        val centerY = bounds.y + bounds.height / 2f
        return ViewportParams(width.toFloat(), height.toFloat(), centerX, centerY)
    }
}