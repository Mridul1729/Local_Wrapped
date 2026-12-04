package com.localwrapped.app.ui

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Playfair Display (display), Raleway (body), Source Code Pro (mono).
 * The font files are looked up in assets/fonts (the GitHub build downloads them).
 * If they're missing, the app falls back to the system serif / sans / mono, so it never breaks.
 */
object PhasesFonts {
    private var displayTf: Typeface? = null
    private var bodyTf: Typeface? = null
    private var bodyBoldTf: Typeface? = null
    private var monoTf: Typeface? = null

    fun init(context: Context) {
        displayTf = load(context, "fonts/playfair.ttf", 700)
        bodyTf = load(context, "fonts/raleway.ttf", 500)
        bodyBoldTf = load(context, "fonts/raleway.ttf", 700)
        monoTf = load(context, "fonts/sourcecode.ttf", 500)
    }

    private val families = HashMap<Typeface, FontFamily>()
    private fun fam(tf: Typeface): FontFamily = families.getOrPut(tf) { FontFamily(tf) }

    private fun load(context: Context, path: String, weight: Int): Typeface? = try {
        Typeface.Builder(context.assets, path)
            .setFontVariationSettings("'wght' $weight")
            .build()
    } catch (e: Throwable) {
        null
    }

    // ---- for Canvas drawing (share cards)
    fun displayTypeface(): Typeface = displayTf ?: Typeface.create(Typeface.SERIF, Typeface.BOLD)
    fun bodyTypeface(bold: Boolean): Typeface =
        (if (bold) bodyBoldTf else bodyTf)
            ?: Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    fun monoTypeface(): Typeface = monoTf ?: Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)

    // ---- for Compose
    fun display(size: Int): TextStyle =
        displayTf?.let { TextStyle(fontFamily = fam(it), fontSize = size.sp) }
            ?: TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = size.sp)

    fun body(size: Int, bold: Boolean = false): TextStyle =
        (if (bold) bodyBoldTf else bodyTf)?.let { TextStyle(fontFamily = fam(it), fontSize = size.sp) }
            ?: TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                fontSize = size.sp,
            )

    fun mono(size: Int): TextStyle =
        monoTf?.let { TextStyle(fontFamily = fam(it), fontSize = size.sp) }
            ?: TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = size.sp)
}
