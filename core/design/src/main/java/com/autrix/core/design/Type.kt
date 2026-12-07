package com.autrix.core.design

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Type scale. Numbers use tabular figures so clocks and readings never jitter. */
object AutrixType {
    private const val TNUM = "tnum"
    private val family = FontFamily.SansSerif

    /** Space Grotesk (SIL OFL 1.1, see docs/SpaceGrotesk-OFL.txt) for instrument numerals and the wordmark. */
    @OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
    val Instrument = FontFamily(
        Font(R.font.space_grotesk, FontWeight.Normal, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.space_grotesk, FontWeight.Medium, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.space_grotesk, FontWeight.SemiBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.space_grotesk, FontWeight.Bold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    )

    val Display = TextStyle(fontFamily = Instrument, fontSize = 72.sp, lineHeight = 76.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TNUM, letterSpacing = (-1).sp)
    val Clock = TextStyle(fontFamily = Instrument, fontSize = 30.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TNUM)
    val Headline = TextStyle(fontFamily = family, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
    val Title = TextStyle(fontFamily = family, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
    val Body = TextStyle(fontFamily = family, fontSize = 17.sp, lineHeight = 25.sp)
    val BodySmall = TextStyle(fontFamily = family, fontSize = 15.sp, lineHeight = 21.sp)
    val Label = TextStyle(fontFamily = family, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
    val Caption = TextStyle(fontFamily = family, fontSize = 13.sp, lineHeight = 17.sp)
    /** Small instrument read-outs: headings, tape labels, chips. */
    val Readout = TextStyle(fontFamily = Instrument, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp, fontFeatureSettings = TNUM)
    val Wordmark = TextStyle(fontFamily = Instrument, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 7.sp)
}
