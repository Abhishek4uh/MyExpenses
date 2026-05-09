package com.example.myexpenses.feature.export.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import androidx.core.graphics.createBitmap

/**
 * Writes a captured [Bitmap] of the report to `cacheDir/reports/` as a PNG and
 * returns a [FileProvider] URI suitable for `Intent.ACTION_SEND`.
 *
 * Cache hygiene: prunes files older than 1 day on each export so the directory
 * doesn't grow unbounded if the user shares many times.
 */
object ReportRenderer {
    private const val DIR = "reports"
    private const val MAX_AGE_MS = 24L * 60 * 60 * 1000

    /** Report background color (theme BgBase = #FF0A0A0A). Painted under the
     *  PDF page so any sub-pixel edge of the bitmap blends into the same dark
     *  tone instead of showing the viewer's default white through. */
    private const val PAGE_BG_ARGB = 0xFF0A0A0A.toInt()

    suspend fun savePng(
        context: Context,
        bitmap: Bitmap,
        fileNameHint: String): Uri = withContext(Dispatchers.IO){
        val file = newReportFile(context, fileNameHint, "png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        uriFor(context, file)
    }

    /**
     * Stamps the captured [bitmap] onto a single PDF page sized 1:1 to the
     * bitmap. No scaling, no aspect mismatch, no sub-pixel rounding — so the
     * PDF looks identical to the PNG when fit-to-width in any viewer.
     *
     * Compose's `graphicsLayer.toImageBitmap()` returns a HARDWARE-backed
     * bitmap. Android's PDF [android.graphics.Canvas] is software-only and
     * silently no-ops on HARDWARE bitmaps — producing an empty (black-on-
     * dark-viewer) page. We copy to ARGB_8888 first to land on the software
     * path.
     *
     * The page background is painted with the report's BgBase tone so that
     * any rounding sliver at the edges blends in instead of revealing the
     * viewer's default white.
     */
    suspend fun savePdf(
        context: Context,
        bitmap: Bitmap,
        fileNameHint: String): Uri = withContext(Dispatchers.IO) {
        val file = newReportFile(context, fileNameHint, "pdf")
        val pdf  = PdfDocument()
        val drawable = bitmap.toSoftwareConfig()
        try {
            val pageInfo = PdfDocument.PageInfo
                .Builder(drawable.width, drawable.height, 1)
                .create()
            val page = pdf.startPage(pageInfo)
            page.canvas.drawColor(PAGE_BG_ARGB)
            page.canvas.drawBitmap(drawable, 0f, 0f, null)
            pdf.finishPage(page)
            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
                out.flush()
            }
        }
        finally {
            pdf.close()
            if (drawable !== bitmap) drawable.recycle()
        }
        uriFor(context, file)
    }

    private fun Bitmap.toSoftwareConfig(): Bitmap = if (config == Bitmap.Config.HARDWARE) copy(Bitmap.Config.ARGB_8888, false) else this

    fun shareIntent(uri: Uri, mimeType: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    private fun newReportFile(context: Context, hint: String, ext: String): File {
        val dir = File(context.cacheDir, DIR).apply { mkdirs() }
        pruneOld(dir)
        val safe = sanitize(hint).ifBlank { "MyExpenses-report" }
        return File(dir, "$safe.$ext")
    }

    private fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )

    private fun pruneOld(dir: File) {
        val cutoff = System.currentTimeMillis() - MAX_AGE_MS
        dir.listFiles()?.forEach { f ->
            if (f.lastModified() < cutoff) f.delete()
        }
    }

    private fun sanitize(raw: String): String = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
}
