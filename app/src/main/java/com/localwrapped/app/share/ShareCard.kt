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
import android.net.Uri
import android.text.TextUtils
import android.widget.Toast
import androidx.core.content.FileProvider
import com.localwrapped.app.stats.WrappedStats
import com.localwrapped.app.stats.fmtInt
import com.localwrapped.app.ui.ArtColors
import com.localwrapped.app.ui.PhasesFonts
import java.io.File
import java.io.FileOutputStream

/** The three recap card templates from the design. */
enum class Template(val tag: String, val title: String, val width: Int, val height: Int) {
    AURA("Template 01 · 9:16 Story", "Moon Phase Aura", 1080, 1920),
    ORBIT("Template 02 · 4:5 Feed", "Top Artists Orbit", 1080, 1350),
    MINIMAL("Template 03 · Minimal", "Midnight Telemetry", 1080, 1080),
}

enum class ShareTarget { INSTAGRAM_STORY, WHATSAPP, SNAPCHAT, OTHER }

object ShareCard {

    private const val IG = "com.instagram.android"
    private const val WA = "com.whatsapp"
    private const val SNAP = "com.snapchat.android"

    /** Optional: your Facebook App ID. Instagram may ask for it for story sharing. */
    private const val FACEBOOK_APP_ID = ""

    private val BURGUNDY = Color.parseColor("#780026")
    private val ROSE = Color.parseColor("#FFB2BA")
    private val TEAL = Color.parseColor("#006A63")
    private val FOREST = Color.parseColor("#004231")
    private val MUTED = Color.parseColor("#8C7072")

    // ------------------------------------------------------------ sharing

