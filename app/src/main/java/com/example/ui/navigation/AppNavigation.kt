package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.AuthManager
import com.example.data.MancherialRepository
import com.example.data.StorageRepository
import com.example.i18n.Strings
import com.example.model.AccountStatus
import com.example.model.PaidScope
import com.example.model.RoomApproval
import com.example.model.RoomListing
import com.example.model.UiState
import com.example.model.UserRole
import com.example.ui.components.AdminSecurityGateDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OwnerContactDialog
import com.example.ui.components.PaidAccessPaymentDialog
import com.example.ui.components.ReportListingDialog
import com.example.ui.screens.AddOrEditRoomScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminReportsScreen
import com.example.ui.screens.AdminRoomsScreen
import com.example.ui.screens.AdminSettingsScreen
import com.example.ui.screens.AdminUsersScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyEnquiriesScreen
import com.example.ui.screens.MyListingsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.OwnerEnquiriesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RegistrationOnboardingScreen
import com.example.ui.screens.RoomDetailsScreen
import com.example.ui.screens.SearchRoomsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.LavenderBackground
import com.example.ui.theme.VioletPrimary
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.WorkspaceMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    // User Bottom Tabs
    const val HOME = "user_home"
    const val SEARCH = "user_search"
    const val FAVOURITES = "user_favourites"
    const val MY_LISTINGS = "user_my_listings"
    const val PROFILE = "user_profile"

    // Owner Bottom Tabs
    const val OWNER_DASHBOARD = "owner_dashboard"
    const val OWNER_ADD_ROOM = "owner_add_room"
    const val OWNER_MY_ROOMS = "owner_my_rooms"
    const val OWNER_ENQUIRIES = "owner_enquiries"

    // Admin Bottom Tabs
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val ADMIN_ROOMS = "admin_rooms"
    const val ADMIN_USERS = "admin_users"
    const val ADMIN_REPORTS = "admin_reports"
    const val ADMIN_SETTINGS = "admin_settings"

    // Secondary / Detail Routes
    const val ROOM_DETAILS = "room_details/{roomId}"
    const val EDIT_ROOM = "edit_room/{roomId}"
    const val MY_ENQUIRIES = "my_enquiries"
    const val NOTIFICATIONS = "notifications"
    const val HELP_SUPPORT = "help_support"
    const val EDIT_PROFILE = "edit_profile"

    fun roomDetails(roomId: String) = "room_details/$roomId"
    fun editRoom(roomId: String) = "edit_room/$roomId"
}

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun MancherialAppRoot() {
    var splashCompleted by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (!splashCompleted) {
        SplashScreen(onFinished = { splashCompleted = true })
        return
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedShell(firebaseUser = user)
        }
    }
}

