package cloud.personalcontrol.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cloud.personalcontrol.app.BuildConfig
import cloud.personalcontrol.app.ui.MainUiState
import cloud.personalcontrol.app.ui.theme.PcColors
import cloud.personalcontrol.app.util.formatCents

@Composable
fun ProfileScreen(
    state: MainUiState,
    onToggleBiometric: (Boolean) -> Unit,
    onLogout: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PcColors.Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Conta & Contas",
                color = PcColors.TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        item {
            SectionCard(title = "Usuário conectado") {
                Text(
                    text = state.user?.name ?: "Carregando...",
                    color = PcColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = state.user?.email ?: "",
                    color = PcColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "Servidor: ${BuildConfig.API_BASE_URL}",
                    color = PcColors.TextSecondary,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        item {
            SectionCard(title = "Segurança") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = PcColors.Primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Bloqueio por biometria",
                                color = PcColors.TextPrimary,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Exigir digital, rosto ou PIN ao abrir o app",
                                color = PcColors.TextSecondary,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    Switch(
                        checked = state.biometricLockEnabled,
                        onCheckedChange = onToggleBiometric,
                    )
                }
            }
        }

        item {
            Text(
                text = "Minhas Contas (${state.accounts.size})",
                color = PcColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        items(state.accounts, key = { it.id }) { account ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PcColors.Surface)
                    .border(1.dp, PcColors.Border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(account.name, color = PcColors.TextPrimary, fontWeight = FontWeight.Medium)
                    Text(account.kind, color = PcColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
                }
                Text(
                    text = formatCents(account.balanceCents),
                    color = if (account.balanceCents >= 0) PcColors.Income else PcColors.Expense,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onLogout,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PcColors.Expense),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Text("  Sair da conta", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
