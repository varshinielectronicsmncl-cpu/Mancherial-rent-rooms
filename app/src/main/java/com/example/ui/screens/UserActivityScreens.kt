package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.Strings
import com.example.model.AppLanguage
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.EnquiryItem
import com.example.model.PaidScope
import com.example.model.RoomListing
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MancherialGradientHeader
import com.example.ui.components.RoomListingCard
import com.example.ui.components.StatusChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldAvailable
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.LavenderBackground
import com.example.ui.theme.LavenderSurfaceVariant
import com.example.ui.theme.PinkDeep
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WhatsAppGreen
import com.example.util.dialPhone
import com.example.util.formatInr
import com.example.util.formatPostedDate
import com.example.util.openWhatsApp
import com.example.util.openWhatsAppDirect
import com.example.viewmodel.WorkspaceMode

@Composable
fun FavouritesScreen(
    allRoomsUi: UiState<List<RoomListing>>,
    favouriteIds: Set<String>,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onRoomClick: (RoomListing) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onReportRoom: (RoomListing) -> Unit,
    onExploreClick: () -> Unit,
    requiresPaidContactPass: Boolean = false,
    onRequirePaidPass: () -> Unit = {}
) {
    val context = LocalContext.current
    val favRooms = remember(allRoomsUi, favouriteIds) {
        ((allRoomsUi as? UiState.Success)?.data ?: emptyList())
            .filter { favouriteIds.contains(it.roomId) }
    }

    Column(modifier = Modifier.fillMaxSize().background(LavenderBackground)) {
        MancherialGradientHeader(
            title = Strings.navFavourites.get(language),
            subtitle = "${favRooms.size} saved rooms",
            language = language,
            onLanguageSelected = onLanguageSelected
        )

        if (favRooms.isEmpty()) {
            EmptyStateView(
                title = "No Favourite Rooms Yet",
                subtitle = "Tap the heart icon on any room listing to save it here for quick access.",
                actionLabel = "Browse Rooms",
                onAction = onExploreClick
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favRooms, key = { it.roomId }) { room ->
                    RoomListingCard(
                        room = room,
                        isFavourite = true,
                        language = language,
                        onViewDetails = { onRoomClick(room) },
                        onCallOwner = {
                            if (requiresPaidContactPass) onRequirePaidPass()
                            else dialPhone(context, room.ownerPhone)
                        },
                        onWhatsAppOwner = {
                            if (requiresPaidContactPass) onRequirePaidPass()
                            else openWhatsApp(context, room.ownerPhone, room.title)
                        },
                        onToggleFavourite = { onToggleFavourite(room.roomId) },
                        onReportListing = { onReportRoom(room) }
                    )
                }
            }
        }
    }
}

