package network.flop.go.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import network.flop.go.app.ui.components.AppTopBar
import network.flop.go.app.ui.components.BannerType
import network.flop.go.app.ui.components.NeonCard
import network.flop.go.app.ui.components.PrimaryButton
import network.flop.go.app.ui.components.SectionHeader
import network.flop.go.app.ui.components.StatusBanner
import network.flop.go.app.ui.theme.Dimens
import java.util.Locale

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val reminderHour by viewModel.reminderHour.collectAsStateWithLifecycle()
    val notifDaily by viewModel.notifDaily.collectAsStateWithLifecycle()
    val notifFaucet by viewModel.notifFaucet.collectAsStateWithLifecycle()
    val notifVoucher by viewModel.notifVoucher.collectAsStateWithLifecycle()
    val verify by viewModel.verify.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
        AppTopBar(
            title = "Pengaturan",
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
            item(key = "theme", contentType = "theme") {
                NeonCard {
                    SectionHeader("Tema")
                    listOf(
                        "system" to "Sistem",
                        "dark" to "Gelap",
                        "light" to "Terang"
                    ).forEach { (value, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(vertical = Dimens.xs)
                        ) {
                            RadioButton(
                                selected = theme == value,
                                onClick = { viewModel.setTheme(value) }
                            )
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                when (value) {
                                    "dark" -> Icons.Filled.DarkMode
                                    "light" -> Icons.Filled.LightMode
                                    else -> Icons.Filled.AutoMode
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            item(key = "reminder", contentType = "reminder") {
                NeonCard {
                    SectionHeader("Jam pengingat")
                    Text(
                        "Jam pengingat: %02d:00".format(Locale.US, reminderHour),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = reminderHour.toFloat(),
                        onValueChange = { viewModel.setReminderHour(it.toInt()) },
                        valueRange = 1f..23f,
                        steps = 21
                    )
                    Text(
                        "Pengingat harian muncul pada jam ini setiap hari farming.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "notifications", contentType = "notifications") {
                NeonCard {
                    SectionHeader("Notifikasi", trailing = {
                        Icon(
                            Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    })
                    ToggleRow(
                        title = "Pengingat harian",
                        subtitle = "Rutinitas farming tiap hari",
                        checked = notifDaily,
                        onChecked = { viewModel.setNotifDaily(it) }
                    )
                    ToggleRow(
                        title = "Status faucet",
                        subtitle = "Hasil klaim & status pool",
                        checked = notifFaucet,
                        onChecked = { viewModel.setNotifFaucet(it) }
                    )
                    ToggleRow(
                        title = "Voucher & saldo",
                        subtitle = "Perubahan voucher Agent",
                        checked = notifVoucher,
                        onChecked = { viewModel.setNotifVoucher(it) }
                    )
                }
            }

            item(key = "verify", contentType = "verify") {
                NeonCard(borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)) {
                    SectionHeader("Koneksi jaringan", trailing = {
                        Icon(
                            Icons.Filled.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    })
                    when (verify) {
                        VerifyState.Idle -> Text(
                            "Cek genesis hash faucet untuk memastikan kamu terhubung ke jaringan resmi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        VerifyState.Checking -> StatusBanner(
                            type = BannerType.Loading,
                            message = "Memverifikasi genesis hash…"
                        )
                        VerifyState.Ok -> StatusBanner(
                            type = BannerType.Success,
                            message = "Genesis hash cocok — jaringan resmi"
                        )
                        is VerifyState.Failed -> StatusBanner(
                            type = BannerType.Error,
                            message = verify.message
                        )
                    }
                    PrimaryButton(
                        text = "Uji Koneksi Faucet",
                        onClick = { viewModel.testFaucetConnection() },
                        enabled = verify !is VerifyState.Checking,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "about", contentType = "about") {
                NeonCard {
                    SectionHeader("Tentang")
                    AboutLine(label = "Aplikasi", value = "FLOP GO")
                    AboutLine(label = "Versi", value = "1.0.0")
                    AboutLine(label = "Kampanye", value = "Airdrop Agent 1,2 M FLOP")
                    TextButton(
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/SecretArrow/FLOP-GO"))
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            "github.com/SecretArrow/FLOP-GO",
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.md),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun AboutLine(label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}
