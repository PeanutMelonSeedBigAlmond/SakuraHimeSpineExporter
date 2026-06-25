import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import java.io.File

fun main(args: Array<String>) {
    val config = Lwjgl3ApplicationConfiguration().apply {
        setWindowedMode(1920, 1080)
        setInitialVisible(false)
    }

    Lwjgl3Application(
        ExportApplication(workDir = File(args[0])),
        config
    )
}