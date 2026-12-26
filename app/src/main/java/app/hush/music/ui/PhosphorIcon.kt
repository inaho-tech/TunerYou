package app.hush.music.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hush.music.R

object Phosphor {
    const val ArrowLeft = "\uE058"
    const val Books = "\uE758"
    const val CaretDown = "\uE136"
    const val Clock = "\uE19A"
    const val DotsThree = "\uE1FE"
    const val Download = "\uE20A"
    const val Gear = "\uE270"
    const val Heart = "\uE2A8"
    const val House = "\uE2C2"
    const val Search = "\uE30C"
    const val MusicNotes = "\uE340"
    const val Pause = "\uE39E"
    const val Play = "\uE3D0"
    const val Plus = "\uE3D4"
    const val Queue = "\uE6AC"
    const val Repeat = "\uE3F6"
    const val RepeatOnce = "\uE3F8"
    const val Shuffle = "\uE422"
    const val Previous = "\uE5A4"
    const val Next = "\uE5A6"
    const val Video = "\uE740"
    const val User = "\uE4C2"
    const val UserPlus = "\uE4D4"
    const val Close = "\uE4F6"
    const val Sparkle = "\uE6A2"
}

private val PhosphorFont = FontFamily(Font(R.font.phosphor))

@Composable
fun PhosphorIcon(
    glyph: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        // Icon fonts keep ascender/descender padding inside their em square. Rendering at
        // the exact bounds clipped the bottom of glyphs in compact player tabs.
        Text(
            glyph,
            fontFamily = PhosphorFont,
            fontSize = (size.value * .78f).sp,
            lineHeight = (size.value * .86f).sp,
            color = tint,
        )
    }
}
