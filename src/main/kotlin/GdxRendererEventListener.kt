import com.esotericsoftware.spine.AnimationState
import com.esotericsoftware.spine.Event
import java.io.File

interface GdxRendererEventListener {
    fun onRendererComplete(skelFile: File, atlasFile: File)
    fun onError(e: Exception)
    fun onAnimationEvent(entry: AnimationState.TrackEntry, event: Event, frameIndex: Int)
}