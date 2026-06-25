import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.FloatArray
import com.esotericsoftware.spine.Animation
import com.esotericsoftware.spine.AnimationState
import com.esotericsoftware.spine.Skeleton

/**
 * 计算动画包围盒的工具类
 */
object AnimationBoundsCalculator {
    /**
     * 预扫描动画所有帧，计算整个动画的最小包围盒 (x, y, width, height)
     */
    fun compute(
        skeleton: Skeleton,
        state: AnimationState,
        animation: Animation,
        fps: Int
    ): Rectangle {
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE

        val totalFrames = (animation.duration * fps).toInt() + 1
        var time = 0f
        val dt = 1f / fps

        // 复用对象，避免循环内分配
        val offset = Vector2()
        val size = Vector2()
        val temp = FloatArray(2)

        for (i in 0 until totalFrames) {
            // 更新骨骼到当前时间
            skeleton.setToSetupPose()
            state.clearTracks()
            state.setAnimation(0, animation.name, false)
            state.update(time)
            state.apply(skeleton)
            skeleton.updateWorldTransform()

            // 计算当前帧的包围盒
            skeleton.getBounds(offset, size, temp)

            val frameMinX = offset.x
            val frameMinY = offset.y
            val frameMaxX = offset.x + size.x
            val frameMaxY = offset.y + size.y

            if (frameMinX < minX) minX = frameMinX
            if (frameMinY < minY) minY = frameMinY
            if (frameMaxX > maxX) maxX = frameMaxX
            if (frameMaxY > maxY) maxY = frameMaxY

            time += dt
        }

        // 返回 (x, y, width, height)
        return Rectangle(minX, minY, maxX - minX, maxY - minY)
    }
}
