package network.flop.go.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import network.flop.go.app.data.CAMPAIGN_ENDS_AT_MILLIS
import network.flop.go.app.data.FlopWallet
import network.flop.go.app.data.VoucherSnapshot
import network.flop.go.app.data.UiState
import network.flop.go.app.ui.components.AppTopBar
import network.flop.go.app.ui.components.EmptyStateCard
import network.flop.go.app.ui.components.KeyLine
import network.flop.go.app.ui.components.LoadingPulseBox
import network.flop.go.app.ui.components.NeonCard
import network.flop.go.app.ui.components.RefreshIconButton
import network.flop.go.app.ui.components.SectionHeader
import network.flop.go.app.ui.components.StatTile
import network.flop.go.app.ui.components.StatusBanner
import network.flop.go.app.ui.components.BannerType
import network.flop.go.app.ui.components.StreakFlame
import network.flop.go.app.ui.components.CountdownTimer
import network.flop.go.app.ui.theme.Dimens
import network.flop.go.app.ui.theme.FlopTheme

/** Indonesian titles for the daily checklist task ids. */
private val TASK_TITLES = mapOf(
    "follow_x" to "Cek tweet @flop_labs",
    "claim_faucet" to "Klaim faucet harian",
    "spend_inference" to "Belanja inference settled",
    "check_voucher" to "Cek voucher di FLOPScan",
    "check_limits" to "Cek pool faucet"
)

@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    onOpenWallet: () -> Unit,
    onOpenClaim: () -> Unit,
    onOpenVoucher: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
        AppTopBar(
            title = "FLOP GO",
            showBack = false,
            actions = {
                RefreshIconButton(onClick = { viewModel.refresh() })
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
            item(key = "greeting", contentType = "greeting") {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.xs)) {
                    Text(
                        "Halo, Farmer",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Tetap konsisten farming hari ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "streak", contentType = "streak") {
                StreakFlame(days = state.streak, label = "hari streak farming")
            }

            item(key = "countdown", contentType = "countdown") {
                NeonCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                    Text(
                        "Kampanye voucher berakhir",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CountdownTimer(targetMillis = CAMPAIGN_ENDS_AT_MILLIS)
                }
            }

            item(key = "wallet", contentType = "wallet") {
                when (val w = state.wallet) {
                    null -> WalletMissingCard(onOpenWallet)
                    else -> WalletCard(wallet = w, vouchers = state.vouchers)
                }
            }

            item(key = "quick-actions", contentType = "quick-actions") {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.md)) {
                    SectionHeader("Aksi Cepat")
                    QuickActionGrid(
                        onOpenClaim = onOpenClaim,
                        onOpenVoucher = onOpenVoucher,
                        onOpenGuide = onOpenGuide,
                        onOpenSettings = onOpenSettings
                    )
                }
            }

            item(key = "faucet-pools", contentType = "faucet-pools") {
                FaucetPoolSection(state = state, onRetry = { viewModel.refresh() })
            }

            item(key = "network-stats", contentType = "network-stats") {
                NetworkStatsSection(state = state)
            }

            item(key = "checklist", contentType = "checklist") {
                ChecklistSection(state = state, onToggle = { id, done -> viewModel.toggleTask(id, done) })
            }
        }
    }
}

// ---------------------------------------------------------------- wallet card

@Composable
private fun WalletMissingCard(onOpenWallet: () -> Unit) {
    EmptyStateCard(
        icon = Icons.Filled.AccountBalanceWallet,
        title = "Belum ada wallet",
        body = "Buat wallet FLOP testnet untuk mulai farming dan klaim faucet.",
        actionLabel = "Buat / Impor Wallet",
        onAction = onOpenWallet
    )
}

