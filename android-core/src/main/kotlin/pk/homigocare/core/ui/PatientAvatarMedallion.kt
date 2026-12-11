package pk.homigocare.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pk.homigocare.core.design.HomigoColors

enum class AvatarPreset(
    val id: String,
    val primaryColor: Color,
    val secondaryColor: Color,
) {
    TEAL_HEART("teal_heart", Color(0xFF0D5C6A), Color(0xFF26B3BD)),
    CORAL_WARMTH("coral_warmth", Color(0xFFF97E4E), Color(0xFFFFB28E)),
    AQUA_CALM("aqua_calm", Color(0xFF0F7E8C), Color(0xFF8BE2EA)),
    NAVY_TRUST("navy_trust", Color(0xFF0A4955), Color(0xFF3E92A3)),
    AMBER_CARE("amber_care", Color(0xFFD97706), Color(0xFFF5B73B)),
    MINT_PEACE("mint_peace", Color(0xFF16A34A), Color(0xFF7BE09C));

    companion object {
        fun fromId(id: String?): AvatarPreset =
            entries.firstOrNull { it.id == id } ?: TEAL_HEART
    }
}

@Composable
fun PatientAvatarMedallion(
    avatarUrl: String? = null,
    avatarStyle: String? = null,
    size: Dp = 56.dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val preset = AvatarPreset.fromId(avatarStyle)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(
                width = if (selected) 3.dp else 1.5.dp,
                color = if (selected) HomigoColors.Primary else HomigoColors.Line,
                shape = CircleShape,
            )
            .background(HomigoColors.TealTint)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = "Patient avatar photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasW = drawContext.size.width
                val canvasH = drawContext.size.height
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(preset.primaryColor, preset.secondaryColor),
                        start = Offset.Zero,
                        end = Offset(canvasW, canvasH),
                    ),
                )
                val cx = canvasW / 2f
                val headRadius = minOf(canvasW, canvasH) * 0.17f
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = headRadius,
                    center = Offset(cx, canvasH * 0.36f),
                )
                val bodyPath = Path().apply {
                    val topY = canvasH * 0.56f
                    val shoulderHalf = canvasW * 0.28f
                    moveTo(cx - shoulderHalf, canvasH * 0.88f)
                    cubicTo(
                        cx - shoulderHalf,
                        topY,
                        cx + shoulderHalf,
                        topY,
                        cx + shoulderHalf,
                        canvasH * 0.88f,
                    )
                    close()
                }
                drawPath(bodyPath, color = Color.White.copy(alpha = 0.92f))
                drawRect(
                    color = preset.primaryColor.copy(alpha = 0.25f),
                    topLeft = Offset(cx - 3f, canvasH * 0.65f),
                    size = Size(6f, canvasH * 0.14f),
                )
            }
        }
    }
}
