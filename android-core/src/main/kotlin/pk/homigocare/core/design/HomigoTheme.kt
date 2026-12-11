package pk.homigocare.core.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.homigocare.core.R
import pk.homigocare.core.models.LanguageCode

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
)

val UrduFontFamily = FontFamily(
    Font(R.font.noto_nastaliq_urdu, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold),
)

val LocalHomigoLanguage = staticCompositionLocalOf { LanguageCode.EN }

private val HomigoLightColorScheme = lightColorScheme(
    primary = HomigoColors.Primary,
    onPrimary = Color.White,
    primaryContainer = HomigoColors.TealTint,
    onPrimaryContainer = HomigoColors.Primary,
    secondary = HomigoColors.Aqua,
    onSecondary = HomigoColors.Ink,
    secondaryContainer = HomigoColors.TealTint,
    onSecondaryContainer = HomigoColors.Primary,
    tertiary = HomigoColors.Accent,
    onTertiary = HomigoColors.OnAccent,
    tertiaryContainer = HomigoColors.AccentTint,
    onTertiaryContainer = HomigoColors.OnAccent,
    background = HomigoColors.Bg,
    onBackground = HomigoColors.Ink,
    surface = HomigoColors.Surface,
    onSurface = HomigoColors.Ink,
    surfaceVariant = Color(0xFFF0F6F7),
    onSurfaceVariant = HomigoColors.Slate,
    outline = HomigoColors.Line,
    outlineVariant = HomigoColors.Line,
    error = HomigoColors.Error,
    onError = Color.White,
    errorContainer = HomigoColors.ErrorTint,
    onErrorContainer = HomigoColors.Error,
)

private val HomigoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

fun homigoTypographyFor(lang: LanguageCode): Typography {
    val family = if (lang == LanguageCode.UR) UrduFontFamily else InterFontFamily
    val heightScale = if (lang == LanguageCode.UR) 1.35f else 1.25f
    return Typography(
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = (36 * if (lang == LanguageCode.UR) 1.15f else 1f).sp,
            color = HomigoColors.Ink,
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = (30 * if (lang == LanguageCode.UR) 1.15f else 1f).sp,
            color = HomigoColors.Ink,
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = (26 * if (lang == LanguageCode.UR) 1.15f else 1f).sp,
            color = HomigoColors.Ink,
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = (24 * if (lang == LanguageCode.UR) 1.15f else 1f).sp,
            color = HomigoColors.Ink,
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = (22 * if (lang == LanguageCode.UR) 1.15f else 1f).sp,
            color = HomigoColors.Ink,
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = (20 * if (lang == LanguageCode.UR) 1.15f else 1f).sp,
            color = HomigoColors.Ink,
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = (16 * heightScale + 4).sp,
            color = HomigoColors.Ink,
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = (14 * heightScale + 3).sp,
            color = HomigoColors.Ink,
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = (12 * heightScale + 3).sp,
            color = HomigoColors.Slate,
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        ),
    )
}

@Composable
fun HomigoTheme(
    language: LanguageCode = LanguageCode.EN,
    content: @Composable () -> Unit,
) {
    val direction = if (language == LanguageCode.UR) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalHomigoLanguage provides language,
    ) {
        MaterialTheme(
            colorScheme = HomigoLightColorScheme,
            typography = homigoTypographyFor(language),
            shapes = HomigoShapes,
            content = content,
        )
    }
}