@Composable
private fun WalletCard(wallet: FlopWallet, vouchers: UiState<VoucherSnapshot>) {
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    var expanded by rememberSaveable(wallet.address) { mutableStateOf(false) }
    val masked = wallet.address.take(6) + "…" + wallet.address.takeLast(4)

    NeonCard(
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
        modifier = Modifier.animateContentSize(tween(200))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.md)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f), CircleShape)
            ) {
                Icon(
                    Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Wallet FLOP", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (expanded) wallet.address else masked,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Tutup alamat" else "Tampilkan alamat penuh",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { expanded = !expanded }
            )
        }
        when (vouchers) {
            is UiState.Success -> {
                KeyLine(
                    label = "Saldo voucher",
                    value = FormatFlop.compact(vouchers.data.balanceFlopPlanck) + " FLOP",
                    valueColor = MaterialTheme.colorScheme.primary
                )
            }
            is UiState.Error -> KeyLine(label = "Saldo voucher", value = "—")
            UiState.Loading -> LoadingPulseBox(heightDp = 20)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("FLOP address", wallet.address))
                    expanded = true
                },
                shape = RoundedCornerShape(Dimens.cornerChip),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                    contentColor = MaterialTheme.colorScheme.secondary
                ),
                contentPadding = PaddingValues(horizontal = Dimens.lg, vertical = Dimens.sm),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(Dimens.xs))
                Text("Salin alamat", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ------------------------------------------------------------ quick actions

private data class QuickAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun QuickActionGrid(
    onOpenClaim: () -> Unit,
    onOpenVoucher: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val actions = listOf(
        QuickAction("Klaim Faucet", Icons.Filled.Bolt, onOpenClaim),
        QuickAction("Voucher", Icons.Filled.ConfirmationNumber, onOpenVoucher),
        QuickAction("Panduan", Icons.Filled.MenuBook, onOpenGuide),
        QuickAction("Pengaturan", Icons.Filled.Settings, onOpenSettings)
    )
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.md)) {
        actions.chunked(2).forEach { rowPair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.md), modifier = Modifier.fillMaxWidth()) {
                rowPair.forEach { action ->
                    QuickActionTile(action = action, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(action: QuickAction, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by collectIsPressedAsState(interaction)
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "quickScale")
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(Dimens.cornerTile),
        modifier = modifier
            .heightIn(min = 96.dp)
            .scale(scale)
            .clickable(
                interactionSource = interaction,
                indication = ripple
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                action.onClick()
            }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.sm),
            modifier = Modifier.padding(Dimens.lg)
        ) {
            Icon(action.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Text(
                action.label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ----------------------------------------------------------- faucet pools

@Composable
private fun FaucetPoolSection(state: DashboardUiState, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.md)) {
        SectionHeader("Pool Faucet")
        when (val limits = state.limits) {
            UiState.Loading -> LoadingPulseBox(heightDp = 120, label = "Memuat pool faucet…")
            is UiState.Error -> Column(verticalArrangement = Arrangement.spacedBy(Dimens.md)) {
                StatusBanner(
                    type = if (limits.message.startsWith("Offline")) BannerType.Offline else BannerType.Error,
                    message = limits.message,
                    retryLabel = "Coba lagi",
                    onRetry = onRetry
                )
            }
            is UiState.Success -> {
                val l = limits.data
                NeonCard {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(open = l.faucetOpen, funded = l.funded)
                        Text(
                            if (l.faucetOpen) "Faucet terbuka" else "Faucet tertutup",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm), modifier = Modifier.fillMaxWidth()) {
                        StatTile(
                            label = "Sisa cap harian",
                            value = FormatFlop.wholeFlop(l.dailyCapRemainingFlop) + " FLOP",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Sisa refill",
                            value = FormatFlop.wholeFlop(l.refillRemainingFlop) + " FLOP",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm), modifier = Modifier.fillMaxWidth()) {
                        StatTile(
                            label = "Grant",
                            value = FormatFlop.wholeFlop(l.grantFlop) + " FLOP",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Refill",
                            value = FormatFlop.wholeFlop(l.refillFlop) + " FLOP",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (l.nextFreeAt != null) {
                        KeyLine(label = "Refill gratis berikutnya", value = l.nextFreeAt)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(open: Boolean, funded: Boolean) {
    val extra = FlopTheme.extra
    val (color, label) = when {
        open && funded -> extra.success to "AKTIF"
        open -> extra.warning to "TIPIS"
        else -> MaterialTheme.colorScheme.error to "TUTUP"
    }
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50),
        modifier = Modifier.heightIn(min = 32.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.xs)
        )
    }
}

// --------------------------------------------------------- network stats

@Composable
private fun NetworkStatsSection(state: DashboardUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.md)) {
        SectionHeader("Statistik Jaringan")
        when (val stats = state.stats) {
            UiState.Loading -> LoadingPulseBox(heightDp = 96, label = "Memuat statistik…")
            is UiState.Error -> StatusBanner(
                type = if (stats.message.startsWith("Offline")) BannerType.Offline else BannerType.Error,
                message = stats.message
            )
            is UiState.Success -> {
                val s = stats.data
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm), modifier = Modifier.fillMaxWidth()) {
                    StatTile(
                        label = "Agent aktif",
                        value = s.activeAgents.toString(),
                        modifier = Modifier.weight(1f),
                        valueColor = MaterialTheme.colorScheme.secondary
                    )
                    StatTile(
                        label = "Miner terdaftar",
                        value = s.registeredMiners.toString(),
                        modifier = Modifier.weight(1f),
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                }
                StatTile(
                    label = "Blok terakhir",
                    value = "#${s.latestBlockNumber}",
                    sub = "${s.totalAccounts} akun • ${s.totalTransactions} transaksi"
                )
            }
        }
    }
}

// ------------------------------------------------------------- checklist

@Composable
private fun ChecklistSection(state: DashboardUiState, onToggle: (String, Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.md)) {
        SectionHeader("Rutinitas Hari Ini")
        NeonCard {
            state.checklist.forEach { (id, done) ->
                ChecklistRow(
                    title = TASK_TITLES[id] ?: id,
                    done = done,
                    onToggle = { onToggle(id, !done) }
                )
            }
        }
    }
}

@Composable
private fun ChecklistRow(title: String, done: Boolean, onToggle: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val checkScale by animateFloatAsState(if (done) 1.15f else 1f, label = "checkScale")
    val settleScale by animateFloatAsState(if (done) 1f else 0.9f, tween(200), label = "checkSettle")
    val scale = if (done) checkSettle else checkScale
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.md),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            }
            .padding(vertical = Dimens.xs)
    ) {
        Checkbox(checked = done, onCheckedChange = null)
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        AnimatedVisibility(visible = done) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = FlopTheme.extra.success,
                modifier = Modifier.size(24.dp).scale(scale)
            )
        }
    }
}
