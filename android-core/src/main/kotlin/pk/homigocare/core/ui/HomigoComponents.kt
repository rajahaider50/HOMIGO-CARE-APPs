package pk.homigocare.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pk.homigocare.core.R
import pk.homigocare.core.design.HomigoColors
import pk.homigocare.core.design.HomigoMotion
import pk.homigocare.core.design.HomigoSpacing
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.LanguageCode
import pk.homigocare.core.utils.PhoneUtils

@Composable
fun HomigoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    backgroundColor: Color = HomigoColors.Surface,
    borderColor: Color = HomigoColors.Line,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(HomigoSpacing.CardRadius)
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier,
        ),
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun HomigoHeroCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HomigoColors.HeroGradient)
            .padding(contentPadding),
    ) {
        Column(content = content)
    }
}

@Composable
fun HomigoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    containerColor: Color = HomigoColors.Primary,
    contentColor: Color = Color.White,
    testTag: String? = null,
) {
    Button(
        onClick = { if (!loading) onClick() },
        enabled = enabled && !loading,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = HomigoColors.Line,
            disabledContentColor = HomigoColors.Slate,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier
            .heightIn(min = 50.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = contentColor,
            )
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HomigoSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    tint: Color = HomigoColors.Primary,
    testTag: String? = null,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, if (enabled) tint else HomigoColors.Line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = tint),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HomigoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    errorText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 5,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it, color = HomigoColors.Slate.copy(alpha = 0.7f)) } },
            leadingIcon = leadingIcon?.let {
                { Icon(it, contentDescription = null, tint = HomigoColors.Primary) }
            },
            trailingIcon = trailingIcon,
            isError = !errorText.isNullOrBlank(),
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            enabled = enabled,
            visualTransformation = visualTransformation,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(HomigoSpacing.FieldRadius),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HomigoColors.Primary,
                unfocusedBorderColor = HomigoColors.Line,
                focusedContainerColor = HomigoColors.Surface,
                unfocusedContainerColor = HomigoColors.Surface,
                errorBorderColor = HomigoColors.Error,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        )
        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = HomigoColors.Error,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp),
            )
        }
    }
}

@Composable
fun HomigoPhoneField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    testTag: String? = "phone_input",
) {
    HomigoTextField(
        value = value,
        onValueChange = { raw -> onValueChange(PhoneUtils.formatInput03xx(raw)) },
        label = label,
        placeholder = hint,
        leadingIcon = Icons.Outlined.Phone,
        errorText = errorText,
        keyboardType = KeyboardType.Phone,
        imeAction = ImeAction.Done,
        modifier = modifier,
        testTag = testTag,
    )
}

@Composable
fun HomigoOtpField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    testTag: String? = "otp_input",
) {
    HomigoTextField(
        value = value,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(6)
            onValueChange(digits)
        },
        label = "6-Digit Code",
        placeholder = "123456",
        keyboardType = KeyboardType.NumberPassword,
        imeAction = ImeAction.Done,
        errorText = errorText,
        modifier = modifier,
        testTag = testTag,
    )
}