    fun shareTo(context: Context, stats: WrappedStats, template: Template, period: String, target: ShareTarget) {
        var bitmap = render(stats, template, period, 1f)
        // Story targets want 9:16, so place shorter cards on a matching backdrop.
        if (target != ShareTarget.OTHER && template.height < 1920) bitmap = onStoryCanvas(bitmap, template)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "phases_${template.name.lowercase()}.png")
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
                ShareTarget.OTHER ->
                    context.startActivity(Intent.createChooser(sendIntent(uri, null), "Share your Phases"))
            }
        } catch (e: ActivityNotFoundException) {
            fallback(context, uri, target)
        } catch (e: SecurityException) {
            fallback(context, uri, target)
        }
    }

    private fun onStoryCanvas(card: Bitmap, template: Template): Bitmap {
        val out = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 1920f, Color.parseColor("#9F1239"), Color.parseColor("#2A000E"), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, 1080f, 1920f, bg)
        blob(c, 900f, 250f, 700f, Color.argb(110, 255, 178, 186))
        blob(c, 100f, 1650f, 800f, Color.argb(90, 0, 140, 125))
        val top = (1920f - template.height) / 2f
        c.drawBitmap(card, 0f, top, null)
        return out
    }

    private fun fallback(context: Context, uri: Uri, target: ShareTarget) {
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

    private fun sendIntent(uri: Uri, pkg: String?): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "My listening phase, made with Phases")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri("Phases", uri)
            if (pkg != null) setPackage(pkg)
        }

    // ---------------------------------------------------------- rendering

    fun render(s: WrappedStats, template: Template, period: String, scale: Float = 1f): Bitmap {
        val bmp = Bitmap.createBitmap(
            (template.width * scale).toInt(), (template.height * scale).toInt(), Bitmap.Config.ARGB_8888
        )
        val c = Canvas(bmp)
        c.scale(scale, scale)
        when (template) {
            Template.AURA -> aura(c, s, period)
            Template.ORBIT -> orbit(c, s, period)
            Template.MINIMAL -> minimal(c, s)
        }
        return bmp
    }

    private fun aura(c: Canvas, s: WrappedStats, period: String) {
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, 1920f,
                intArrayOf(Color.parseColor("#B01545"), BURGUNDY, Color.parseColor("#2A000E")),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
            )
        }
        c.drawRect(0f, 0f, 1080f, 1920f, bg)
        blob(c, 930f, 260f, 720f, Color.argb(120, 255, 178, 186))
        blob(c, 90f, 1560f, 820f, Color.argb(95, 0, 140, 125))

        text(c, period.uppercase(), 90f, 150f, 36f, ROSE, PhasesFonts.monoTypeface(), Paint.Align.LEFT, 500f, 4f)
        text(c, "Phases", 990f, 150f, 52f, Color.WHITE, PhasesFonts.displayTypeface(), Paint.Align.RIGHT, 400f)

        orb(c, 540f, 760f, 290f, s.phaseLit)
        text(c, "LUNAR LISTENER AURA", 540f, 1190f, 34f, ROSE, PhasesFonts.bodyTypeface(true), Paint.Align.CENTER, 900f, 8f)
        text(c, s.phaseName, 540f, 1330f, 124f, Color.WHITE, PhasesFonts.displayTypeface(), Paint.Align.CENTER, 940f)
        val top = s.topArtists.firstOrNull()?.name ?: "-"
        text(c, "${fmtInt(s.minutes)} min · $top", 540f, 1420f, 40f, Color.parseColor("#FFD9DD"), PhasesFonts.monoTypeface(), Paint.Align.CENTER, 940f)
        text(c, "Stored privately on my phone", 540f, 1830f, 32f, Color.argb(190, 255, 178, 186), PhasesFonts.bodyTypeface(false), Paint.Align.CENTER, 900f)
    }

    private fun orbit(c: Canvas, s: WrappedStats, period: String) {
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 1350f, Color.parseColor("#FFE9EA"), Color.parseColor("#FFF8F7"), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, 1080f, 1350f, bg)
        blob(c, 120f, 1250f, 600f, Color.argb(130, 189, 239, 232))

        text(c, "$period Orbit", 80f, 170f, 100f, BURGUNDY, PhasesFonts.displayTypeface(), Paint.Align.LEFT, 700f)
        text(c, "Phases Vault", 1000f, 140f, 34f, BURGUNDY, PhasesFonts.bodyTypeface(true), Paint.Align.RIGHT, 340f)

        val panel = RectF(50f, 240f, 1030f, 1190f)
        c.drawRoundRect(panel, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(205, 255, 255, 255) })
        c.drawRoundRect(panel, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.parseColor("#E0BEC1")
        })
        s.topArtists.take(5).forEachIndexed { i, r ->
            val top = 275f + i * 180f
            text(c, "0${i + 1}", 100f, top + 95f, 34f, MUTED, PhasesFonts.monoTypeface(), Paint.Align.LEFT, 80f)
            artTile(c, 185f, top + 8f, 130f, r.name)
            text(c, r.name, 345f, top + 92f, 52f, Color.parseColor("#2B1517"), PhasesFonts.bodyTypeface(true), Paint.Align.LEFT, 450f)
            text(c, "${fmtInt(r.minutes)}m", 1000f, top + 92f, 40f, BURGUNDY, PhasesFonts.monoTypeface(), Paint.Align.RIGHT, 200f)
        }
        text(c, "Top artists by minutes · stored on my phone", 540f, 1275f, 32f, MUTED, PhasesFonts.bodyTypeface(false), Paint.Align.CENTER, 940f)
    }

    private fun minimal(c: Canvas, s: WrappedStats) {
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 1080f, 1080f, Color.parseColor("#DDF8F4"), Color.parseColor("#99EFE5"), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, 1080f, 1080f, bg)
        blob(c, 960f, 120f, 520f, Color.argb(120, 255, 255, 255))

        text(c, "PEAK LISTENING HOUR", 90f, 170f, 36f, TEAL, PhasesFonts.bodyTypeface(true), Paint.Align.LEFT, 900f, 6f)
        text(c, s.peakTimeLabel, 90f, 400f, 190f, FOREST, PhasesFonts.monoTypeface(), Paint.Align.LEFT, 900f)

        tile(c, 90f, 520f, 520f, 880f, "After Moonrise", "${s.nightShare}%", "of plays")
        tile(c, 560f, 520f, 990f, 880f, "Storage", "100%", "On-Device")

        text(c, "Phases", 90f, 990f, 56f, FOREST, PhasesFonts.displayTypeface(), Paint.Align.LEFT, 400f)
        text(c, "Midnight telemetry", 990f, 985f, 32f, TEAL, PhasesFonts.monoTypeface(), Paint.Align.RIGHT, 500f)
    }

    private fun tile(c: Canvas, l: Float, t: Float, r: Float, b: Float, label: String, value: String, sub: String) {
        val rect = RectF(l, t, r, b)
        c.drawRoundRect(rect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 255, 255, 255) })
        c.drawRoundRect(rect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.argb(200, 255, 255, 255)
        })
        text(c, label, l + 40f, t + 80f, 32f, TEAL, PhasesFonts.bodyTypeface(true), Paint.Align.LEFT, r - l - 80f)
        text(c, value, l + 40f, t + 220f, 120f, FOREST, PhasesFonts.monoTypeface(), Paint.Align.LEFT, r - l - 80f)
        text(c, sub, l + 40f, t + 290f, 38f, FOREST, PhasesFonts.bodyTypeface(false), Paint.Align.LEFT, r - l - 80f)
    }

    // ------------------------------------------------------------ drawing

    private fun blob(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        val edge = color and 0x00FFFFFF
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(x, y, r, color, edge, Shader.TileMode.CLAMP)
        }
        c.drawCircle(x, y, r, paint)
    }

    private fun orb(c: Canvas, cx: Float, cy: Float, r: Float, lit: Float) {
        blob(c, cx, cy, r * 1.6f, Color.argb(80, 255, 178, 186))
        val sphere = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - r * 0.25f, cy - r * 0.30f, r * 1.3f,
                intArrayOf(Color.parseColor("#5A3238"), Color.parseColor("#1E0F11"), Color.parseColor("#0A0506")),
                floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP,
            )
        }
        c.drawCircle(cx, cy, r, sphere)
        val amount = lit.coerceIn(0f, 1f)
        val rim = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val shadow = Path().apply {
            addCircle(cx + r * (0.14f + 0.50f * amount), cy - r * 0.04f, r, Path.Direction.CW)
        }
        rim.op(shadow, Path.Op.DIFFERENCE)
        c.drawPath(rim, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(cx - r, cy, cx + r * 0.2f, cy, Color.argb(245, 255, 178, 186), Color.argb(20, 255, 178, 186), Shader.TileMode.CLAMP)
        })
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.argb(40, 255, 255, 255)
        })
    }

    private fun artTile(c: Canvas, x: Float, y: Float, size: Float, name: String) {
        val (a, b) = ArtColors.pair(name)
        val rect = RectF(x, y, x + size, y + size)
        c.drawRoundRect(rect, size / 4f, size / 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(x, y, x + size, y + size, a, b, Shader.TileMode.CLAMP)
        })
        text(c, name.trim().take(1).uppercase(), x + size / 2f, y + size * 0.68f, size * 0.5f,
            Color.argb(235, 255, 255, 255), PhasesFonts.displayTypeface(), Paint.Align.CENTER, size)
    }

    private fun text(
        c: Canvas, str: String, x: Float, y: Float, size: Float, color: Int,
        tf: Typeface, align: Paint.Align, maxW: Float, spacing: Float = 0f,
    ) {
        if (str.isEmpty()) return
        val p = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = tf
            textAlign = align
            letterSpacing = spacing / size
        }
        var sz = size
        while (p.measureText(str) > maxW && sz > size * 0.5f) {
            sz -= 2f
            p.textSize = sz
            p.letterSpacing = spacing / sz
        }
        val fitted = TextUtils.ellipsize(str, p, maxW, TextUtils.TruncateAt.END).toString()
        c.drawText(fitted, x, y, p)
    }
}
