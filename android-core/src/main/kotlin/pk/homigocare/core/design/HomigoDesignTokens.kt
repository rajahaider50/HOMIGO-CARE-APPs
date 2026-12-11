package pk.homigocare.core.design

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * HOMIGO CARE brand colour tokens derived from the official logo.
 * Light mode first, synced 1:1 with admin/src/styles/tokens.css.
 */
object HomigoColors {
    val Primary = Color(0xFF0D5C6A)
    val PrimaryPressed = Color(0xFF0A4955)
    val Aqua = Color(0xFF26B3BD)
    val TealTint = Color(0xFFE8F6F7)
    val Accent = Color(0xFFF97E4E)
    val AccentTint = Color(0xFFFFF1EA)
    val OnAccent = Color(0xFF2B1100)
    val Star = Color(0xFFF5B73B)

    val HeroGradientEnd = Color(0xFF0F7E8C)
    val HeroGradient = Brush.linearGradient(
        colors = listOf(Primary, HeroGradientEnd),
    )

    val Bg = Color(0xFFF6FAFB)
    val Surface = Color(0xFFFFFFFF)
    val Ink = Color(0xFF0F1F24)
    val Slate = Color(0xFF55666C)
    val Line = Color(0xFFE3ECEE)

    val Success = Color(0xFF16A34A)
    val SuccessTint = Color(0xFFE7F6EC)
    val Warning = Color(0xFFD97706)
    val WarningTint = Color(0xFFFEF3C7)
    val Error = Color(0xFFDC2626)
    val ErrorTint = Color(0xFFFDECEC)

    val GlassWhite = Color(0xE0FFFFFF)
}

object HomigoSpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 24.dp
    val Xxl = 32.dp

    val CardRadius = 18.dp
    val PillRadius = 999.dp
    val FieldRadius = 14.dp
    val MinTouchTarget = 48.dp
}

object HomigoMotion {
    const val FastMs = 150
    const val StandardMs = 260
    const val SlowMs = 380
}