@Composable
private fun AuthenticatedShell(firebaseUser: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = MancherialRepository(db),
                    storageRepository = StorageRepository(app),
                    currentUserId = firebaseUser.uid
                )
            }
        }
    )

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val isAdminUser by viewModel.isAdminUser.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val workspaceMode by viewModel.workspaceMode.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val approvedRoomsState by viewModel.approvedRoomsState.collectAsStateWithLifecycle()
    val filteredRooms by viewModel.filteredRooms.collectAsStateWithLifecycle()
    val ownerRoomsState by viewModel.ownerRoomsState.collectAsStateWithLifecycle()
    val favouriteRoomIds by viewModel.favouriteRoomIds.collectAsStateWithLifecycle()
    val userEnquiriesState by viewModel.userEnquiriesState.collectAsStateWithLifecycle()
    val ownerEnquiriesState by viewModel.ownerEnquiriesState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unreadNotifications by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val adminSecurityConfig by viewModel.adminSecurityConfig.collectAsStateWithLifecycle()
    val adminAllRoomsState by viewModel.adminAllRoomsState.collectAsStateWithLifecycle()
    val adminAllUsersState by viewModel.adminAllUsersState.collectAsStateWithLifecycle()
    val adminAllReportsState by viewModel.adminAllReportsState.collectAsStateWithLifecycle()
    val userPaymentsState by viewModel.userPaymentsState.collectAsStateWithLifecycle()
    val adminAllPaymentsState by viewModel.adminAllPaymentsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val previewSearchLimitAsFreeUser by viewModel.previewSearchLimitAsFreeUser.collectAsStateWithLifecycle()
    val previewPaidLocksAsUser by viewModel.previewPaidLocksAsUser.collectAsStateWithLifecycle()

    LaunchedEffect(isAdminUser) {
        AuthManager.markAdminAccountSession(context, isAdminUser)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    when (val pState = userProfileState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VioletPrimary)
            }
            return
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyStateView(
                    title = "Profile Load Error",
                    subtitle = pState.message,
                    actionLabel = "Logout",
                    onAction = { AuthManager.signOut(credentialManager, scope) }
                )
            }
            return
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                RegistrationOnboardingScreen(
                    defaultName = firebaseUser.displayName ?: "",
                    defaultEmail = firebaseUser.email ?: "",
                    defaultPhone = firebaseUser.phoneNumber ?: "",
                    isAdminAccount = viewModel.isBootstrappedAdmin,
                    isSubmitting = isSubmitting,
                    onSubmitProfile = { name, phone, role, lang ->
                        viewModel.saveUserProfile(name, phone, role, lang)
                    }
                )
                return
            }
            if (profile.statusEnum == AccountStatus.BLOCKED && !isAdminUser) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        title = "Account Blocked",
                        subtitle = "Your account has been suspended by an administrator. Contact support: ${appSettings.supportPhone}",
                        actionLabel = "Logout",
                        onAction = { AuthManager.signOut(credentialManager, scope) }
                    )
                }
                return
            }

            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route

            var contactRoom by remember { mutableStateOf<RoomListing?>(null) }
            var reportRoom by remember { mutableStateOf<RoomListing?>(null) }
            var showPaymentDialog by remember { mutableStateOf(false) }
            var paymentPurposeOverride by remember { mutableStateOf<PaidScope?>(null) }
            var adminSessionUnlocked by remember { mutableStateOf(false) }
            var showAdminSecurityGate by remember { mutableStateOf(false) }

            val isAdminLockRequired = (adminSecurityConfig.pinEnabled && adminSecurityConfig.pinHash.isNotBlank()) ||
                adminSecurityConfig.requireGoogleReauthOnAdmin

            val requestWorkspaceSwitch: (WorkspaceMode) -> Unit = { target ->
                when {
                    target == WorkspaceMode.ADMIN && isAdminUser && isAdminLockRequired && !adminSessionUnlocked -> {
                        showAdminSecurityGate = true
                    }
                    target != WorkspaceMode.ADMIN -> {
                        if (workspaceMode == WorkspaceMode.ADMIN && adminSecurityConfig.autoLockOnExit) {
                            adminSessionUnlocked = false
                        }
                        viewModel.setWorkspaceMode(target)
                    }
                    else -> viewModel.setWorkspaceMode(target)
                }
            }

            val adminBypassOwnerUser = isAdminUser && !previewPaidLocksAsUser
            val hasOwnerPostPass = adminBypassOwnerUser || profile.hasPassFor(PaidScope.OWNER_LISTING)
            val hasUserContactPass = adminBypassOwnerUser || profile.hasPassFor(PaidScope.USER_ACCESS)
            val hasSearchRoomsPass = (isAdminUser && !previewSearchLimitAsFreeUser) || profile.hasPassFor(PaidScope.SEARCH_ROOMS)

            val requiresPaidPostPass = appSettings.isOwnerPaidRequired && !hasOwnerPostPass
            val requiresPaidContactPass = appSettings.isUserPaidRequired && !hasUserContactPass
            val userPaymentsList = (userPaymentsState as? UiState.Success)?.data ?: emptyList()

            if (showAdminSecurityGate && isAdminUser) {
                AdminSecurityGateDialog(
                    adminEmail = firebaseUser.email ?: profile.email,
                    securityConfig = adminSecurityConfig,
                    onVerified = {
                        adminSessionUnlocked = true
                        showAdminSecurityGate = false
                        viewModel.setWorkspaceMode(WorkspaceMode.ADMIN)
                    },
                    onCancel = {
                        showAdminSecurityGate = false
                        if (workspaceMode == WorkspaceMode.ADMIN) {
                            viewModel.setWorkspaceMode(WorkspaceMode.USER)
                        }
                    }
                )
            }

            if (showPaymentDialog) {
                PaidAccessPaymentDialog(
                    settings = appSettings,
                    userProfile = profile,
                    userPayments = userPaymentsList,
                    isSubmitting = isSubmitting,
                    purposeOverride = paymentPurposeOverride,
                    onSubmitPayment = { upiRef, note ->
                        viewModel.submitPaymentRequest(
                            userProfile = profile,
                            upiReference = upiRef,
                            note = note,
                            purposeOverride = paymentPurposeOverride
                        ) {
                            showPaymentDialog = false
                            paymentPurposeOverride = null
                        }
                    },
                    onDismiss = {
                        showPaymentDialog = false
                        paymentPurposeOverride = null
                    }
                )
            }

            if (contactRoom != null) {
                OwnerContactDialog(
                    room = contactRoom!!,
                    userProfile = profile,
                    language = language,
                    isSubmitting = isSubmitting,
                    onSendEnquiry = { name, phone, msg ->
                        viewModel.sendEnquiry(contactRoom!!, name, phone, msg) {
                            contactRoom = null
                        }
                    },
                    onDismiss = { contactRoom = null }
                )
            }

            if (reportRoom != null) {
                ReportListingDialog(
                    room = reportRoom!!,
                    isSubmitting = isSubmitting,
                    onSubmitReport = { reason, details ->
                        viewModel.submitReport(reportRoom!!, profile.name, reason, details) {
                            reportRoom = null
                        }
                    },
                    onDismiss = { reportRoom = null }
                )
            }

            // Switch root route cleanly when workspace changes (guarded by Admin Lock)
            LaunchedEffect(workspaceMode, isAdminUser, isAdminLockRequired, adminSessionUnlocked) {
                if (workspaceMode == WorkspaceMode.ADMIN && isAdminUser && isAdminLockRequired && !adminSessionUnlocked) {
                    showAdminSecurityGate = true
                    return@LaunchedEffect
                }
                val target = when (workspaceMode) {
                    WorkspaceMode.USER -> Routes.HOME
                    WorkspaceMode.OWNER -> Routes.OWNER_DASHBOARD
                    WorkspaceMode.ADMIN -> if (isAdminUser) Routes.ADMIN_DASHBOARD else Routes.HOME
                }
                navController.navigate(target) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }

            val tabs = when (workspaceMode) {
                WorkspaceMode.USER -> listOf(
                    NavTab(Routes.HOME, Strings.navHome.en, Icons.Default.Home),
                    NavTab(Routes.SEARCH, Strings.navSearch.en, Icons.Default.Search),
                    NavTab(Routes.FAVOURITES, Strings.navFavourites.en, Icons.Default.Favorite),
                    NavTab(Routes.MY_LISTINGS, Strings.navMyListings.en, Icons.Default.Apartment),
                    NavTab(Routes.PROFILE, Strings.navProfile.en, Icons.Default.Person)
                )
                WorkspaceMode.OWNER -> listOf(
                    NavTab(Routes.OWNER_DASHBOARD, Strings.navDashboard.en, Icons.Default.Dashboard),
                    NavTab(Routes.OWNER_ADD_ROOM, Strings.navAddRoom.en, Icons.Default.AddCircle),
                    NavTab(Routes.OWNER_MY_ROOMS, Strings.navMyListings.en, Icons.Default.Apartment),
                    NavTab(Routes.OWNER_ENQUIRIES, Strings.navEnquiries.en, Icons.Default.QuestionAnswer),
                    NavTab(Routes.PROFILE, Strings.navProfile.en, Icons.Default.Person)
                )
                WorkspaceMode.ADMIN -> listOf(
                    NavTab(Routes.ADMIN_DASHBOARD, Strings.navDashboard.en, Icons.Default.AdminPanelSettings),
                    NavTab(Routes.ADMIN_ROOMS, Strings.navAdminRooms.en, Icons.Default.Apartment),
                    NavTab(Routes.ADMIN_USERS, Strings.navAdminUsers.en, Icons.Default.People),
                    NavTab(Routes.ADMIN_REPORTS, Strings.navAdminReports.en, Icons.Default.ReportProblem),
                    NavTab(Routes.ADMIN_SETTINGS, Strings.navAdminSettings.en, Icons.Default.Settings)
                )
            }

            val showBottomBar = tabs.any { it.route == currentRoute }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = LavenderBackground,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showBottomBar && !useRail) {
                            NavigationBar {
                                tabs.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentRoute == tab.route,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(tabs.first().route) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        if (showBottomBar && useRail) {
                            NavigationRail {
                                tabs.forEach { tab ->
                                    NavigationRailItem(
                                        selected = currentRoute == tab.route,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(tabs.first().route) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                modifier = Modifier.fillMaxSize().widthIn(max = 920.dp)
                            ) {
                                // --- USER TABS ---
                                composable(Routes.HOME) {
                                    HomeScreen(
                                        roomsUiState = approvedRoomsState,
                                        filteredRooms = filteredRooms,
                                        favouriteRoomIds = favouriteRoomIds,
                                        filter = filterState,
                                        settings = appSettings,
                                        language = language,
                                        unreadNotifications = unreadNotifications,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onNotificationsClick = { navController.navigate(Routes.NOTIFICATIONS) },
                                        onUpdateFilter = viewModel::updateFilter,
                                        onResetFilters = viewModel::resetFilters,
                                        onRoomClick = { room -> navController.navigate(Routes.roomDetails(room.roomId)) },
                                        onToggleFavourite = viewModel::toggleFavourite,
                                        onReportRoom = { room -> reportRoom = room },
                                        onPostRoomClick = { navController.navigate(Routes.OWNER_ADD_ROOM) },
                                        hasActivePaidPass = hasSearchRoomsPass,
                                        isAdminUser = isAdminUser,
                                        adminPreviewLimit = previewSearchLimitAsFreeUser,
                                        onToggleAdminPreviewLimit = viewModel::setPreviewSearchLimitAsFreeUser,
                                        requiresPaidContactPass = requiresPaidContactPass,
                                        onRequirePaidPass = {
                                            paymentPurposeOverride = PaidScope.USER_ACCESS
                                            showPaymentDialog = true
                                        },
                                        onRequireMoreRoomsPass = {
                                            paymentPurposeOverride = PaidScope.SEARCH_ROOMS
                                            showPaymentDialog = true
                                        },
                                        onQuickEnableSearchLimit = {
                                            viewModel.adminSaveSettings(
                                                appSettings.copy(
                                                    searchLimitEnabled = true,
                                                    freeSearchRoomLimit = appSettings.freeSearchRoomLimit.coerceIn(1L, 500L)
                                                )
                                            )
                                            viewModel.setPreviewSearchLimitAsFreeUser(true)
                                        },
                                        onOpenSearchClick = {
                                            navController.navigate(Routes.SEARCH) {
                                                popUpTo(tabs.first().route) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        onOpenFavouritesClick = {
                                            navController.navigate(Routes.FAVOURITES) {
                                                popUpTo(tabs.first().route) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        onOpenProfileClick = {
                                            navController.navigate(Routes.PROFILE) {
                                                popUpTo(tabs.first().route) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    )
                                }

                                composable(Routes.SEARCH) {
                                    SearchRoomsScreen(
                                        roomsUiState = approvedRoomsState,
                                        filteredRooms = filteredRooms,
                                        favouriteRoomIds = favouriteRoomIds,
                                        filter = filterState,
                                        settings = appSettings,
                                        language = language,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onUpdateFilter = viewModel::updateFilter,
                                        onResetFilters = viewModel::resetFilters,
                                        onRoomClick = { room -> navController.navigate(Routes.roomDetails(room.roomId)) },
                                        onToggleFavourite = viewModel::toggleFavourite,
                                        onReportRoom = { room -> reportRoom = room },
                                        hasActivePaidPass = hasSearchRoomsPass,
                                        isAdminUser = isAdminUser,
                                        adminPreviewLimit = previewSearchLimitAsFreeUser,
                                        onToggleAdminPreviewLimit = viewModel::setPreviewSearchLimitAsFreeUser,
                                        requiresPaidContactPass = requiresPaidContactPass,
                                        onRequirePaidPass = {
                                            paymentPurposeOverride = PaidScope.USER_ACCESS
                                            showPaymentDialog = true
                                        },
                                        onRequireMoreRoomsPass = {
                                            paymentPurposeOverride = PaidScope.SEARCH_ROOMS
                                            showPaymentDialog = true
                                        },
                                        onQuickEnableSearchLimit = {
                                            viewModel.adminSaveSettings(
                                                appSettings.copy(
                                                    searchLimitEnabled = true,
                                                    freeSearchRoomLimit = appSettings.freeSearchRoomLimit.coerceIn(1L, 500L)
                                                )
                                            )
                                            viewModel.setPreviewSearchLimitAsFreeUser(true)
                                        }
                                    )
                                }

                                composable(Routes.FAVOURITES) {
                                    FavouritesScreen(
                                        allRoomsUi = approvedRoomsState,
                                        favouriteIds = favouriteRoomIds,
                                        language = language,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onRoomClick = { room -> navController.navigate(Routes.roomDetails(room.roomId)) },
                                        onToggleFavourite = viewModel::toggleFavourite,
                                        onReportRoom = { room -> reportRoom = room },
                                        onExploreClick = { navController.navigate(Routes.HOME) },
                                        requiresPaidContactPass = requiresPaidContactPass,
                                        onRequirePaidPass = {
                                            paymentPurposeOverride = PaidScope.USER_ACCESS
                                            showPaymentDialog = true
                                        }
                                    )
                                }

                                composable(Routes.MY_LISTINGS) {
                                    MyListingsScreen(
                                        ownerRoomsUi = ownerRoomsState,
                                        language = language,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onAddRoomClick = { navController.navigate(Routes.OWNER_ADD_ROOM) },
                                        onEditRoom = { room -> navController.navigate(Routes.editRoom(room.roomId)) },
                                        onViewRoom = { room -> navController.navigate(Routes.roomDetails(room.roomId)) },
                                        onToggleAvailability = viewModel::toggleRoomAvailability,
                                        onDeleteRoom = { id -> viewModel.deleteRoom(id) }
                                    )
                                }

                                composable(Routes.PROFILE) {
                                    ProfileScreen(
                                        userProfile = profile,
                                        settings = appSettings,
                                        isAdminUser = isAdminUser,
                                        previewPaidLocks = previewPaidLocksAsUser,
                                        onTogglePreviewPaidLocks = viewModel::setPreviewPaidLocksAsUser,
                                        language = language,
                                        unreadNotifications = unreadNotifications,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                                        onOpenMyEnquiries = { navController.navigate(Routes.MY_ENQUIRIES) },
                                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                        onOpenHelpSupport = { navController.navigate(Routes.HELP_SUPPORT) },
                                        onOpenPaidPass = { chosenScope ->
                                            paymentPurposeOverride = chosenScope
                                            showPaymentDialog = true
                                        },
                                        onSwitchWorkspace = requestWorkspaceSwitch,
                                        onBecomeOwnerClick = {
                                            viewModel.saveUserProfile(
                                                name = profile.name,
                                                phone = profile.phone,
                                                role = UserRole.OWNER,
                                                preferredLanguage = language
                                            ) {
                                                viewModel.setWorkspaceMode(WorkspaceMode.OWNER)
                                            }
                                        },
                                        onLogout = { AuthManager.signOut(credentialManager, scope) }
                                    )
                                }

                                // --- OWNER PANEL ---
                                composable(Routes.OWNER_DASHBOARD) {
                                    BackHandler { viewModel.setWorkspaceMode(WorkspaceMode.USER) }
                                    OwnerDashboardScreen(
                                        userProfile = profile,
                                        ownerRoomsUi = ownerRoomsState,
                                        ownerEnquiriesUi = ownerEnquiriesState,
                                        language = language,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onAddRoomClick = { navController.navigate(Routes.OWNER_ADD_ROOM) },
                                        onViewMyRooms = { navController.navigate(Routes.OWNER_MY_ROOMS) },
                                        onViewEnquiries = { navController.navigate(Routes.OWNER_ENQUIRIES) },
                                        onSwitchToUserMode = { viewModel.setWorkspaceMode(WorkspaceMode.USER) }
                                    )
                                }

                                composable(Routes.OWNER_ADD_ROOM) {
                                    AddOrEditRoomScreen(
                                        editingRoom = null,
                                        userProfile = profile,
                                        settings = appSettings,
                                        language = language,
                                        isSubmitting = isSubmitting,
                                        uploadProgress = uploadProgress,
                                        isAdminEditor = isAdminUser && workspaceMode == WorkspaceMode.ADMIN,
                                        requiresPaidPostPass = requiresPaidPostPass,
                                        onRequirePaidPass = {
                                            paymentPurposeOverride = PaidScope.OWNER_LISTING
                                            showPaymentDialog = true
                                        },
                                        onLanguageSelected = viewModel::setLanguage,
                                        onBack = { navController.popBackStack() },
                                        onStatusMessage = viewModel::showMessage,
                                        onSubmit = { existingId, existingImgs, newUris, oName, oPhone, title, rType, loc, addr, tPref, rent, adv, refund, maint, elec, water, size, beds, baths, furn, park, facs, desc, lat, lng, availFrom, availStatus ->
                                            if (requiresPaidPostPass && existingId == null) {
                                                paymentPurposeOverride = PaidScope.OWNER_LISTING
                                                showPaymentDialog = true
                                            } else {
                                                viewModel.submitRoomWithPhotos(
                                                    existingId, existingImgs, newUris, oName, oPhone, title, rType, loc, addr, tPref,
                                                    rent, adv, refund, maint, elec, water, size, beds, baths, furn, park, facs, desc,
                                                    lat, lng, availFrom, availStatus,
                                                    isAdminEditor = isAdminUser && workspaceMode == WorkspaceMode.ADMIN
                                                ) {
                                                    navController.popBackStack()
                                                }
                                            }
                                        }
                                    )
                                }

                                composable(Routes.OWNER_MY_ROOMS) {
                                    MyListingsScreen(
                                        ownerRoomsUi = ownerRoomsState,
                                        language = language,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onAddRoomClick = { navController.navigate(Routes.OWNER_ADD_ROOM) },
                                        onEditRoom = { room -> navController.navigate(Routes.editRoom(room.roomId)) },
                                        onViewRoom = { room -> navController.navigate(Routes.roomDetails(room.roomId)) },
                                        onToggleAvailability = viewModel::toggleRoomAvailability,
                                        onDeleteRoom = { id -> viewModel.deleteRoom(id) }
                                    )
                                }

                                composable(Routes.OWNER_ENQUIRIES) {
                                    OwnerEnquiriesScreen(
                                        enquiriesUi = ownerEnquiriesState,
                                        language = language,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onUpdateStatus = viewModel::updateEnquiryStatus
                                    )
                                }

                                // --- ADMIN PANEL (PROTECTED) ---
                                composable(Routes.ADMIN_DASHBOARD) {
                                    BackHandler { requestWorkspaceSwitch(WorkspaceMode.USER) }
                                    if (!isAdminUser) {
                                        EmptyStateView(
                                            title = "Access Denied",
                                            subtitle = "Only authorized administrators can access this console.",
                                            actionLabel = "Go Home",
                                            onAction = { viewModel.setWorkspaceMode(WorkspaceMode.USER) }
                                        )
                                    } else if (isAdminLockRequired && !adminSessionUnlocked) {
                                        EmptyStateView(
                                            title = "Admin Console Locked",
                                            subtitle = "Verify your Admin PIN or Google Sign-In to unlock controls.",
                                            actionLabel = "Unlock Admin",
                                            onAction = { showAdminSecurityGate = true }
                                        )
                                    } else {
                                        AdminDashboardScreen(
                                            allRoomsUi = adminAllRoomsState,
                                            allUsersUi = adminAllUsersState,
                                            allReportsUi = adminAllReportsState,
                                            allPaymentsUi = adminAllPaymentsState,
                                            securityConfig = adminSecurityConfig,
                                            language = language,
                                            onLanguageSelected = viewModel::setLanguage,
                                            onApproveRoom = { room ->
                                                viewModel.adminUpdateRoom(room, approvalStatus = RoomApproval.APPROVED)
                                            },
                                            onRejectRoom = { room ->
                                                viewModel.adminUpdateRoom(room, approvalStatus = RoomApproval.REJECTED)
                                            },
                                            onHandlePayment = viewModel::adminHandlePayment,
                                            onViewRoom = { room -> navController.navigate(Routes.roomDetails(room.roomId)) },
                                            onOpenRoomsTab = { navController.navigate(Routes.ADMIN_ROOMS) },
                                            onOpenSettingsTab = { navController.navigate(Routes.ADMIN_SETTINGS) },
                                            onLockAdmin = {
                                                adminSessionUnlocked = false
                                                viewModel.setWorkspaceMode(WorkspaceMode.USER)
                                            },
                                            onExitAdmin = { requestWorkspaceSwitch(WorkspaceMode.USER) }
                                        )
                                    }
                                }

                                composable(Routes.ADMIN_ROOMS) {
                                    if (!isAdminUser) {
                                        EmptyStateView(
                                            title = "Access Denied",
                                            subtitle = "Only authorized administrators can manage rooms.",
                                            actionLabel = "Go Home",
                                            onAction = { viewModel.setWorkspaceMode(WorkspaceMode.USER) }
                                        )
                                    } else if (isAdminLockRequired && !adminSessionUnlocked) {
                                        EmptyStateView(
                                            title = "Admin Console Locked",
                                            subtitle = "Verify your Admin PIN or Google Sign-In to continue.",
                                            actionLabel = "Unlock Admin",
                                            onAction = { showAdminSecurityGate = true }
                                        )
                                    } else {
                                        AdminRoomsScreen(
                                            allRoomsUi = adminAllRoomsState,
                                            language = language,
                                            onLanguageSelected = viewModel::setLanguage,
                                            onViewRoom = { room -> navController.navigate(Routes.roomDetails(room.roomId)) },
                                            onEditRoom = { room -> navController.navigate(Routes.editRoom(room.roomId)) },
                                            onDeleteRoom = { id -> viewModel.deleteRoom(id) },
                                            onAdminUpdateRoom = viewModel::adminUpdateRoom
                                        )
                                    }
                                }

                                composable(Routes.ADMIN_USERS) {
                                    if (!isAdminUser) {
                                        EmptyStateView(
                                            title = "Access Denied",
                                            subtitle = "Only authorized administrators can manage users.",
                                            actionLabel = "Go Home",
                                            onAction = { viewModel.setWorkspaceMode(WorkspaceMode.USER) }
                                        )
                                    } else if (isAdminLockRequired && !adminSessionUnlocked) {
                                        EmptyStateView(
                                            title = "Admin Console Locked",
                                            subtitle = "Verify your Admin PIN or Google Sign-In to continue.",
                                            actionLabel = "Unlock Admin",
                                            onAction = { showAdminSecurityGate = true }
                                        )
                                    } else {
                                        AdminUsersScreen(
                                            allUsersUi = adminAllUsersState,
                                            currentAdminUid = firebaseUser.uid,
                                            language = language,
                                            onLanguageSelected = viewModel::setLanguage,
                                            onToggleBlockUser = viewModel::adminToggleUserBlock,
                                            onTogglePaidAccess = viewModel::adminToggleUserPaidAccess,
                                            onDeleteUser = viewModel::adminDeleteUser
                                        )
                                    }
                                }

                                composable(Routes.ADMIN_REPORTS) {
                                    if (!isAdminUser) {
                                        EmptyStateView(
                                            title = "Access Denied",
                                            subtitle = "Only authorized administrators can review reports.",
                                            actionLabel = "Go Home",
                                            onAction = { viewModel.setWorkspaceMode(WorkspaceMode.USER) }
                                        )
                                    } else if (isAdminLockRequired && !adminSessionUnlocked) {
                                        EmptyStateView(
                                            title = "Admin Console Locked",
                                            subtitle = "Verify your Admin PIN or Google Sign-In to continue.",
                                            actionLabel = "Unlock Admin",
                                            onAction = { showAdminSecurityGate = true }
                                        )
                                    } else {
                                        AdminReportsScreen(
                                            allReportsUi = adminAllReportsState,
                                            language = language,
                                            onLanguageSelected = viewModel::setLanguage,
                                            onViewRoom = { rId -> navController.navigate(Routes.roomDetails(rId)) },
                                            onHandleReport = viewModel::adminHandleReport
                                        )
                                    }
                                }

                                composable(Routes.ADMIN_SETTINGS) {
                                    if (!isAdminUser) {
                                        EmptyStateView(
                                            title = "Access Denied",
                                            subtitle = "Only authorized administrators can update settings.",
                                            actionLabel = "Go Home",
                                            onAction = { viewModel.setWorkspaceMode(WorkspaceMode.USER) }
                                        )
                                    } else if (isAdminLockRequired && !adminSessionUnlocked) {
                                        EmptyStateView(
                                            title = "Admin Console Locked",
                                            subtitle = "Verify your Admin PIN or Google Sign-In to continue.",
                                            actionLabel = "Unlock Admin",
                                            onAction = { showAdminSecurityGate = true }
                                        )
                                    } else {
                                        AdminSettingsScreen(
                                            settings = appSettings,
                                            securityConfig = adminSecurityConfig,
                                            language = language,
                                            isSubmitting = isSubmitting,
                                            onLanguageSelected = viewModel::setLanguage,
                                            onSaveSettings = viewModel::adminSaveSettings,
                                            onSaveSecurityConfig = viewModel::adminSaveSecurityConfig,
                                            onUpdateHeroBanner = viewModel::adminUpdateHeroBanner,
                                            onSendAnnouncement = viewModel::adminSendAnnouncement
                                        )
                                    }
                                }

                                // --- DETAILS & SECONDARY SCREENS ---
                                composable(
                                    route = Routes.ROOM_DETAILS,
                                    arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                                ) { entry ->
                                    val roomId = entry.arguments?.getString("roomId") ?: ""
                                    val room = findRoomById(
                                        roomId = roomId,
                                        approvedUi = approvedRoomsState,
                                        ownerUi = ownerRoomsState,
                                        adminUi = adminAllRoomsState
                                    )
                                    if (room == null) {
                                        EmptyStateView(
                                            title = "Room Not Found",
                                            subtitle = "This room listing may have been removed.",
                                            actionLabel = "Go Back",
                                            onAction = { navController.popBackStack() }
                                        )
                                    } else {
                                        RoomDetailsScreen(
                                            room = room,
                                            isFavourite = favouriteRoomIds.contains(room.roomId),
                                            language = language,
                                            onLanguageSelected = viewModel::setLanguage,
                                            onBack = { navController.popBackStack() },
                                            onRecordView = { viewModel.recordRoomView(room.roomId) },
                                            onToggleFavourite = { viewModel.toggleFavourite(room.roomId) },
                                            onOpenContactDialog = { contactRoom = room },
                                            onOpenReportDialog = { reportRoom = room },
                                            requiresPaidContactPass = requiresPaidContactPass,
                                            onRequirePaidPass = {
                                                paymentPurposeOverride = PaidScope.USER_ACCESS
                                                showPaymentDialog = true
                                            }
                                        )
                                    }
                                }

                                composable(
                                    route = Routes.EDIT_ROOM,
                                    arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                                ) { entry ->
                                    val roomId = entry.arguments?.getString("roomId") ?: ""
                                    val room = findRoomById(
                                        roomId = roomId,
                                        approvedUi = approvedRoomsState,
                                        ownerUi = ownerRoomsState,
                                        adminUi = adminAllRoomsState
                                    )
                                    if (room == null) {
                                        EmptyStateView(
                                            title = "Room Not Found",
                                            subtitle = "This room listing may have been removed.",
                                            actionLabel = "Go Back",
                                            onAction = { navController.popBackStack() }
                                        )
                                    } else if (room.ownerId != firebaseUser.uid && !isAdminUser) {
                                        EmptyStateView(
                                            title = "Access Denied",
                                            subtitle = "Owners can only edit their own room listings.",
                                            actionLabel = "Go Back",
                                            onAction = { navController.popBackStack() }
                                        )
                                    } else {
                                        AddOrEditRoomScreen(
                                            editingRoom = room,
                                            userProfile = profile,
                                            settings = appSettings,
                                            language = language,
                                            isSubmitting = isSubmitting,
                                            uploadProgress = uploadProgress,
                                            isAdminEditor = isAdminUser && workspaceMode == WorkspaceMode.ADMIN,
                                            onLanguageSelected = viewModel::setLanguage,
                                            onBack = { navController.popBackStack() },
                                            onStatusMessage = viewModel::showMessage,
                                            onDeleteRoom = {
                                                viewModel.deleteRoom(room.roomId) {
                                                    navController.popBackStack()
                                                }
                                            },
                                            onSubmit = { existingId, existingImgs, newUris, oName, oPhone, title, rType, loc, addr, tPref, rent, adv, refund, maint, elec, water, size, beds, baths, furn, park, facs, desc, lat, lng, availFrom, availStatus ->
                                                viewModel.submitRoomWithPhotos(
                                                    existingId, existingImgs, newUris, oName, oPhone, title, rType, loc, addr, tPref,
                                                    rent, adv, refund, maint, elec, water, size, beds, baths, furn, park, facs, desc,
                                                    lat, lng, availFrom, availStatus,
                                                    isAdminEditor = isAdminUser && workspaceMode == WorkspaceMode.ADMIN
                                                ) {
                                                    navController.popBackStack()
                                                }
                                            }
                                        )
                                    }
                                }

                                composable(Routes.MY_ENQUIRIES) {
                                    MyEnquiriesScreen(
                                        enquiriesState = userEnquiriesState,
                                        language = language,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.NOTIFICATIONS) {
                                    NotificationsScreen(
                                        notificationsState = notificationsState,
                                        language = language,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onMarkRead = viewModel::markNotificationRead,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.HELP_SUPPORT) {
                                    HelpSupportScreen(
                                        settings = appSettings,
                                        language = language,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.EDIT_PROFILE) {
                                    RegistrationOnboardingScreen(
                                        defaultName = profile.name,
                                        defaultEmail = profile.email,
                                        defaultPhone = profile.phone,
                                        defaultRole = profile.roleEnum,
                                        defaultLanguage = profile.languageEnum,
                                        isEditMode = true,
                                        onBackClick = { navController.popBackStack() },
                                        isAdminAccount = isAdminUser,
                                        isSubmitting = isSubmitting,
                                        onSubmitProfile = { name, phone, role, lang ->
                                            viewModel.saveUserProfile(name, phone, role, lang) {
                                                navController.popBackStack()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun findRoomById(
    roomId: String,
    approvedUi: UiState<List<RoomListing>>,
    ownerUi: UiState<List<RoomListing>>,
    adminUi: UiState<List<RoomListing>>
): RoomListing? {
    val allLists = listOfNotNull(
        (approvedUi as? UiState.Success)?.data,
        (ownerUi as? UiState.Success)?.data,
        (adminUi as? UiState.Success)?.data
    )
    return allLists.flatten().firstOrNull { it.roomId == roomId }
}
