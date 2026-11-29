package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.data.PosRepository
import com.example.data.UiState
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.PosViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MakeItEasyTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        // Unauthenticated: render Google Sign-In UI only; no Firestore ViewModels instantiated
        AuthScreen(onAuthSuccess = {})
    } else {
        // Authenticated: key composition and ViewModel by uid so sign-out / account switch cleanly resets listeners
        key(user.uid) {
            AuthenticatedMakeItEasyApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedMakeItEasyApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
) {
    val viewModel: PosViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PosViewModel(
                    repository = PosRepository(db),
                    currentUserId = currentUserId,
                    currentUserName = userDisplayName,
                    currentUserEmail = userEmail
                )
            }
        }
    )

    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    var forceOnboarding by remember { mutableStateOf(false) }

    when (val state = profileUi) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BackgroundCream),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    MakeItEasyWordmark(iconSize = 48.dp, fontSizeSp = 28)
                    CircularProgressIndicator(color = CoralPink)
                    Text("Loading your restaurant...", style = MaterialTheme.typography.bodyMedium, color = CharcoalMuted)
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BackgroundCream)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyPastelCard(
                    icon = Icons.Rounded.CloudOff,
                    title = "Could not load restaurant workspace",
                    subtitle = state.message,
                    containerColor = SoftDanger
                )
            }
        }

        is UiState.Success -> {
            val profile = state.data
            if (forceOnboarding || profile == null || !profile.onboardingCompleted) {
                OnboardingScreen(
                    viewModel = viewModel,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    existingProfile = profile,
                    onFinished = { forceOnboarding = false }
                )
            } else {
                MainPosShell(
                    viewModel = viewModel,
                    cartItemCount = cart.itemCount,
                    snackbarHostState = snackbarHostState,
                    onReopenOnboarding = { forceOnboarding = true }
                )
            }
        }
    }
}

@Composable
private fun MainPosShell(
    viewModel: PosViewModel,
    cartItemCount: Int,
    snackbarHostState: SnackbarHostState,
    onReopenOnboarding: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    fun navigateTo(route: String) {
        if (currentRoute == route) return
        val isTopLevel = route in listOf(Routes.HOME, Routes.ORDERS, Routes.POS, Routes.INSIGHTS, Routes.MORE)
        navController.navigate(route) {
            if (isTopLevel) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                restoreState = true
            }
            launchSingleTop = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
    ) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            containerColor = BackgroundCream,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (isWideScreen) 16.dp else 94.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(20.dp),
                        containerColor = DarkCharcoal,
                        contentColor = PureWhite
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen) {
                        AdaptiveSideNavRail(
                            currentRoute = currentRoute,
                            cartItemCount = cartItemCount,
                            onNavigate = ::navigateTo
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(Routes.HOME) {
                                HomeScreen(
                                    viewModel = viewModel,
                                    onNavigate = ::navigateTo
                                )
                            }
                            composable(Routes.POS) {
                                PosScreen(
                                    viewModel = viewModel,
                                    isWideScreen = isWideScreen,
                                    onNavigate = ::navigateTo
                                )
                            }
                            composable(Routes.ORDERS) {
                                OrdersScreen(
                                    viewModel = viewModel,
                                    onEditOrderInPos = { navigateTo(Routes.POS) }
                                )
                            }
                            composable(Routes.INSIGHTS) {
                                InsightsScreen(viewModel = viewModel)
                            }
                            composable(Routes.MORE) {
                                MoreHubScreen(
                                    viewModel = viewModel,
                                    onNavigate = ::navigateTo
                                )
                            }
                            composable(Routes.TABLES) {
                                TablesScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenPosForTable = { navigateTo(Routes.POS) },
                                    onOpenOrders = { navigateTo(Routes.ORDERS) }
                                )
                            }
                            composable(Routes.MENU) {
                                MenuScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.INVENTORY) {
                                InventoryScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.PAYMENTS) {
                                PaymentsScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.STAFF) {
                                StaffScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.SHIFTS) {
                                ShiftsScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onReopenOnboarding = onReopenOnboarding
                                )
                            }
                        }
                    }
                }

                // Floating Dark Rounded Bottom Navigation on Mobile
                if (!isWideScreen) {
                    FloatingBottomNavBar(
                        currentRoute = currentRoute,
                        cartItemCount = cartItemCount,
                        onNavigate = ::navigateTo,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}
