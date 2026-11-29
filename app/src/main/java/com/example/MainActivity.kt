package com.example

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.preferences.AppThemeMode
import com.example.model.TranslationHelper
import com.example.model.UserProfileDoc
import com.example.ui.components.AppBottomBar
import com.example.ui.components.AppTopBar
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DepositScreen
import com.example.ui.screens.DetailTransactionScreen
import com.example.ui.screens.ExpenseScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.PosterGeneratorScreen
import com.example.ui.screens.SalesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StallPriceScreen
import com.example.ui.screens.StallScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.theme.CatatJualanTheme
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenDestination

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val fixedConfig = Configuration(newBase.resources.configuration).apply {
            fontScale = 1.0f
        }
        super.attachBaseContext(newBase.createConfigurationContext(fixedConfig))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            val activity = this
            val appContext = applicationContext
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.provideFactory(appContext)
            )
            val themeMode by authViewModel.themeMode.collectAsStateWithLifecycle()
            val language by authViewModel.language.collectAsStateWithLifecycle()
            val authState by authViewModel.authState.collectAsStateWithLifecycle()
            val isDarkTheme = themeMode == AppThemeMode.DARK
            val strings = TranslationHelper.get(language)

            // Sync system bars live whenever Light / Dark mode toggles
            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            var showSplash by rememberSaveable { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                authViewModel.initializeSession(activity)
            }

            CatatJualanTheme(darkTheme = isDarkTheme) {
                if (showSplash) {
                    SplashScreen(
                        strings = strings,
                        onTimeout = { showSplash = false }
                    )
                } else {
                    when (val state = authState) {
                        is AuthUiState.Authenticated -> {
                            val uid = state.profile.userId.ifBlank { state.profile.id }
                            key(uid) {
                                val context = LocalContext.current
                                val mainViewModel: MainViewModel = viewModel(
                                    key = uid,
                                    factory = MainViewModel.provideFactory(context, uid)
                                )
                                CatatJualanApp(
                                    viewModel = mainViewModel,
                                    authProfile = state.profile,
                                    onSignOut = { authViewModel.signOut() }
                                )
                            }
                        }

                        else -> {
                            AuthScreen(authViewModel = authViewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CatatJualanApp(
    viewModel: MainViewModel,
    authProfile: UserProfileDoc,
    onSignOut: () -> Unit
) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val currentLanguage by viewModel.language.collectAsStateWithLifecycle()
    val businessProfile by viewModel.businessProfile.collectAsStateWithLifecycle()
    val strings = TranslationHelper.get(currentLanguage)
    val snackbarHostState = remember { SnackbarHostState() }

    val isTrialExpired by viewModel.isTrialExpired.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            viewModel.checkTrialStatus()
            kotlinx.coroutines.delay(30000)
        }
    }

    if (viewModel.isTrial && isTrialExpired) {
        com.example.ui.components.TrialExpiredDialog(strings = strings)
    }

    // Handle Android system back button
    BackHandler(enabled = currentScreen != ScreenDestination.BERANDA) {
        when (currentScreen) {
            ScreenDestination.TENTANG -> viewModel.navigateTo(ScreenDestination.PENGATURAN)
            ScreenDestination.TUTORIAL -> viewModel.navigateTo(ScreenDestination.PENGATURAN)
            ScreenDestination.PENGELUARAN -> viewModel.navigateTo(ScreenDestination.PENGATURAN)
            ScreenDestination.PENGATURAN -> viewModel.navigateTo(ScreenDestination.BERANDA)
            ScreenDestination.DETAIL_TRANSAKSI -> viewModel.navigateTo(ScreenDestination.RIWAYAT)
            ScreenDestination.LAPAK -> viewModel.navigateTo(ScreenDestination.PENGATURAN)
            ScreenDestination.ATUR_HARGA -> viewModel.navigateTo(ScreenDestination.PENGATURAN)
            ScreenDestination.POSTER_PROMOSI -> viewModel.navigateTo(ScreenDestination.BERANDA)
            else -> viewModel.navigateTo(ScreenDestination.BERANDA)
        }
    }

    val isSubScreen = currentScreen in listOf(
        ScreenDestination.PENGATURAN,
        ScreenDestination.PENGELUARAN,
        ScreenDestination.TENTANG,
        ScreenDestination.TUTORIAL,
        ScreenDestination.DETAIL_TRANSAKSI,
        ScreenDestination.ATUR_HARGA,
        ScreenDestination.LAPAK,
        ScreenDestination.POSTER_PROMOSI
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            AppTopBar(
                currentScreen = currentScreen,
                businessProfile = businessProfile,
                strings = strings,
                onNavigateBack = {
                    when (currentScreen) {
                        ScreenDestination.TENTANG -> viewModel.navigateTo(ScreenDestination.PENGATURAN)
                        ScreenDestination.TUTORIAL -> viewModel.navigateTo(ScreenDestination.PENGATURAN)
                        ScreenDestination.PENGELUARAN -> viewModel.navigateTo(ScreenDestination.PENGATURAN)
                        ScreenDestination.PENGATURAN -> viewModel.navigateTo(ScreenDestination.BERANDA)
                        ScreenDestination.DETAIL_TRANSAKSI -> viewModel.navigateTo(ScreenDestination.RIWAYAT)
                        ScreenDestination.LAPAK -> viewModel.navigateTo(ScreenDestination.PENGATURAN)
                        ScreenDestination.ATUR_HARGA -> viewModel.navigateTo(ScreenDestination.PENGATURAN)
                        ScreenDestination.POSTER_PROMOSI -> viewModel.navigateTo(ScreenDestination.BERANDA)
                        else -> viewModel.navigateTo(ScreenDestination.BERANDA)
                    }
                },
                onOpenSettings = {
                    viewModel.navigateTo(ScreenDestination.PENGATURAN)
                },
                onToggleTheme = {
                    viewModel.toggleThemeMode()
                }
            )
        },
        bottomBar = {
            if (!isSubScreen) {
                AppBottomBar(
                    currentScreen = currentScreen,
                    strings = strings,
                    onNavigate = { dest -> viewModel.navigateTo(dest) }
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Crossfade(targetState = currentScreen, label = "ScreenTransition") { screen ->
                when (screen) {
                    ScreenDestination.SPLASH -> HomeScreen(viewModel = viewModel)
                    ScreenDestination.BERANDA -> HomeScreen(viewModel = viewModel)
                    ScreenDestination.SETORAN -> DepositScreen(viewModel = viewModel)
                    ScreenDestination.PENJUALAN -> SalesScreen(viewModel = viewModel)
                    ScreenDestination.RIWAYAT -> HistoryScreen(viewModel = viewModel)
                    ScreenDestination.MENU -> MenuScreen(viewModel = viewModel)
                    ScreenDestination.LAPAK -> StallScreen(viewModel = viewModel)
                    ScreenDestination.ATUR_HARGA -> StallPriceScreen(viewModel = viewModel)
                    ScreenDestination.PENGATURAN -> SettingsScreen(
                        viewModel = viewModel,
                        authProfile = authProfile,
                        onSignOut = onSignOut,
                        onOpenExpenses = { viewModel.navigateTo(ScreenDestination.PENGELUARAN) },
                        onOpenTutorial = { viewModel.navigateTo(ScreenDestination.TUTORIAL) },
                        onOpenAbout = { viewModel.navigateTo(ScreenDestination.TENTANG) }
                    )
                    ScreenDestination.PENGELUARAN -> ExpenseScreen(viewModel = viewModel)
                    ScreenDestination.TUTORIAL -> TutorialScreen(viewModel = viewModel)
                    ScreenDestination.TENTANG -> AboutScreen(viewModel = viewModel)
                    ScreenDestination.DETAIL_TRANSAKSI -> DetailTransactionScreen(
                        viewModel = viewModel,
                        onNavigateBack = { viewModel.navigateTo(ScreenDestination.RIWAYAT) }
                    )
                    ScreenDestination.POSTER_PROMOSI -> PosterGeneratorScreen(viewModel = viewModel)
                }
            }

            // Floating Top Snackbar right below Top App Bar — never obscures bottom '+' FAB or BottomBar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    actionColor = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
