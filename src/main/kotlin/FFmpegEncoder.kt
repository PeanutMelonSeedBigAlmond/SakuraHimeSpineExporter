import java.io.Closeable
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.channels.Channels
import java.nio.channels.WritableByteChannel
import java.util.logging.Logger

/**
 * FFmpeg 视频编码器，负责将原始像素数据编码为视频文件
 */
class FFmpegEncoder(private val fps: Int) : Closeable {
    private var process: Process? = null
    private var outputStream: OutputStream? = null
    private var channel: WritableByteChannel? = null

    private val logger = Logger.getLogger(FFmpegEncoder::class.java.name)

    /**
     * 启动 FFmpeg 进程
     */
    fun start(outputPath: String, width: Int, height: Int) {
        // 如果已有进程在运行，先关闭它
        if (process != null) {
            logger.warning("FFmpeg process already running, closing it first")
            close()
        }

        val pb = ProcessBuilder(
            "ffmpeg",
            "-hide_banner",
            "-y",
            "-f", "rawvideo",
            "-s", "${width}x${height}",
            "-pix_fmt", "rgba",
            "-r", "$fps",
            "-i", "pipe:0",
            "-c:v", "libx264",
            "-pix_fmt", "yuv420p",
            "-cq", "18",
            "-vf", "vflip",
            outputPath
        )
        pb.redirectError(ProcessBuilder.Redirect.INHERIT)

        process = pb.start()
        outputStream = process?.outputStream
        channel = outputStream?.let { Channels.newChannel(it) }
    }

    /**
     * 写入一帧像素数据
     */
    fun writeFrame(pixels: ByteBuffer) {
        channel?.write(pixels)
    }

    /**
     * 关闭 FFmpeg 进程并等待完成
     */
    override fun close() {
        try {
            channel?.close()
        } finally {
            channel = null
            outputStream = null
        }

        try {
            val exitCode = process?.waitFor()
            logger.info("FFmpeg exit code: $exitCode")
        } finally {
            process = null
        }
    }
}