@Composable
fun MyEnquiriesScreen(
    enquiriesState: UiState<List<EnquiryItem>>,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(LavenderBackground)) {
        MancherialGradientHeader(
            title = Strings.myEnquiries.get(language),
            subtitle = "Track messages sent to room owners",
            language = language,
            onLanguageSelected = onLanguageSelected,
            onBackClick = onBack
        )

        when (enquiriesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VioletPrimary)
            }
            is UiState.Error -> EmptyStateView(title = "Error", subtitle = enquiriesState.message)
            is UiState.Success -> {
                if (enquiriesState.data.isEmpty()) {
                    EmptyStateView(
                        title = "No Enquiries Sent Yet",
                        subtitle = "Open any room and tap Contact / Enquire to message the owner directly."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(enquiriesState.data, key = { it.enquiryId }) { enq ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = enq.roomTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        val (bg, fg) = when (enq.status) {
                                            "CONTACTED" -> EmeraldContainer to EmeraldAvailable
                                            "CLOSED" -> LavenderSurfaceVariant to VioletPrimary
                                            else -> AmberContainer to AmberPending
                                        }
                                        StatusChip(text = enq.status, containerColor = bg, contentColor = fg)
                                    }
                                    Text(
                                        text = enq.message,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Sent: ${formatPostedDate(enq.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(LavenderBackground)) {
        MancherialGradientHeader(
            title = Strings.notifications.get(language),
            subtitle = "Approvals, enquiries, and Mancherial To-Let updates",
            language = language,
            onLanguageSelected = onLanguageSelected,
            onBackClick = onBack
        )

        when (notificationsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VioletPrimary)
            }
            is UiState.Error -> EmptyStateView(title = "Error", subtitle = notificationsState.message)
            is UiState.Success -> {
                if (notificationsState.data.isEmpty()) {
                    EmptyStateView(
                        title = "All Caught Up!",
                        subtitle = "You'll see room approvals, new enquiries, and admin announcements here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notificationsState.data, key = { it.notificationId }) { notif ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.readStatus) MaterialTheme.colorScheme.surface
                                    else LavenderSurfaceVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!notif.readStatus && notif.userId != "ALL") {
                                            onMarkRead(notif.notificationId)
                                        }
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = notif.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusChip(
                                            text = notif.type,
                                            containerColor = Color.White,
                                            contentColor = VioletPrimary
                                        )
                                    }
                                    Text(text = notif.message, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = formatPostedDate(notif.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
fun HelpSupportScreen(
    settings: AppSettings,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(LavenderBackground)) {
        MancherialGradientHeader(
            title = Strings.helpSupport.get(language),
            subtitle = "Safety guidelines & Mancherial To-Let support",
            language = language,
            onLanguageSelected = onLanguageSelected,
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, tint = VioletPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Customer Support • సహాయ కేంద్రం", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("Phone / WhatsApp: ${settings.supportPhone}", style = MaterialTheme.typography.bodyMedium)
                    Text("Email: ${settings.supportEmail}", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { dialPhone(context, settings.supportPhone) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("help_call_support_button")
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Call Support")
                        }
                        Button(
                            onClick = {
                                openWhatsAppDirect(
                                    context = context,
                                    phone = settings.supportPhone,
                                    customMessage = "Hello Mancherial To-Let Support, I need help."
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("help_whatsapp_support_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WhatsApp")
                        }
                    }
                }
            }

            com.example.ui.components.PhysicalInspectionDisclaimerCard(language = language)

            FaqCard(
                q = "1. Does Mancherial To-Let charge brokerage or online rent?",
                a = "No! This app connects tenants directly with property owners in Mancherial. Do not pay advance money online before inspecting the room in person."
            )
            FaqCard(
                q = "2. How do Owners post a room listing?",
                a = "Switch to Owner Panel from Profile (or register as a Room Owner), tap Add Room, upload up to 10 photos, pin the location, and submit. Admin approves valid listings before they go live."
            )
            FaqCard(
                q = "3. What if a listing is fake or already booked?",
                a = "Tap the Report button on any room card or room details page. Our Admin team reviews reports and blocks fraudulent listings."
            )
        }
    }
}

@Composable
private fun FaqCard(q: String, a: String) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(q, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(a, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    settings: AppSettings = AppSettings(),
    isAdminUser: Boolean,
    previewPaidLocks: Boolean = false,
    onTogglePreviewPaidLocks: (Boolean) -> Unit = {},
    language: AppLanguage,
    unreadNotifications: Int,
    onLanguageSelected: (AppLanguage) -> Unit,
    onEditProfile: () -> Unit,
    onOpenMyEnquiries: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenHelpSupport: () -> Unit,
    onOpenPaidPass: (PaidScope) -> Unit = {},
    onSwitchWorkspace: (WorkspaceMode) -> Unit,
    onBecomeOwnerClick: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LavenderBackground)
            .verticalScroll(rememberScrollState())
    ) {
        MancherialGradientHeader(
            title = Strings.navProfile.get(language),
            subtitle = userProfile?.email?.ifBlank { userProfile.phone } ?: "",
            language = language,
            onLanguageSelected = onLanguageSelected,
            unreadNotifications = unreadNotifications,
            onNotificationsClick = onOpenNotifications
        )

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile Card
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(shape = CircleShape, color = LavenderSurfaceVariant, modifier = Modifier.size(56.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = VioletPrimary, modifier = Modifier.size(30.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = userProfile?.name ?: "Guest User",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = userProfile?.phone?.ifBlank { "No phone added" } ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                StatusChip(
                                    text = "Role: ${userProfile?.role ?: "USER"}",
                                    containerColor = LavenderSurfaceVariant,
                                    contentColor = VioletPrimary,
                                    showVerifiedIcon = isAdminUser
                                )
                            }
                        }
                        OutlinedButton(onClick = onEditProfile) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Profile", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                    }

                    HorizontalDivider()
                    Text("App Language • భాష", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { onLanguageSelected(lang) },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                }
            }

            val anyPaidPlanVisible = settings.isOwnerPaidRequired ||
                settings.isUserPaidRequired ||
                (settings.searchLimitEnabled && settings.searchPaidUnlockEnabled) ||
                userProfile?.paidAccessActive == true ||
                userProfile?.ownerPassActive == true ||
                userProfile?.userPassActive == true ||
                userProfile?.searchRoomsPassActive == true

            if ((!isAdminUser || previewPaidLocks) && anyPaidPlanVisible) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (userProfile?.paidAccessActive == true) EmeraldContainer else Color.White
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (userProfile?.paidAccessActive == true) EmeraldAvailable else VioletPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (userProfile?.paidAccessActive == true) {
                                    "Full Paid Pass Active (${formatInr(userProfile.paidPlanAmountInr)})"
                                } else {
                                    "Paid Access Plans • చెల్లింపు పాస్‌లు"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (userProfile?.paidAccessActive == true) {
                            Text(
                                text = "Your account has full access to all Owner, User & Search features.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            if (settings.isOwnerPaidRequired) {
                                val ownerActive = userProfile?.hasPassFor(PaidScope.OWNER_LISTING) == true
                                if (ownerActive) {
                                    Text("✓ Owner Room Post Pass Active", style = MaterialTheme.typography.labelLarge, color = EmeraldAvailable, fontWeight = FontWeight.Bold)
                                } else {
                                    Button(
                                        onClick = { onOpenPaidPass(PaidScope.OWNER_LISTING) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("profile_pay_owner_pass_button")
                                    ) {
                                        Text("Owner Post Pass • ${formatInr(settings.effectiveOwnerPaidAmount)}")
                                    }
                                }
                            }
                            if (settings.isUserPaidRequired) {
                                val userActive = userProfile?.hasPassFor(PaidScope.USER_ACCESS) == true
                                if (userActive) {
                                    Text("✓ User Contact Pass Active", style = MaterialTheme.typography.labelLarge, color = EmeraldAvailable, fontWeight = FontWeight.Bold)
                                } else {
                                    Button(
                                        onClick = { onOpenPaidPass(PaidScope.USER_ACCESS) },
                                        colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("profile_pay_user_pass_button")
                                    ) {
                                        Text("User Contact Pass • ${formatInr(settings.effectiveUserPaidAmount)}")
                                    }
                                }
                            }
                            if (settings.searchLimitEnabled && settings.searchPaidUnlockEnabled) {
                                val searchActive = userProfile?.hasPassFor(PaidScope.SEARCH_ROOMS) == true
                                if (searchActive) {
                                    Text("✓ Unlimited Search Rooms Active", style = MaterialTheme.typography.labelLarge, color = EmeraldAvailable, fontWeight = FontWeight.Bold)
                                } else {
                                    OutlinedButton(
                                        onClick = { onOpenPaidPass(PaidScope.SEARCH_ROOMS) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("profile_pay_search_pass_button")
                                    ) {
                                        Text("Unlock More Rooms • ${formatInr(settings.effectiveSearchPaidAmount)}")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Workspaces Card
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Panels & Dashboards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (userProfile?.roleEnum == UserRole.OWNER || isAdminUser) {
                        Button(
                            onClick = { onSwitchWorkspace(WorkspaceMode.OWNER) },
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("open_owner_panel_button")
                        ) {
                            Icon(Icons.Default.Apartment, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(Strings.ownerPanel.get(language), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onBecomeOwnerClick,
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("register_as_owner_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Register as Room Owner • యజమానిగా నమోదు", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (isAdminUser) {
                        Button(
                            onClick = { onSwitchWorkspace(WorkspaceMode.ADMIN) },
                            colors = ButtonDefaults.buttonColors(containerColor = PinkDeep),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("open_admin_panel_button")
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(Strings.adminPanel.get(language), fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Test Paid Locks on This Phone", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Preview Owner & User payment gates as a non-paid user",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = previewPaidLocks,
                                onCheckedChange = onTogglePreviewPaidLocks,
                                modifier = Modifier.testTag("admin_preview_paid_locks_switch")
                            )
                        }
                    }
                }
            }

            // Quick Actions List
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column {
                    ProfileMenuRow(Icons.Default.QuestionAnswer, Strings.myEnquiries.get(language), onOpenMyEnquiries)
                    HorizontalDivider()
                    ProfileMenuRow(Icons.Default.Notifications, "${Strings.notifications.get(language)} ($unreadNotifications unread)", onOpenNotifications)
                    HorizontalDivider()
                    ProfileMenuRow(Icons.AutoMirrored.Filled.Help, Strings.helpSupport.get(language), onOpenHelpSupport)
                }
            }

            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(Strings.logout.get(language), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProfileMenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = VioletPrimary)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}