@Composable
fun HomigoFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    testTag: String? = null,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) HomigoColors.Primary else HomigoColors.Surface,
        animationSpec = tween(HomigoMotion.FastMs),
        label = "chipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else HomigoColors.Ink,
        animationSpec = tween(HomigoMotion.FastMs),
        label = "chipFg",
    )
    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(HomigoSpacing.PillRadius))
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(HomigoSpacing.PillRadius),
        color = bg,
        border = BorderStroke(1.dp, if (selected) HomigoColors.Primary else HomigoColors.Line),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun HomigoStatusPill(
    status: String,
    lang: LanguageCode,
    modifier: Modifier = Modifier,
) {
    val upper = status.uppercase()
    val (bg, fg, key) = when (upper) {
        "CONFIRMED", "APPROVED", "ACTIVE" -> Triple(HomigoColors.SuccessTint, HomigoColors.Success, "status_${upper.lowercase()}")
        "PENDING", "DRAFT" -> Triple(HomigoColors.WarningTint, HomigoColors.Warning, "status_${upper.lowercase()}")
        "COMPLETED" -> Triple(HomigoColors.TealTint, HomigoColors.Primary, "status_completed")
        "DECLINED", "REJECTED", "SUSPENDED", "DELETED" -> Triple(HomigoColors.ErrorTint, HomigoColors.Error, "status_${upper.lowercase()}")
        "CANCELLED" -> Triple(Color(0xFFF1F5F6), HomigoColors.Slate, "status_cancelled")
        else -> Triple(HomigoColors.TealTint, HomigoColors.Primary, status)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HomigoSpacing.PillRadius),
        color = bg,
    ) {
        Text(
            text = HomigoStrings.tr(lang, key),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun HomigoDemoRibbon(
    lang: LanguageCode,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HomigoSpacing.PillRadius),
        color = HomigoColors.AccentTint,
        border = BorderStroke(1.dp, HomigoColors.Accent.copy(alpha = 0.4f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Icon(
                Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = HomigoColors.Accent,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = HomigoStrings.tr(lang, "demo_badge"),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = HomigoColors.OnAccent,
            )
        }
    }
}

@Composable
fun HomigoLanguageToggle(
    language: LanguageCode,
    onToggle: (LanguageCode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val next = if (language == LanguageCode.EN) LanguageCode.UR else LanguageCode.EN
    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(HomigoSpacing.PillRadius))
            .clickable { onToggle(next) }
            .testTag("language_toggle"),
        shape = RoundedCornerShape(HomigoSpacing.PillRadius),
        color = HomigoColors.TealTint,
        border = BorderStroke(1.dp, HomigoColors.Aqua.copy(alpha = 0.45f)),
    ) {
        Text(
            text = if (language == LanguageCode.EN) "اردو / EN" else "EN / اردو",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = HomigoColors.Primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun HomigoOfflineBanner(
    visible: Boolean,
    lang: LanguageCode,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = visible, modifier = modifier) {
        Surface(
            color = HomigoColors.WarningTint,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = HomigoColors.Warning, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = HomigoStrings.tr(lang, "offline_banner"),
                    style = MaterialTheme.typography.labelMedium,
                    color = HomigoColors.Ink,
                )
            }
        }
    }
}

@Composable
fun HomigoFirebaseConfigBanner(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = visible, modifier = modifier) {
        Surface(
            color = HomigoColors.ErrorTint,
            border = BorderStroke(1.dp, HomigoColors.Error.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp),
            ) {
                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = HomigoColors.Error)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Local build does not include google-services.json. Add google-services.json in CI/local build for live Firebase Auth & Firestore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = HomigoColors.Ink,
                )
            }
        }
    }
}

@Composable
fun HomigoDisclaimerBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = HomigoColors.TealTint,
        border = BorderStroke(1.dp, HomigoColors.Aqua.copy(alpha = 0.35f)),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(12.dp),
        ) {
            Icon(
                Icons.Outlined.Info,
                contentDescription = null,
                tint = HomigoColors.Primary,
                modifier = Modifier.size(18.dp).padding(top = 2.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = HomigoColors.Ink,
            )
        }
    }
}

@Composable
fun HomigoEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(HomigoColors.TealTint),
        ) {
            Icon(icon, contentDescription = null, tint = HomigoColors.Primary, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            HomigoPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun HomigoErrorState(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HomigoCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = HomigoColors.ErrorTint,
        borderColor = HomigoColors.Error.copy(alpha = 0.3f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = HomigoColors.Error)
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = HomigoColors.Ink,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onRetry) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, tint = HomigoColors.Error, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(retryLabel, color = HomigoColors.Error, fontWeight = FontWeight.SemiBold)
        }
    }
}

data class HomigoNavTab(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val locked: Boolean = false,
)

@Composable
fun HomigoGlassBottomNav(
    tabs: List<HomigoNavTab>,
    selectedId: String,
    onSelect: (HomigoNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        shape = RoundedCornerShape(24.dp),
        color = HomigoColors.GlassWhite,
        border = BorderStroke(1.dp, HomigoColors.Line),
        shadowElevation = 10.dp,
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            tabs.forEach { tab ->
                val selected = tab.id == selectedId
                val tint = when {
                    tab.locked -> HomigoColors.Slate.copy(alpha = 0.5f)
                    selected -> HomigoColors.Primary
                    else -> HomigoColors.Slate
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) HomigoColors.TealTint else Color.Transparent)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .testTag("nav_tab_${tab.id}"),
                ) {
                    BadgedBox(
                        badge = {
                            when {
                                tab.locked -> {
                                    Icon(
                                        Icons.Outlined.Lock,
                                        contentDescription = "Locked",
                                        tint = HomigoColors.Slate,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                                tab.badgeCount > 0 -> {
                                    Badge(containerColor = HomigoColors.Accent, contentColor = Color.White) {
                                        Text("${tab.badgeCount.coerceAtMost(99)}")
                                    }
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun HomigoBrandLogo(
    size: Dp = 44.dp,
    stacked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(
            id = if (stacked) R.drawable.homigo_logo_stacked else R.drawable.homigo_logo_horizontal,
        ),
        contentDescription = "HOMIGO CARE Logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.height(size),
    )
}
