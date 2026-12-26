package app.hush.music.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hush.music.R

// Keyline Icons, rounded variants. MIT license in assets/licenses/Keyline.txt.
object Keyline {
    val ArrowLeft = R.drawable.keyline_arrow_left
    val Books = R.drawable.keyline_library_big
    val CaretDown = R.drawable.keyline_chevron_down
    val Clock = R.drawable.keyline_clock
    val DotsThree = R.drawable.keyline_more_horizontal
    val Download = R.drawable.keyline_download
    val Gear = R.drawable.keyline_settings
    val Heart = R.drawable.keyline_heart
    val HeartFill = R.drawable.keyline_heart_fill
    val House = R.drawable.keyline_home
    val Search = R.drawable.keyline_search
    val MusicNotes = R.drawable.keyline_music_note
    val Pause = R.drawable.keyline_pause_fill
    val Play = R.drawable.keyline_play_fill
    val Plus = R.drawable.keyline_plus
    val Queue = R.drawable.keyline_list_music
    val Repeat = R.drawable.keyline_repeat
    val RepeatOnce = R.drawable.keyline_repeat_1
    val Shuffle = R.drawable.keyline_shuffle
    val Previous = R.drawable.keyline_skip_back_fill
    val Next = R.drawable.keyline_skip_forward_fill
    val User = R.drawable.keyline_user
    val UserPlus = R.drawable.keyline_user_plus
    val Close = R.drawable.keyline_x
    val Sparkle = R.drawable.keyline_sparkles
    val Moon = R.drawable.keyline_moon
    val Font = R.drawable.keyline_type
    val Motion = R.drawable.keyline_motion_path
    val Top = R.drawable.keyline_panel_top
    val Bottom = R.drawable.keyline_panel_bottom
    val Update = R.drawable.keyline_refresh_cw
    val License = R.drawable.keyline_book_open_text
    val Check = R.drawable.keyline_check
    val Verified = R.drawable.keyline_badge_check
}

@Composable
fun KeylineIcon(
    @DrawableRes glyph: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
) {
    Icon(painterResource(glyph), contentDescription, modifier.size(size), tint)
}
