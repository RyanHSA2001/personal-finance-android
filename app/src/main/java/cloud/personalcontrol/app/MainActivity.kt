package cloud.personalcontrol.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cloud.personalcontrol.app.ui.MainViewModel
import cloud.personalcontrol.app.ui.components.QuickAddSheet
import cloud.personalcontrol.app.ui.screens.CardsScreen
import cloud.personalcontrol.app.ui.screens.GoalsScreen
import cloud.personalcontrol.app.ui.screens.HomeScreen
import cloud.personalcontrol.app.ui.screens.LoginScreen
import cloud.personalcontrol.app.ui.screens.ProfileScreen
import cloud.personalcontrol.app.ui.screens.TransactionsScreen
import cloud.personalcontrol.app.ui.theme.PcColors
import cloud.personalcontrol.app.ui.theme.PersonalControlTheme

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Início", Icons.Default.Home),
    TRANSACTIONS("Extrato", Icons.AutoMirrored.Filled.ReceiptLong),
    GOALS("Metas", Icons.Default.Flag),
    CARDS("Cartões", Icons.Default.CreditCard),
    PROFILE("Contas", Icons.Default.AccountBalanceWallet),
}

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val app = application as PersonalControlApp
        MainViewModel.factory(app.repository)
    }

    private val isBiometricUnlocked = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val darkBg = PcColors.Background.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(darkBg),
            navigationBarStyle = SystemBarStyle.dark(darkBg),
        )

        val app = application as PersonalControlApp
        if (!app.tokenStore.isBiometricLockEnabled()) {
            isBiometricUnlocked.value = true
        }

        handleWidgetIntent(intent)

        setContent {
            PersonalControlTheme {
                PersonalControlRoot(
                    viewModel = viewModel,
                    isBiometricUnlocked = isBiometricUnlocked.value,
                    onRequestBiometricUnlock = { promptBiometricUnlock() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false) == true) {
            viewModel.openQuickAdd()
            intent.removeExtra(EXTRA_OPEN_QUICK_ADD)
        }
    }

    private fun promptBiometricUnlock() {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        val canAuth = BiometricManager.from(this).canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            isBiometricUnlocked.value = true
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    isBiometricUnlocked.value = true
                }
            },
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("PersonalControl")
            .setSubtitle("Confirme sua identidade para acessar suas finanças")
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(info)
    }

    companion object {
        const val EXTRA_OPEN_QUICK_ADD = "open_quick_add"
    }
}

@Composable
private fun PersonalControlRoot(
    viewModel: MainViewModel,
    isBiometricUnlocked: Boolean,
    onRequestBiometricUnlock: () -> Unit,
) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val loginLoading by viewModel.loginLoading.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()

    if (!isLoggedIn) {
        LoginScreen(
            isLoading = loginLoading,
            errorMessage = loginError,
            onLogin = viewModel::login,
        )
        return
    }

    if (state.biometricLockEnabled && !isBiometricUnlocked) {
        LaunchedEffect(Unit) {
            onRequestBiometricUnlock()
        }
        BiometricLockScreen(onUnlock = onRequestBiometricUnlock)
        return
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        containerColor = PcColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::openQuickAdd,
                shape = CircleShape,
                containerColor = PcColors.Primary,
                contentColor = PcColors.OnPrimary,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Lançar")
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = PcColors.Surface,
                contentColor = PcColors.TextPrimary,
            ) {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = PcColors.Primary,
                            selectedTextColor = PcColors.Primary,
                            indicatorColor = PcColors.Primary.copy(alpha = 0.16f),
                            unselectedIconColor = PcColors.TextSecondary,
                            unselectedTextColor = PcColors.TextSecondary,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                AppTab.HOME -> HomeScreen(
                    state = state,
                    onPreviousMonth = { viewModel.changeMonth(-1) },
                    onNextMonth = { viewModel.changeMonth(1) },
                    onRefresh = viewModel::refreshAll,
                )
                AppTab.TRANSACTIONS -> TransactionsScreen(
                    state = state,
                    onPreviousMonth = { viewModel.changeMonth(-1) },
                    onNextMonth = { viewModel.changeMonth(1) },
                    onRefresh = viewModel::refreshAll,
                    onDelete = viewModel::deleteTransaction,
                    onApplyRecurringOne = viewModel::applyRecurringOne,
                    onApplyRecurringAll = viewModel::applyRecurringAll,
                )
                AppTab.GOALS -> GoalsScreen(
                    state = state,
                    onPreviousMonth = { viewModel.changeMonth(-1) },
                    onNextMonth = { viewModel.changeMonth(1) },
                    onRefresh = viewModel::refreshAll,
                    onSaveDailyBudget = viewModel::saveDailyBudget,
                    onCreateGoal = viewModel::createGoal,
                    onContribute = viewModel::contributeGoal,
                )
                AppTab.CARDS -> CardsScreen(
                    state = state,
                    onPreviousMonth = { viewModel.changeMonth(-1) },
                    onNextMonth = { viewModel.changeMonth(1) },
                    onRefresh = viewModel::refreshAll,
                    onOpenInvoice = viewModel::openCardInvoice,
                    onCloseInvoice = viewModel::closeCardInvoice,
                )
                AppTab.PROFILE -> ProfileScreen(
                    state = state,
                    onToggleBiometric = viewModel::setBiometricLockEnabled,
                    onLogout = viewModel::logout,
                )
            }
        }
    }

    if (state.showQuickAdd) {
        QuickAddSheet(
            accounts = state.accounts,
            cards = state.cards,
            categories = state.categories,
            defaultAccountId = viewModel.lastAccountId,
            defaultCardId = viewModel.lastCardId,
            isSubmitting = state.isSubmittingQuickAdd,
            onDismiss = viewModel::closeQuickAdd,
            onSubmitAccount = viewModel::submitAccountTransaction,
            onSubmitCard = viewModel::submitCardPurchase,
        )
    }
}

@Composable
private fun BiometricLockScreen(onUnlock: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PcColors.Background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Default.Fingerprint,
            contentDescription = null,
            tint = PcColors.Primary,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "PersonalControl bloqueado",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PcColors.TextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Autentique-se para continuar",
            style = MaterialTheme.typography.bodyMedium,
            color = PcColors.TextSecondary,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onUnlock,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PcColors.Primary,
                contentColor = PcColors.OnPrimary,
            ),
        ) {
            Text("Desbloquear", fontWeight = FontWeight.SemiBold)
        }
    }
}
