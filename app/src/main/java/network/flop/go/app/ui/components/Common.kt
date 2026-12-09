package network.flop.go.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import network.flop.go.app.ui.theme.Dimens
import network.flop.go.app.ui.theme.FlopTheme

// ---------------------------------------------------------------- StatusBanner

enum class BannerType { Info, Success, Error, Offline, Loading }

/**
 * Inline banner (replaces Toast/Snackbar). Slide-in + fade; optional retry button.
 */
@Composable
fun StatusBanner(
    type: BannerType,
    message: String,
    modifier: Modifier = Modifier,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null
) {
    val extra = FlopTheme.extra
    val (icon, tint, bg) = when (type) {
        BannerType.Info -> Triple(Icons.Filled.Info, extra.cyan, extra.cyan.copy(alpha = 0.12f))
        BannerType.Success -> Triple(Icons.Filled.CheckCircle, extra.success, extra.success.copy(alpha = 0.12f))
        BannerType.Error -> Triple(Icons.Filled.ErrorOutline, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
        BannerType.Offline -> Triple(Icons.Filled.CloudOff, extra.warning, extra.warning.copy(alpha = 0.14f))
        BannerType.Loading -> Triple(Icons.Filled.Schedule, extra.textSecondary, extra.textSecondary.copy(alpha = 0.12f))
    }
    AnimatedVisibility(
        visible = true,
        enter = slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(220)),
        exit = fadeOut(tween(180)),
        modifier = modifier
    ) {
        Surface(
            color = bg,
            shape = RoundedCornerShape(Dimens.cornerTile),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.md),
                modifier = Modifier.padding(horizontal = Dimens.lg, vertical = Dimens.md)
            ) {
                PulseDot(enabled = type == BannerType.Loading, color = tint) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (retryLabel != null && onRetry != null) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.textButtonColors(),
                        contentPadding = PaddingValues(horizontal = Dimens.sm, vertical = Dimens.xs)
                    ) {
                        Text(retryLabel, color = tint, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Optional pulsing wrapper used for the Loading banner icon. */
@Composable
private fun PulseDot(enabled: Boolean, color: Color, content: @Composable () -> Unit) {
    if (!enabled) {
        content()
        return
    }
    val transition = rememberInfiniteTransition(label = "bannerPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "bannerAlpha"
    )
    Box(modifier = Modifier.size(24.dp)) {
        Box(modifier = Modifier.alpha(alpha)) { content() }
    }
}

// ------------------------------------------------------------------ NeonCard

/**
 * Card with neon border + subtle container tint. The app's base surface for content.
 */
@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(Dimens.cornerCard),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.md),
            modifier = Modifier.padding(Dimens.cardInner)
        ) { content() }
    }
}

// ------------------------------------------------------------------ Buttons

/**
 * Primary CTA: lime/neon, dark text, press scale animation + haptics handled by caller.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "primaryScale")
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(Dimens.cornerButton),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(
            start = Dimens.lg, end = Dimens.lg, top = 14.dp, bottom = 14.dp
        ),
        modifier = modifier
            .height(Dimens.buttonHeight)
            .scale(scale)
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.size(Dimens.sm))
        }
        Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

/**
 * Secondary CTA: outline/tonal style with press scale.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "secondaryScale")
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(Dimens.cornerButton),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.secondary,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
        contentPadding = PaddingValues(
            start = Dimens.lg, end = Dimens.lg, top = 14.dp, bottom = 14.dp
        ),
        modifier = modifier
            .height(Dimens.buttonHeight)
            .scale(scale)
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.size(Dimens.sm))
        }
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

// ------------------------------------------------------------------ StatTile

/** Compact metric tile: label + value + optional sub-line. */
@Composable
fun StatTile(
    label: String,
    value: String,
    sub: String? = null,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(Dimens.cornerTile),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.xs),
            modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.md)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = valueColor
            )
            if (sub != null) {
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ------------------------------------------------------------- SectionHeader

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

// ---------------------------------------------------------------- StreakFlame

/** Streak flame with size scaling by days (cap at 7) + label. */
@Composable
fun StreakFlame(days: Int, label: String, modifier: Modifier = Modifier) {
    val extra = FlopTheme.extra
    val scale by animateFloatAsState(1f + (days.coerceAtMost(7) / 7f) * 0.25f, label = "flameScale")
    NeonCard(borderColor = extra.pink.copy(alpha = 0.5f), modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.md)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(extra.pink.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
            ) {
                Icon(
                    Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = extra.pink,
                    modifier = Modifier.size(26.dp).scale(scale)
                )
            }
            Column {
                Text(
                    "$days",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = extra.pink
                )
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ------------------------------------------------------------- LoadingPulseBox

/** Pulse-placeholder content box used while data loads. */
@Composable
fun LoadingPulseBox(heightDp: Int, modifier: Modifier = Modifier, label: String? = null) {
    val transition = rememberInfiniteTransition(label = "pulseBox")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulseBoxAlpha"
    )
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha),
        shape = RoundedCornerShape(Dimens.cornerCard),
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (label != null) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// -------------------------------------------------------------- EmptyStateCard

/** Empty-state card: icon, title, body, optional action button. */
@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    NeonCard(modifier = modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.outline) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.sm),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.lg)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(40.dp))
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(Dimens.xs))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(Dimens.cornerButton),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = Dimens.xl, vertical = Dimens.sm),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ AppTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    showBack: Boolean,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        },
        navigationIcon = {
            if (showBack) {
                IconButton(onClick = { onBack?.invoke() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            }
        },
        actions = actions ?: {},
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color.Transparent
        ),
        modifier = modifier
    )
}

// ------------------------------------------------------------- CountdownTimer

/**
 * Ticking countdown "3h 4m 5s" style, one LaunchedEffect loop with delay(1000).
 * Renders "Selesai" once target passes.
 */
@Composable
fun CountdownTimer(targetMillis: Long, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(targetMillis) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val remaining = (targetMillis - now).coerceAtLeast(0L)
    val text = if (remaining <= 0L) {
        "Selesai"
    } else {
        val totalSec = remaining / 1000
        val d = totalSec / 86400
        val h = (totalSec % 86400) / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        if (d > 0) "$d hr $h jm $m mnt" else "$h jm $m mnt $s dtk"
    }
    Text(
        text,
        style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}

// --------------------------------------------------------------- RefreshIcon

/** Standard refresh icon button (48dp touch target). */
@Composable
fun RefreshIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, contentDescription: String = "Muat ulang") {
    IconButton(onClick = onClick, modifier = modifier.size(Dimens.iconButtonSize)) {
        Icon(Icons.Filled.Refresh, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.secondary)
    }
}

// ------------------------------------------------------------------ KeyLine

/** Small helper row: label left, value right (monospace optional). */
@Composable
fun KeyLine(label: String, value: String, mono: Boolean = false, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (mono) FontFamily.Monospace else null
            ),
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}
