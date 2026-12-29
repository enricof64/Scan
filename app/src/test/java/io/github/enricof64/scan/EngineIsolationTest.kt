package io.github.enricof64.scan

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Keeps the scan engine separable: the engine files must never import the
 * app's persistence, UI, update or network layers (see docs/ENGINE.md).
 */
class EngineIsolationTest {
    private val engineFiles = listOf(
        "ScanEngine", "ScanPipeline", "CaptureRefine", "QuadPlausibility", "ScanFilters",
        "ScanFilter", "Deskew", "Sharpness", "FilterPixels", "LensPicker", "QuadIou",
        "RealDpi", "PageCorners", "PageRedetect", "EvalScore", "DocAligner",
    )
    private val banned = listOf(
        "import io.github.enricof64.scan.data", "import io.github.enricof64.scan.ui",
        "import io.github.enricof64.scan.update", "import io.github.enricof64.scan.FeedbackUploader",
        "import io.github.enricof64.scan.UploadPayloads", "import androidx.room",
        "import androidx.datastore", "import androidx.compose", "import androidx.lifecycle",
        "import java.net.", "import okhttp3",
    )

    private fun srcDir(): File {
        val rel = "src/main/java/io/github/enricof64/scan"
        return listOf(File(rel), File("app/$rel")).first { it.isDirectory }
    }

    @Test
    fun `engine sources import no data, ui, network or uploader classes`() {
        val dir = srcDir()
        for (name in engineFiles) {
            val f = File(dir, "$name.kt")
            assertTrue("missing engine file $name.kt", f.isFile)
            val bad = f.readLines().filter { l -> banned.any { l.trim().startsWith(it) } }
            assertTrue("$name.kt leaks app dependencies: $bad", bad.isEmpty())
        }
    }
}
