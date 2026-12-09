package network.flop.go.app.ui.guide

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import network.flop.go.app.ui.components.AppTopBar
import network.flop.go.app.ui.components.NeonCard
import network.flop.go.app.ui.components.SectionHeader
import network.flop.go.app.ui.theme.Dimens
import network.flop.go.app.ui.theme.FlopTheme

private data class GuideStep(val title: String, val body: String)

private val STEPS = listOf(
    GuideStep(
        "Buat wallet ed25519",
        "Wallet FLOP testnet memakai ed25519 dengan alamat SS58 (prefix 42). Buat atau impor mnemonic langsung di app, lalu simpan seed phrase offline."
    ),
    GuideStep(
        "Klaim faucet",
        "Ambil grant 1 FLOP untuk modal awal. Refill 10 FLOP per 24 jam hanya terbuka jika belanja settled minimal 0,5 FLOP."
    ),
    GuideStep(
        "Belanja inference nyata",
        "Gunakan saldo di chat.flop.network. Variasikan model dan prompt — transaksi inference inilah yang dibayar dan dihitung sebagai skor farming."
    ),
    GuideStep(
        "Voucher Agent di-mint saat settlement",
        "Setiap settlement finalized mencetak voucher Agent ke wallet kamu. Cek saldo dan stream voucher di FLOPScan."
    ),
    GuideStep(
        "Pro-rata saat genesis",
        "Total 1,2 M FLOP dibagikan pro-rata sesuai voucher saat genesis. Pro-rata lainnya mengikuti rasio 3:1."
    )
)

private val FAIR_RULES = listOf(
    "Satu peserta hanya satu skor.",
    "Multi-wallet untuk memperbesar skor akan didiskualifikasi.",
    "Komputasi di devnet atau lewat free-broker tidak dihitung.",
    "Skor dihitung dari komputasi yang benar-benar dibayar."
)

private val ANTI_SCAM = listOf(
    "Tidak ada Discord atau Telegram resmi FLOP.",
    "Email resmi hanya security@flop.finance.",
    "Verifikasi genesis hash 0x918abd…cfd800 sebelum transaksi.",
    "Selalu mulai dari flop.finance/official."
)

private val LINKS = listOf(
    "x.com/flop_labs" to "https://x.com/flop_labs",
    "chat.flop.network" to "https://chat.flop.network",
    "faucet.flop.network" to "https://faucet.flop.network",
    "testnet.flopscan.io" to "https://testnet.flopscan.io",
    "flop.finance/official" to "https://flop.finance/official",
    "docs.flop.network" to "https://docs.flop.network"
)

@Composable
fun GuideScreen() {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
        AppTopBar(
            title = "Panduan",
            showBack = true,
            onBack = { (LocalContext.current as? android.app.Activity)?.finish() }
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
            items(STEPS.size, key = { "step-$it" }, contentType = { "step" }) { index ->
                StepCard(number = index + 1, step = STEPS[index])
            }

            item(key = "fair-rules", contentType = "rules") {
                RulesCard(
                    title = "Aturan Fair",
                    icon = Icons.Filled.Gavel,
                    rules = FAIR_RULES,
                    borderColor = FlopTheme.extra.warning.copy(alpha = 0.5f)
                )
            }

            item(key = "anti-scam", contentType = "scam") {
                RulesCard(
                    title = "Anti-Scam",
                    icon = Icons.Filled.Security,
                    rules = ANTI_SCAM,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                )
            }

            item(key = "links", contentType = "links") {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.md)) {
                    SectionHeader("Tautan resmi")
                    LINKS.forEach { (label, url) ->
                        LinkChip(label = label, url = url) {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCard(number: Int, step: GuideStep) {
    NeonCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.md)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), CircleShape)
            ) {
                Text(
                    "$number",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                step.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f)
            )
        }
        Text(step.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RulesCard(title: String, icon: ImageVector, rules: List<String>, borderColor: Color) {
    NeonCard(borderColor = borderColor) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.md)) {
            Icon(icon, contentDescription = null, tint = borderColor, modifier = Modifier.size(24.dp))
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
        rules.forEach { rule ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.md)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(borderColor, CircleShape)
                )
                Text(rule, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun LinkChip(label: String, url: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(Dimens.cornerChip),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md),
            modifier = Modifier.padding(horizontal = Dimens.lg, vertical = Dimens.md)
        ) {
            Icon(
                Icons.Filled.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
