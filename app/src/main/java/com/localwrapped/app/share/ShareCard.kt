package com.localwrapped.app.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.core.content.FileProvider
import com.localwrapped.app.stats.Ranked
import com.localwrapped.app.stats.WrappedStats
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

enum class CardStyle(val label: String) {
    SUMMARY("Summary"),
    ARTISTS("Top artists"),
    SONGS("Top songs"),
    VIBE("Vibe"),
}

enum class ShareTarget { INSTAGRAM_STORY, WHATSAPP, SNAPCHAT, OTHER }

/** Draws 1080x1920 share cards and sends them to Instagram / WhatsApp / Snapchat / anything. */
object ShareCard {

    private const val W = 1080
    private const val H = 1920

    private const val IG = "com.instagram.android"
    private const val WA = "com.whatsapp"
    private const val SNAP = "com.snapchat.android"

    /** Optional: your Facebook App ID. Instagram may ask for it for story sharing. */
    private const val FACEBOOK_APP_ID = ""

    private val GOLD = Color.parseColor("#F5D98B")
    private val LAVENDER = Color.parseColor("#B7A6FF")
    private val SOFT = Color.parseColor("#CCFFFFFF")

    private class Palette(val top: Int, val bottom: Int, val blobA: Int, val blobB: Int)

    private val summaryPalette = Palette(
        Color.parseColor("#2A1B6B"), Color.parseColor("#0B0B1E"),
        Color.argb(150, 183, 166, 255), Color.argb(120, 245, 217, 139),
    )
    private val artistsPalette = Palette(
        Color.parseColor("#7A1FA2"), Color.parseColor("#1A0B2E"),
        Color.argb(170, 255, 64, 160), Color.argb(140, 255, 160, 60),
    )
    private val songsPalette = Palette(
        Color.parseColor("#0B5FA5"), Color.parseColor("#071428"),
        Color.argb(160, 0, 220, 200), Color.argb(140, 120, 90, 255),
    )
    private val vibePalette = Palette(
        Color.parseColor("#B83A4B"), Color.parseColor("#1E0B1E"),
        Color.argb(170, 255, 170, 80), Color.argb(130, 255, 80, 140),
    )

    // ------------------------------------------------------------------ sharing

    fun shareTo(context: Context, stats: WrappedStats, style: CardStyle, target: ShareTarget) {
        val bitmap = render(stats, style, 1f)
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "phases_${style.name.lowercase()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        try {
            when (target) {
                ShareTarget.INSTAGRAM_STORY -> {
                    context.grantUriPermission(IG, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    val intent = Intent("com.instagram.share.ADD_TO_STORY").apply {
                        setDataAndType(uri, "image/png")
                        setPackage(IG)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (FACEBOOK_APP_ID.isNotBlank()) putExtra("source_application", FACEBOOK_APP_ID)
                    }
                    context.startActivity(intent)
                }
                ShareTarget.WHATSAPP -> context.startActivity(sendIntent(uri, WA))
                ShareTarget.SNAPCHAT -> context.startActivity(sendIntent(uri, SNAP))
                ShareTarget.OTHER -> context.startActivity(Intent.createChooser(sendIntent(uri, null), "Share your Phases"))
            }
        } catch (e: ActivityNotFoundException) {
            fallback(context, uri, target)
        } catch (e: SecurityException) {
            fallback(context, uri, target)
        }
    }

    private fun fallback(context: Context, uri: android.net.Uri, target: ShareTarget) {
        val name = when (target) {
            ShareTarget.INSTAGRAM_STORY -> "Instagram"
            ShareTarget.WHATSAPP -> "WhatsApp"
            ShareTarget.SNAPCHAT -> "Snapchat"
            ShareTarget.OTHER -> "That app"
        }
        Toast.makeText(context, "$name isn't available here, opening the share menu", Toast.LENGTH_SHORT).show()
        try {
            context.startActivity(Intent.createChooser(sendIntent(uri, null), "Share your Phases"))
        } catch (_: Exception) {
        }
    }

