package network.flop.go.app.ui.voucher

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import network.flop.go.app.data.UiState
import network.flop.go.app.data.VoucherStream
import network.flop.go.app.data.VoucherSnapshot
import network.flop.go.app.ui.FormatFlop
import network.flop.go.app.ui.components.AppTopBar
import network.flop.go.app.ui.components.BannerType
import network.flop.go.app.ui.components.EmptyStateCard
import network.flop.go.app.ui.components.KeyLine
import network.flop.go.app.ui.components.LoadingPulseBox
import network.flop.go.app.ui.components.NeonCard
import network.flop.go.app.ui.components.RefreshIconButton
import network.flop.go.app.ui.components.SectionHeader
import network.flop.go.app.ui.components.SecondaryButton
import network.flop.go.app.ui.components.StatTile
import network.flop.go.app.ui.components.StatusBanner
import network.flop.go.app.ui.theme.Dimens
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun VoucherScreen(viewModel: VoucherViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
        AppTopBar(
            title = "Voucher",
            showBack = true,
            onBack = { (context as? android.app.Activity)?.finish() },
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
            // wallet-less empty state
            val snap = state.snapshot
            if (snap is UiState.Error && snap.message == "Belum ada wallet") {
                item(key = "empty", contentType = "empty") {
                    EmptyStateCard(
                        icon = Icons.Filled.ConfirmationNumber,
                        title = "Belum ada wallet",
                        body = "Voucher tampil setelah kamu membuat wallet dan mulai farming."
                    )
                }
            } else {
                item(key = "snapshot", contentType = "snapshot") {
                    when (val snap = state.snapshot) {
                        UiState.Loading -> LoadingPulseBox(heightDp = 150, label = "Memuat snapshot voucher…")
                        is UiState.Error -> StatusBanner(
                            type = if (snap.message.startsWith("Offline")) BannerType.Offline else BannerType.Error,
                            message = snap.message,
                            retryLabel = "Coba lagi",
                            onRetry = { viewModel.refresh() }
                        )
                        is UiState.Success -> SnapshotCard(snapshot = snap.data)
                    }
                }

                item(key = "open-scan", contentType = "action") {
                    val address = (state.snapshot as? UiState.Success<VoucherSnapshot>)?.data?.address
                    SecondaryButton(
                        text = "Buka di FLOPScan",
                        onClick = {
                            val url = "https://testnet.flopscan.io/account/$address"
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        },
                        leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                        enabled = address != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // voucher streams list
            if (state.snapshot is UiState.Success<VoucherSnapshot>) {
                val streams = (state.snapshot as UiState.Success<VoucherSnapshot>).data.agentVouchers
                if (streams.isEmpty()) {
                    item(key = "streams-empty", contentType = "empty") {
                        EmptyStateCard(
                            icon = Icons.Filled.ConfirmationNumber,
                            title = "Belum ada voucher",
                            body = "Voucher Agent muncul setelah settlement transaksi inference kamu."
                        )
                    }
                } else {
                    item(key = "streams-header", contentType = "header") {
                        SectionHeader("Voucher stream")
                    }
                    items(streams, key = { it.instrument }, contentType = { "stream" }) { stream ->
                        VoucherStreamRow(stream)
                    }
                }
            }

            // network stats row
            item(key = "stats", contentType = "stats") {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.md)) {
                    SectionHeader("Jaringan")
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
                                    modifier = Modifier.weight(1f)
                                )
                                StatTile(
                                    label = "Miner terdaftar",
                                    value = s.registeredMiners.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotCard(snapshot: VoucherSnapshot) {
    NeonCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
        SectionHeader("Snapshot akun", trailing = {
            Icon(
                Icons.Filled.Verified,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(0.dp)
            )
        })
        KeyLine(
            label = "Saldo",
            value = FormatFlop.planckToFlop(snapshot.balanceFlopPlanck) + " FLOP",
            valueColor = MaterialTheme.colorScheme.primary
        )
        KeyLine(label = "Nonce", value = snapshot.nonce?.toString() ?: "—", mono = true)
        KeyLine(label = "Tx count", value = snapshot.txCount?.toString() ?: "—", mono = true)
        KeyLine(label = "Diambil", value = formatTime(snapshot.fetchedAtMillis))
    }
}

@Composable
private fun VoucherStreamRow(stream: VoucherStream) {
    NeonCard {
        KeyLine(label = "Instrument", value = stream.instrument)
        KeyLine(label = "Available", value = FormatFlop.compact(stream.available) + " FLOP", valueColor = MaterialTheme.colorScheme.secondary)
        KeyLine(label = "Escrowed", value = FormatFlop.compact(stream.escrowed) + " FLOP")
    }
}

private fun formatTime(millis: Long): String {
    val t = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    return t.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm"))
}
