package com.localwrapped.app.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.localwrapped.app.stats.WrappedStats
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

/** Draws a 1080x1920 "My Phases" card and opens the Android share sheet. */
object ShareCard {

    private const val W = 1080
    private const val H = 1920
    private val GOLD = Color.parseColor("#F5D98B")
    private val LAVENDER = Color.parseColor("#B7A6FF")

    fun share(context: Context, stats: WrappedStats) {
        val bitmap = render(stats)
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "phases.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "My year in music, made with Phases")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri("Phases", uri)
        }
        context.startActivity(Intent.createChooser(intent, "Share your Phases"))
    }

    private fun render(s: WrappedStats): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, H.toFloat(),
                Color.parseColor("#2A1B6B"), Color.parseColor("#0B0B1E"), Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)

        // stars
        val rnd = Random(7)
        val star = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        repeat(70) {
            star.alpha = rnd.nextInt(60, 200)
            c.drawCircle(rnd.nextFloat() * W, rnd.nextFloat() * H * 0.55f, rnd.nextFloat() * 3f + 1f, star)
        }

        // moon that fills with listening (full at 100 plays)
        val lit = (s.totalPlays / 100f).coerceIn(0f, 1f)
        val cx = W / 2f
        val cy = 330f
        val r = 160f
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD; alpha = 25 }
        c.drawCircle(cx, cy, r * 1.3f, glow)
        val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; alpha = 30 }
        c.drawCircle(cx, cy, r, dim)
        val moon = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val shadow = Path().apply { addCircle(cx + 2f * r * lit, cy, r, Path.Direction.CW) }
        moon.op(shadow, Path.Op.DIFFERENCE)
        c.drawPath(moon, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD })

        val mid = W / 2f
        text(c, "MY PHASES", mid, 640f, 44f, LAVENDER, bold = true, spacing = 8f)
        text(c, "${s.minutes}", mid, 820f, 170f, GOLD, bold = true)
        text(c, "minutes listened", mid, 900f, 52f, Color.WHITE)

        text(c, "TOP ARTIST", mid, 1090f, 36f, LAVENDER, bold = true, spacing = 6f)
        text(c, s.topArtists.firstOrNull()?.name ?: "-", mid, 1165f, 76f, Color.WHITE, bold = true)

        text(c, "TOP SONG", mid, 1300f, 36f, LAVENDER, bold = true, spacing = 6f)
        text(c, s.topTracks.firstOrNull()?.name ?: "-", mid, 1375f, 76f, Color.WHITE, bold = true)
        text(c, s.topTracks.firstOrNull()?.sub ?: "", mid, 1440f, 44f, Color.parseColor("#CCCCDD"))

        text(c, s.personality.title, mid, 1620f, 64f, GOLD, bold = true)

        text(c, "Phases", mid, 1800f, 60f, LAVENDER, bold = true)
        text(c, "your music, only on your phone", mid, 1855f, 34f, Color.parseColor("#9A92CC"))
        return bmp
    }

    private fun text(
        c: Canvas, str: String, x: Float, y: Float, size: Float, color: Int,
        bold: Boolean = false, spacing: Float = 0f,
    ) {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            textAlign = Paint.Align.CENTER
            letterSpacing = spacing / size
        }
        val fitted = TextUtils.ellipsize(str, p, W - 160f, TextUtils.TruncateAt.END).toString()
        c.drawText(fitted, x, y, p)
    }
}