    private fun sendIntent(uri: android.net.Uri, pkg: String?): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "My music, made with Phases")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri("Phases", uri)
            if (pkg != null) setPackage(pkg)
        }

    // ---------------------------------------------------------------- rendering

    fun render(s: WrappedStats, style: CardStyle, scale: Float = 1f): Bitmap {
        val bmp = Bitmap.createBitmap((W * scale).toInt(), (H * scale).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(scale, scale)
        when (style) {
            CardStyle.SUMMARY -> summary(c, s)
            CardStyle.ARTISTS -> rankCard(
                c, s, "MY TOP ARTISTS", artistsPalette,
                s.topArtists.map { Ranked(it.name, "${it.count} plays", it.count) },
            )
            CardStyle.SONGS -> rankCard(
                c, s, "MY TOP SONGS", songsPalette,
                s.topTracks.map { Ranked(it.name, "${it.sub} · ${it.count} plays", it.count) },
            )
            CardStyle.VIBE -> vibe(c, s)
        }
        watermark(c)
        return bmp
    }

    private fun litOf(s: WrappedStats) = (s.totalPlays / 100f).coerceIn(0f, 1f)

    private fun summary(c: Canvas, s: WrappedStats) {
        backdrop(c, summaryPalette, 1)
        moon(c, 540f, 300f, 150f, litOf(s))
        text(c, "MY PHASES", 540f, 560f, 42f, LAVENDER, bold = true, spacing = 10f)
        text(c, "${s.minutes}", 540f, 760f, 190f, GOLD, bold = true)
        text(c, "minutes of music", 540f, 835f, 48f, Color.WHITE)

        glass(c, 90f, 920f, 990f, 1460f, 56f)
        text(c, "TOP ARTIST", 150f, 1010f, 34f, LAVENDER, bold = true, align = Paint.Align.LEFT, maxW = 780f, spacing = 6f)
        text(c, s.topArtists.firstOrNull()?.name ?: "-", 150f, 1090f, 70f, Color.WHITE, bold = true, align = Paint.Align.LEFT, maxW = 780f)
        text(c, "TOP SONG", 150f, 1210f, 34f, LAVENDER, bold = true, align = Paint.Align.LEFT, maxW = 780f, spacing = 6f)
        text(c, s.topTracks.firstOrNull()?.name ?: "-", 150f, 1290f, 70f, Color.WHITE, bold = true, align = Paint.Align.LEFT, maxW = 780f)
        text(c, s.topTracks.firstOrNull()?.sub ?: "", 150f, 1350f, 42f, SOFT, align = Paint.Align.LEFT, maxW = 780f)
        text(c, "${s.totalPlays} plays · ${s.uniqueArtists} artists", 150f, 1425f, 38f, SOFT, align = Paint.Align.LEFT, maxW = 780f)

        glass(c, 190f, 1550f, 890f, 1670f, 60f)
        text(c, s.personality.title, 540f, 1626f, 54f, GOLD, bold = true, maxW = 620f)
    }

    private fun rankCard(c: Canvas, s: WrappedStats, title: String, p: Palette, items: List<Ranked>) {
        backdrop(c, p, 2)
        text(c, title, 90f, 240f, 70f, Color.WHITE, bold = true, align = Paint.Align.LEFT, maxW = 700f)
        moon(c, 930f, 190f, 70f, litOf(s))
        glass(c, 70f, 330f, 1010f, 1700f, 56f)
        items.take(5).forEachIndexed { i, r ->
            val top = 350f + i * 268f
            text(c, "${i + 1}", 150f, top + 150f, if (i == 0) 130f else 100f, GOLD, bold = true, maxW = 120f)
            text(c, r.name, 260f, top + if (i == 0) 110f else 100f, if (i == 0) 78f else 62f, Color.WHITE, bold = true, align = Paint.Align.LEFT, maxW = 700f)
            text(c, r.sub, 260f, top + 170f, 40f, SOFT, align = Paint.Align.LEFT, maxW = 700f)
        }
    }

    private fun vibe(c: Canvas, s: WrappedStats) {
        backdrop(c, vibePalette, 3)
        text(c, s.personality.emoji, 540f, 520f, 240f, Color.WHITE)
        text(c, "MY LISTENING PERSONALITY", 540f, 680f, 36f, Color.WHITE, bold = true, spacing = 8f)
        text(c, s.personality.title, 540f, 790f, 84f, GOLD, bold = true, maxW = 940f)
        paragraph(c, s.personality.blurb, 540f, 850f, 820f, 46f, Color.parseColor("#E6FFFFFF"))

        tile(c, 90f, 1130f, 530f, 1380f, s.peakHourLabel, "Peak hour")
        tile(c, 550f, 1130f, 990f, 1380f, s.busiestDay, "Busiest day")
        tile(c, 90f, 1400f, 530f, 1650f, "${s.longestStreak}d", "Longest streak")
        tile(c, 550f, 1400f, 990f, 1650f, "${s.uniqueArtists}", "Artists")
    }

    private fun tile(c: Canvas, l: Float, t: Float, r: Float, b: Float, value: String, label: String) {
        glass(c, l, t, r, b, 48f)
        val cx = (l + r) / 2f
        text(c, value, cx, t + 135f, 84f, GOLD, bold = true, maxW = (r - l) - 50f)
        text(c, label, cx, t + 200f, 34f, LAVENDER, maxW = (r - l) - 50f)
    }

    private fun watermark(c: Canvas) {
        moon(c, 540f - 150f, 1822f, 24f, 0.6f)
        text(c, "Phases", 560f, 1836f, 54f, LAVENDER, bold = true, maxW = 400f)
        text(c, "your music, only on your phone", 540f, 1884f, 30f, Color.parseColor("#9A92CC"))
    }

    // ----------------------------------------------------------------- drawing

    private fun backdrop(c: Canvas, p: Palette, seed: Int) {
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, H.toFloat(), p.top, p.bottom, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)
        blob(c, 150f, 250f, 700f, p.blobA)
        blob(c, 980f, 1100f, 800f, p.blobB)
        blob(c, 300f, 1750f, 650f, p.blobA)

        val rnd = Random(seed * 31 + 7)
        val star = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        repeat(60) {
            star.alpha = rnd.nextInt(50, 190)
            c.drawCircle(rnd.nextFloat() * W, rnd.nextFloat() * H, rnd.nextFloat() * 2.5f + 1f, star)
        }
    }

    private fun blob(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        val edge = color and 0x00FFFFFF
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(x, y, r, color, edge, Shader.TileMode.CLAMP)
        }
        c.drawCircle(x, y, r, paint)
    }

    private fun glass(c: Canvas, l: Float, t: Float, r: Float, b: Float, radius: Float) {
        val rect = RectF(l, t, r, b)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(l, t, l, b, Color.argb(75, 255, 255, 255), Color.argb(24, 255, 255, 255), Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(rect, radius, radius, fill)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            shader = LinearGradient(l, t, r, b, Color.argb(170, 255, 255, 255), Color.argb(20, 255, 255, 255), Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(rect, radius, radius, stroke)
    }

    private fun moon(c: Canvas, cx: Float, cy: Float, r: Float, lit: Float) {
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD; alpha = 28 }
        c.drawCircle(cx, cy, r * 1.3f, glow)
        val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; alpha = 32 }
        c.drawCircle(cx, cy, r, dim)
        val moon = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val shadow = Path().apply { addCircle(cx + 2f * r * lit, cy, r, Path.Direction.CW) }
        moon.op(shadow, Path.Op.DIFFERENCE)
        c.drawPath(moon, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD })
    }

    private fun text(
        c: Canvas,
        str: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.CENTER,
        maxW: Float = W - 160f,
        spacing: Float = 0f,
    ) {
        if (str.isEmpty()) return
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            textAlign = align
            letterSpacing = spacing / size
        }
        var sz = size
        while (p.measureText(str) > maxW && sz > size * 0.55f) {
            sz -= 2f
            p.textSize = sz
            p.letterSpacing = spacing / sz
        }
        val fitted = TextUtils.ellipsize(str, p, maxW, TextUtils.TruncateAt.END).toString()
        c.drawText(fitted, x, y, p)
    }

    private fun paragraph(c: Canvas, str: String, cx: Float, top: Float, width: Float, size: Float, color: Int) {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
        }
        val layout = StaticLayout.Builder.obtain(str, 0, str.length, p, width.toInt())
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(3)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        c.save()
        c.translate(cx - width / 2f, top)
        layout.draw(c)
        c.restore()
    }
}
