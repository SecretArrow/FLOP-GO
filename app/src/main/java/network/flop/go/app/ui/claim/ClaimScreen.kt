package network.flop.go.app.ui.claim

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import network.flop.go.app.data.ClaimResult
import network.flop.go.app.data.UiState
import network.flop.go.app.ui.FormatFlop
import network.flop.go.app.ui.components.AppTopBar
import network.flop.go.app.ui.components.BannerType
import network.flop.go.app.ui.components.KeyLine
import network.flop.go.app.ui.components.LoadingPulseBox
import network.flop.go.app.ui.components.NeonCard
import network.flop.go.app.ui.components.PrimaryButton
import network.flop.go.app.ui.components.RefreshIconButton
import network.flop.go.app.ui.components.SectionHeader
import network.flop.go.app.ui.components.StatTile
import network.flop.go.app.ui.components.StatusBanner
import network.flop.go.app.ui.theme.Dimens
import network.flop.go.app.ui.theme.FlopTheme

@Composable
fun ClaimScreen(viewModel: ClaimViewModel) {
    val limits by viewModel.limits.collectAsStateWithLifecycle()
    val wallet by viewModel.wallet.collectAsStateWithLifecycle()
    val claimState by viewModel.claimState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
        AppTopBar(
            title = "Klaim Faucet",
            showBack = true,
            onBack = { (context as? android.app.Activity)?.finish() },
            actions = {
                RefreshIconButton(onClick = { viewModel.refreshBeforeStart() })
            }
        )
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = Dimens.screenHPad,
                end = Dimens.screenHPad,
                top = Dimens.sm,
                bottom = Dimens.xxl
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.listGap),
            modifier = Modifier.fillMaxWidth()
        ) {
            // faucet status + pool numbers
            item(key = "status", contentType = "status") {
                when (val l = limits) {
                    UiState.Loading -> LoadingPulseBox(heightDp = 140, label = "Memuat status faucet…")
                    is UiState.Error -> StatusBanner(
                        type = if (l.message.startsWith("Offline")) BannerType.Offline else BannerType.Error,
                        message = l.message,
                        retryLabel = "Coba lagi",
                        onRetry = { viewModel.refreshBeforeStart() }
                    )
                    is UiState.Success -> {
                        val data = l.data
                        NeonCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                            SectionHeader("Status faucet")
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm)) {
                                Text(
                                    if (data.faucetOpen) "TERBUKA" else "TERTUTUP",
                                    color = if (data.faucetOpen) FlopTheme.extra.success else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    if (data.funded) "• pool terdanai" else "• pool tipis",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm), modifier = Modifier.fillMaxWidth()) {
                                StatTile(
                                    label = "Sisa cap harian",
                                    value = FormatFlop.wholeFlop(data.dailyCapRemainingFlop) + " FLOP",
                                    modifier = Modifier.weight(1f)
                                )
                                StatTile(
                                    label = "Sisa refill",
                                    value = FormatFlop.wholeFlop(data.refillRemainingFlop) + " FLOP",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            KeyLine(label = "Grant", value = FormatFlop.wholeFlop(data.grantFlop) + " FLOP")
                            KeyLine(label = "Refill", value = FormatFlop.wholeFlop(data.refillFlop) + " FLOP")
                        }
                    }
                }
            }

            // wallet address row
            item(key = "wallet-row", contentType = "wallet") {
                when (val w = wallet) {
                    null -> StatusBanner(
                        type = BannerType.Info,
                        message = "Buat wallet dulu di menu Wallet sebelum klaim."
                    )
                    else -> NeonCard(borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)) {
                        KeyLine(label = "Wallet", value = w.address.take(10) + "…" + w.address.takeLast(6), mono = true)
                    }
                }
            }

            // claim area
            item(key = "claim", contentType = "claim") {
                when (val s = claimState) {
                    ClaimUiState.Idle -> PrimaryButton(
                        text = "Klaim Sekarang",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.claim()
                        },
                        leadingIcon = Icons.Filled.Bolt,
                        enabled = wallet != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ClaimUiState.Processing -> Column(verticalArrangement = Arrangement.spacedBy(Dimens.md)) {
                        LoadingPulseBox(heightDp = 72, label = "Menandatangani & mengirim…")
                    }
                    is ClaimUiState.Result -> ClaimResultCard(
                        outcome = s.outcome,
                        onRetry = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.resetToIdle()
                            viewModel.claim()
                        },
                        onReset = { viewModel.resetToIdle() }
                    )
                }
            }

            // explanatory note
            item(key = "note", contentType = "note") {
                NeonCard(borderColor = MaterialTheme.colorScheme.outline) {
                    Text(
                        "Refill 10 FLOP/24 jam butuh belanja settled ≥ 0,5 FLOP",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ClaimResultCard(
    outcome: ClaimResult,
    onRetry: () -> Unit,
    onReset: () -> Unit
) {
    val extra = FlopTheme.extra
    AnimatedVisibility(
        visible = true,
        enter = slideInVertically { it / 3 } + fadeIn(),
        exit = fadeOut()
    ) {
        when (outcome) {
            is ClaimResult.Success -> {
                NeonCard(borderColor = extra.success.copy(alpha = 0.55f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.md)
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = extra.success,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            "Berhasil: +${FormatFlop.wholeFlop(outcome.amountFlop)} FLOP",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = extra.success
                        )
                    }
                    Text("Tx hash", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        outcome.txHash,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PrimaryButton(
                        text = "Klaim Lagi",
                        onClick = onReset,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            is ClaimResult.Pending -> {
                NeonCard(borderColor = extra.warning.copy(alpha = 0.55f)) {
                    Text(
                        "Pending",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = extra.warning
                    )
                    Text(outcome.reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PrimaryButton(
                        text = "Oke",
                        onClick = onReset,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            is ClaimResult.Error -> {
                NeonCard(borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.55f)) {
                    Text(
                        "Gagal",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(outcome.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (outcome.retryAfterSeconds != null) {
                        RetryAfterLine(seconds = outcome.retryAfterSeconds)
                    }
                    PrimaryButton(
                        text = "Coba Lagi",
                        onClick = onRetry,
                        leadingIcon = Icons.Filled.Replay,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/** Live countdown of the retryAfter seconds. */
@Composable
private fun RetryAfterLine(seconds: Long?) {
    val s = seconds ?: return
    var remaining by remember(s) { mutableLongStateOf(s) }
    LaunchedEffect(s) {
        while (remaining > 0) {
            delay(1000)
            remaining -= 1
        }
    }
    Text(
        "Coba lagi dalam $remaining dtk",
        style = MaterialTheme.typography.bodyMedium,
        color = FlopTheme.extra.warning
    )
}
