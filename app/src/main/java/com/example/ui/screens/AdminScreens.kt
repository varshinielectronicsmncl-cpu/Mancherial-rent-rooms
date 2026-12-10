package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.model.AccountStatus
import com.example.model.AdminSecurityConfig
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.PaidScope
import com.example.model.PaymentRequest
import com.example.model.PaymentStatus
import com.example.model.ReportItem
import com.example.model.ReportStatus
import com.example.model.RoomApproval
import com.example.model.RoomAvailability
import com.example.model.RoomListing
import com.example.model.SUGGESTED_LOCALITY_ADDITIONS
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.ApprovalBadge
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MancherialGradientHeader
import com.example.ui.components.StatusChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CoralBooked
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.EmeraldAvailable
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.LavenderBackground
import com.example.ui.theme.LavenderSurfaceVariant
import com.example.ui.theme.PinkDeep
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.WhatsAppGreen
import com.example.util.decodeRoomImageModel
import com.example.util.dialPhone
import com.example.util.formatInr
import com.example.util.formatPostedDate
import com.example.util.openWhatsAppDirect

@Composable
fun AdminDashboardScreen(
    allRoomsUi: UiState<List<RoomListing>>,
    allUsersUi: UiState<List<UserProfile>>,
    allReportsUi: UiState<List<ReportItem>>,
    allPaymentsUi: UiState<List<PaymentRequest>> = UiState.Success(emptyList()),
    securityConfig: AdminSecurityConfig = AdminSecurityConfig(),
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onApproveRoom: (RoomListing) -> Unit,
    onRejectRoom: (RoomListing) -> Unit,
    onHandlePayment: (PaymentRequest, PaymentStatus, String) -> Unit = { _, _, _ -> },
    onViewRoom: (RoomListing) -> Unit,
    onOpenRoomsTab: () -> Unit,
    onOpenSettingsTab: () -> Unit = {},
    onLockAdmin: () -> Unit = {},
    onExitAdmin: () -> Unit
) {
    val context = LocalContext.current
    val rooms = (allRoomsUi as? UiState.Success)?.data ?: emptyList()
    val users = (allUsersUi as? UiState.Success)?.data ?: emptyList()
    val reports = (allReportsUi as? UiState.Success)?.data ?: emptyList()
    val payments = (allPaymentsUi as? UiState.Success)?.data ?: emptyList()

    val totalUsers = users.size
    val totalOwners = users.count { it.roleEnum == UserRole.OWNER }
    val availableRooms = rooms.count { it.availabilityEnum == RoomAvailability.AVAILABLE && it.approvalEnum == RoomApproval.APPROVED }
    val bookedRooms = rooms.count { it.availabilityEnum == RoomAvailability.BOOKED }
    val pendingApprovals = rooms.filter { it.approvalEnum == RoomApproval.PENDING }
    val openReports = reports.count { it.statusEnum == ReportStatus.OPEN }
    val pendingPayments = payments.filter { it.statusEnum == PaymentStatus.PENDING }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LavenderBackground)
            .verticalScroll(rememberScrollState())
    ) {
        MancherialGradientHeader(
            title = "Admin Dashboard",
            subtitle = "Secure Management Console • Mancherial To-Let",
            language = language,
            onLanguageSelected = onLanguageSelected
        ) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExitAdmin,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("exit_admin_button")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Exit Admin Panel")
                }
                OutlinedButton(
                    onClick = onLockAdmin,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("lock_admin_button")
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lock")
                }
            }
        }

        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (securityConfig.pinEnabled || securityConfig.requireGoogleReauthOnAdmin) {
                        EmeraldContainer
                    } else Color.White
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = VioletPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("Admin Sign-In Security", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onOpenSettingsTab) {
                            Text("Configure")
                        }
                    }
                    Text(
                        text = buildString {
                            append("Verified Google Admin: Active")
                            append(" • PIN Lock: ")
                            append(if (securityConfig.pinEnabled && securityConfig.pinHash.isNotBlank()) "ON" else "OFF")
                            append(" • Google Re-Verify: ")
                            append(if (securityConfig.requireGoogleReauthOnAdmin) "ON" else "OFF")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard("Total Users", "$totalUsers", VioletPrimary, Modifier.weight(1f))
                AdminMetricCard("Total Owners", "$totalOwners", TealAccent, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard("Total Rooms", "${rooms.size}", VioletPrimary, Modifier.weight(1f))
                AdminMetricCard("Available Live", "$availableRooms", EmeraldAvailable, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard("Booked Rooms", "$bookedRooms", PinkDeep, Modifier.weight(1f))
                AdminMetricCard("Pending Approvals", "${pendingApprovals.size}", AmberPending, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard("Open Reports", "$openReports", CoralBooked, Modifier.weight(1f))
                AdminMetricCard("Pending Payments", "${pendingPayments.size}", TealAccent, Modifier.weight(1f))
            }

            if (pendingPayments.isNotEmpty()) {
                Text("Pending Paid Pass Approvals (${pendingPayments.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                pendingPayments.forEach { pay ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${pay.userName} • ${formatInr(pay.amountInr)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusChip(pay.purposeEnum.labelEn, LavenderSurfaceVariant, VioletPrimary)
                            }
                            Text("UTR / Ref: ${pay.upiReference}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = VioletPrimary)
                            Text("Phone: ${pay.userPhone.ifBlank { "N/A" }} • ${pay.note.ifBlank { "No note" }}", style = MaterialTheme.typography.labelSmall)
                            if (pay.userPhone.isNotBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { dialPhone(context, pay.userPhone) },
                                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Call User")
                                    }
                                    Button(
                                        onClick = {
                                            openWhatsAppDirect(
                                                context = context,
                                                phone = pay.userPhone,
                                                customMessage = "Hello ${pay.userName}, regarding your ₹${pay.amountInr} payment (UTR: ${pay.upiReference}) on Mancherial To-Let."
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("WhatsApp")
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onHandlePayment(pay, PaymentStatus.APPROVED, "Verified by Admin") },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAvailable),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("admin_approve_pay_${pay.paymentId}")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve & Activate")
                                }
                                OutlinedButton(
                                    onClick = { onHandlePayment(pay, PaymentStatus.REJECTED, "Invalid UTR / Not received") },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralBooked),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("admin_reject_pay_${pay.paymentId}")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pending Room Approvals (${pendingApprovals.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenRoomsTab) { Text("View All") }
            }

            if (pendingApprovals.isEmpty()) {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Text(
                        "No pending room approvals right now.",
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                pendingApprovals.take(5).forEach { room ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth().clickable { onViewRoom(room) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(room.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onViewRoom(room) }) {
                                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Inspect")
                                }
                            }
                            Text("${room.locality} • ${room.roomType} • ${formatInr(room.monthlyRent)}/mo (Adv ${formatInr(room.advanceAmount)})", style = MaterialTheme.typography.bodySmall)
                            Text("Owner: ${room.ownerName} (${room.ownerPhone})", style = MaterialTheme.typography.labelSmall)
                            if (room.ownerPhone.isNotBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { dialPhone(context, room.ownerPhone) },
                                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Call Owner")
                                    }
                                    Button(
                                        onClick = {
                                            openWhatsAppDirect(
                                                context = context,
                                                phone = room.ownerPhone,
                                                customMessage = "Hello ${room.ownerName}, this is Mancherial To-Let Admin regarding your room \"${room.title}\"."
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("WhatsApp")
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApproveRoom(room) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAvailable),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve")
                                }
                                OutlinedButton(
                                    onClick = { onRejectRoom(room) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralBooked),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reject")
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
private fun AdminMetricCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminRoomsScreen(
    allRoomsUi: UiState<List<RoomListing>>,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onViewRoom: (RoomListing) -> Unit,
    onEditRoom: (RoomListing) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onAdminUpdateRoom: (
        room: RoomListing,
        approval: RoomApproval?,
        availability: RoomAvailability?,
        featured: Boolean?,
        verified: Boolean?
    ) -> Unit
) {
    val context = LocalContext.current
    var filterTab by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    val tabs = listOf("ALL", "PENDING", "APPROVED", "REJECTED", "BLOCKED", "BOOKED")
    var roomToDelete by remember { mutableStateOf<RoomListing?>(null) }

    if (roomToDelete != null) {
        AlertDialog(
            onDismissRequest = { roomToDelete = null },
            title = { Text("Delete Room Permanently?") },
            text = { Text("Delete \"${roomToDelete!!.title}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRoom(roomToDelete!!.roomId)
                        roomToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralBooked)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { roomToDelete = null }) { Text("Cancel") } }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(LavenderBackground)) {
        MancherialGradientHeader(
            title = "Admin: Rooms",
            subtitle = "Approve, reject, edit, verify, promote or block listings",
            language = language,
            onLanguageSelected = onLanguageSelected
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search title, locality, owner name or phone...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("admin_rooms_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEach { t ->
                FilterChip(
                    selected = filterTab == t,
                    onClick = { filterTab = t },
                    label = { Text(t) }
                )
            }
        }

        when (allRoomsUi) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VioletPrimary)
            }
            is UiState.Error -> EmptyStateView(title = "Error", subtitle = allRoomsUi.message)
            is UiState.Success -> {
                val filtered = remember(allRoomsUi.data, filterTab, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    allRoomsUi.data.filter { room ->
                        val tabMatches = when (filterTab) {
                            "PENDING" -> room.approvalEnum == RoomApproval.PENDING
                            "APPROVED" -> room.approvalEnum == RoomApproval.APPROVED
                            "REJECTED" -> room.approvalEnum == RoomApproval.REJECTED
                            "BLOCKED" -> room.approvalEnum == RoomApproval.BLOCKED
                            "BOOKED" -> room.availabilityEnum == RoomAvailability.BOOKED
                            else -> true
                        }
                        val queryMatches = q.isEmpty() ||
                            "${room.title} ${room.locality} ${room.ownerName} ${room.ownerPhone} ${room.roomType}"
                                .lowercase()
                                .contains(q)
                        tabMatches && queryMatches
                    }
                }
                if (filtered.isEmpty()) {
                    EmptyStateView(title = "No Rooms in $filterTab", subtitle = "Try another filter category or search query.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.roomId }) { room ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                modifier = Modifier.fillMaxWidth().clickable { onViewRoom(room) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        ApprovalBadge(room.approvalStatus, language)
                                        AvailabilityBadge(room.availabilityEnum == RoomAvailability.AVAILABLE, language)
                                    }
                                    Text(room.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${room.locality} • ${room.roomType} • ${formatInr(room.monthlyRent)}/mo", style = MaterialTheme.typography.bodySmall)
                                    Text("Owner: ${room.ownerName} • ${room.ownerPhone}", style = MaterialTheme.typography.labelSmall)

                                    if (room.ownerPhone.isNotBlank()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { dialPhone(context, room.ownerPhone) },
                                                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("admin_room_call_${room.roomId}")
                                            ) {
                                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Call Owner")
                                            }
                                            Button(
                                                onClick = {
                                                    openWhatsAppDirect(
                                                        context = context,
                                                        phone = room.ownerPhone,
                                                        customMessage = "Hello ${room.ownerName}, this is Mancherial To-Let Admin regarding your room \"${room.title}\"."
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("admin_room_whatsapp_${room.roomId}")
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("WhatsApp")
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = { onAdminUpdateRoom(room, RoomApproval.APPROVED, null, null, null) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAvailable)
                                        ) { Text("Approve") }
                                        OutlinedButton(
                                            onClick = { onAdminUpdateRoom(room, RoomApproval.REJECTED, null, null, null) }
                                        ) { Text("Reject") }
                                        OutlinedButton(
                                            onClick = {
                                                val next = if (room.availabilityEnum == RoomAvailability.AVAILABLE) RoomAvailability.BOOKED else RoomAvailability.AVAILABLE
                                                onAdminUpdateRoom(room, null, next, null, null)
                                            }
                                        ) {
                                            Text(if (room.availabilityEnum == RoomAvailability.AVAILABLE) "Mark Booked" else "Mark Available")
                                        }
                                        OutlinedButton(
                                            onClick = { onAdminUpdateRoom(room, null, null, !room.featured, null) }
                                        ) {
                                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (room.featured) "Unfeature" else "Feature")
                                        }
                                        OutlinedButton(
                                            onClick = { onAdminUpdateRoom(room, null, null, null, !room.ownerVerified) }
                                        ) {
                                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (room.ownerVerified) "Unverify" else "Verify Owner")
                                        }
                                        OutlinedButton(onClick = { onViewRoom(room) }) {
                                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("View")
                                        }
                                        OutlinedButton(onClick = { onEditRoom(room) }) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val nextApproval = if (room.approvalEnum == RoomApproval.BLOCKED) {
                                                    RoomApproval.APPROVED
                                                } else {
                                                    RoomApproval.BLOCKED
                                                }
                                                onAdminUpdateRoom(room, nextApproval, null, null, null)
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralBooked)
                                        ) {
                                            Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (room.approvalEnum == RoomApproval.BLOCKED) "Unblock" else "Block")
                                        }
                                        OutlinedButton(
                                            onClick = { roomToDelete = room },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralBooked)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Delete")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminUsersScreen(
    allUsersUi: UiState<List<UserProfile>>,
    currentAdminUid: String,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onToggleBlockUser: (UserProfile) -> Unit,
    onTogglePaidAccess: (UserProfile) -> Unit = {},
    onDeleteUser: (String) -> Unit
) {
    val context = LocalContext.current
    var roleFilter by remember { mutableStateOf("ALL") }
    var userToDelete by remember { mutableStateOf<UserProfile?>(null) }

    if (userToDelete != null) {
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            title = { Text("Delete User Profile?") },
            text = { Text("Remove ${userToDelete!!.name} (${userToDelete!!.email})?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUser(userToDelete!!.userId)
                        userToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralBooked)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { userToDelete = null }) { Text("Cancel") } }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(LavenderBackground)) {
        MancherialGradientHeader(
            title = "Admin: Users & Owners",
            subtitle = "Inspect accounts, paid passes, block abusers, or remove users",
            language = language,
            onLanguageSelected = onLanguageSelected
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL", "USER", "OWNER", "PAID", "BLOCKED").forEach { tab ->
                FilterChip(
                    selected = roleFilter == tab,
                    onClick = { roleFilter = tab },
                    label = { Text(tab) }
                )
            }
        }

        when (allUsersUi) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VioletPrimary)
            }
            is UiState.Error -> EmptyStateView(title = "Error", subtitle = allUsersUi.message)
            is UiState.Success -> {
                val filtered = allUsersUi.data.filter { u ->
                    when (roleFilter) {
                        "USER" -> u.roleEnum == UserRole.USER
                        "OWNER" -> u.roleEnum == UserRole.OWNER
                        "PAID" -> u.paidAccessActive || u.ownerPassActive || u.userPassActive || u.searchRoomsPassActive
                        "BLOCKED" -> u.statusEnum == AccountStatus.BLOCKED
                        else -> true
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.userId }) { user ->
                        val isSelf = user.userId == currentAdminUid
                        val hasAnyPass = user.paidAccessActive || user.ownerPassActive || user.userPassActive || user.searchRoomsPassActive
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(user.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusChip(user.role, LavenderSurfaceVariant, VioletPrimary)
                                        if (user.paidAccessActive) {
                                            StatusChip("FULL PASS ₹${user.paidPlanAmountInr}", EmeraldContainer, EmeraldAvailable)
                                        } else {
                                            if (user.ownerPassActive) StatusChip("OWNER PASS", EmeraldContainer, EmeraldAvailable)
                                            if (user.userPassActive) StatusChip("USER PASS", EmeraldContainer, EmeraldAvailable)
                                            if (user.searchRoomsPassActive) StatusChip("MORE ROOMS", EmeraldContainer, EmeraldAvailable)
                                        }
                                        StatusChip(
                                            user.accountStatus,
                                            if (user.statusEnum == AccountStatus.ACTIVE) EmeraldContainer else CoralContainer,
                                            if (user.statusEnum == AccountStatus.ACTIVE) EmeraldAvailable else CoralBooked
                                        )
                                    }
                                }
                                Text("Email: ${user.email}", style = MaterialTheme.typography.bodySmall)
                                Text("Phone: ${user.phone.ifBlank { "N/A" }} • Joined: ${formatPostedDate(user.createdAt)}", style = MaterialTheme.typography.labelSmall)
                                if (user.phone.isNotBlank()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { dialPhone(context, user.phone) },
                                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("admin_user_call_${user.userId}")
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Call")
                                        }
                                        Button(
                                            onClick = {
                                                openWhatsAppDirect(
                                                    context = context,
                                                    phone = user.phone,
                                                    customMessage = "Hello ${user.name}, this is Mancherial To-Let Admin contacting you."
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("admin_user_whatsapp_${user.userId}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("WhatsApp")
                                        }
                                    }
                                }
                                if (!isSelf && user.roleEnum != UserRole.ADMIN) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(
                                            onClick = { onTogglePaidAccess(user) },
                                            modifier = Modifier.weight(1f).testTag("admin_user_paid_toggle_${user.userId}")
                                        ) {
                                            Text(if (hasAnyPass) "Revoke Pass" else "Activate Pass", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleBlockUser(user) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (user.statusEnum == AccountStatus.ACTIVE) "Block" else "Unblock", maxLines = 1)
                                        }
                                        IconButton(onClick = { userToDelete = user }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete User", tint = CoralBooked)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminReportsScreen(
    allReportsUi: UiState<List<ReportItem>>,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onViewRoom: (String) -> Unit,
    onHandleReport: (ReportItem, ReportStatus, String, Boolean, Boolean) -> Unit
) {
    var reportForDeleteRoom by remember { mutableStateOf<ReportItem?>(null) }

    if (reportForDeleteRoom != null) {
        AlertDialog(
            onDismissRequest = { reportForDeleteRoom = null },
            title = { Text("Delete Reported Room?") },
            text = { Text("Permanently delete fake listing \"${reportForDeleteRoom!!.roomTitle}\" and mark this report resolved?") },
            confirmButton = {
                Button(
                    onClick = {
                        onHandleReport(reportForDeleteRoom!!, ReportStatus.RESOLVED, "Deleted fake listing", false, true)
                        reportForDeleteRoom = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralBooked)
                ) { Text("Delete Listing") }
            },
            dismissButton = {
                TextButton(onClick = { reportForDeleteRoom = null }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(LavenderBackground)) {
        MancherialGradientHeader(
            title = "Admin: Fake Room Reports",
            subtitle = "Review complaints, block or delete fake listings",
            language = language,
            onLanguageSelected = onLanguageSelected
        )
        when (allReportsUi) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VioletPrimary)
            }
            is UiState.Error -> EmptyStateView(title = "Error", subtitle = allReportsUi.message)
            is UiState.Success -> {
                if (allReportsUi.data.isEmpty()) {
                    EmptyStateView(title = "No Reports", subtitle = "No listings have been flagged by users.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(allReportsUi.data, key = { it.reportId }) { rep ->
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(rep.roomTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        StatusChip(rep.status, LavenderSurfaceVariant, VioletPrimary)
                                    }
                                    Text("Reason: ${rep.reason}", style = MaterialTheme.typography.bodyMedium, color = CoralBooked, fontWeight = FontWeight.SemiBold)
                                    if (rep.details.isNotBlank()) {
                                        Text(rep.details, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text("Reporter: ${rep.reporterName} • ${formatPostedDate(rep.createdAt)}", style = MaterialTheme.typography.labelSmall)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(onClick = { onViewRoom(rep.roomId) }) {
                                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Inspect Room")
                                        }
                                        if (rep.statusEnum == ReportStatus.OPEN) {
                                            Button(
                                                onClick = { onHandleReport(rep, ReportStatus.RESOLVED, "Blocked fake listing", true, false) },
                                                colors = ButtonDefaults.buttonColors(containerColor = AmberPending)
                                            ) {
                                                Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Block Listing")
                                            }
                                            Button(
                                                onClick = { reportForDeleteRoom = rep },
                                                colors = ButtonDefaults.buttonColors(containerColor = CoralBooked)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Delete Listing")
                                            }
                                            OutlinedButton(
                                                onClick = { onHandleReport(rep, ReportStatus.DISMISSED, "Reviewed - no issue", false, false) }
                                            ) { Text("Dismiss") }
                                        }
                                    }
                                    if (rep.statusEnum != ReportStatus.OPEN && rep.adminAction.isNotBlank()) {
                                        Text("Action: ${rep.adminAction}", style = MaterialTheme.typography.labelMedium, color = TealAccent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminSettingsScreen(
    settings: AppSettings,
    securityConfig: AdminSecurityConfig = AdminSecurityConfig(),
    language: AppLanguage,
    isSubmitting: Boolean,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onSaveSecurityConfig: (pinEnabled: Boolean, newPin: String, requireGoogleReauth: Boolean, autoLockOnExit: Boolean) -> Unit = { _, _, _, _ -> },
    onUpdateHeroBanner: (Uri?) -> Unit,
    onSendAnnouncement: (title: String, message: String, onDone: () -> Unit) -> Unit
) {
    var appNotice by remember(settings) { mutableStateOf(settings.appNotice) }
    var supportPhone by remember(settings) { mutableStateOf(settings.supportPhone) }
    var supportEmail by remember(settings) { mutableStateOf(settings.supportEmail) }
    var maintenanceMode by remember(settings) { mutableStateOf(settings.maintenanceMode) }

    var ownerPaidEnabled by remember(settings) { mutableStateOf(settings.isOwnerPaidRequired) }
    var ownerPaidFeeText by remember(settings) { mutableStateOf(settings.effectiveOwnerPaidAmount.toString()) }
    var userPaidEnabled by remember(settings) { mutableStateOf(settings.isUserPaidRequired) }
    var userPaidFeeText by remember(settings) { mutableStateOf(settings.effectiveUserPaidAmount.toString()) }
    var paymentUpiId by remember(settings) { mutableStateOf(settings.paymentUpiId) }
    var paymentNote by remember(settings) { mutableStateOf(settings.paymentNote) }

    var searchLimitEnabled by remember(settings) { mutableStateOf(settings.searchLimitEnabled) }
    var freeSearchLimitText by remember(settings) { mutableStateOf(settings.freeSearchRoomLimit.toString()) }
    var searchPaidUnlockEnabled by remember(settings) { mutableStateOf(settings.searchPaidUnlockEnabled) }
    var searchPaidFeeText by remember(settings) { mutableStateOf(settings.effectiveSearchPaidAmount.toString()) }

    var pinEnabled by remember(securityConfig) { mutableStateOf(securityConfig.pinEnabled) }
    var newPinInput by remember { mutableStateOf("") }
    var requireGoogleReauth by remember(securityConfig) { mutableStateOf(securityConfig.requireGoogleReauthOnAdmin) }
    var autoLockOnExit by remember(securityConfig) { mutableStateOf(securityConfig.autoLockOnExit) }

    val localities = remember(settings) { mutableStateListOf<String>().apply { addAll(settings.localities) } }
    var newLocality by remember { mutableStateOf("") }

    val categories = remember(settings) { mutableStateListOf<String>().apply { addAll(settings.roomCategories) } }
    var newCategory by remember { mutableStateOf("") }

    val promoBanners = remember(settings) { mutableStateListOf<String>().apply { addAll(settings.promoBanners) } }
    var newBanner by remember { mutableStateOf("") }

    var broadcastTitle by remember { mutableStateOf("") }
    var broadcastMsg by remember { mutableStateOf("") }

    fun buildUpdatedSettings(): AppSettings {
        val ownerAmt = (ownerPaidFeeText.toLongOrNull() ?: 200L).coerceIn(1L, 100000L)
        val userAmt = (userPaidFeeText.toLongOrNull() ?: 100L).coerceIn(1L, 100000L)
        val searchAmt = (searchPaidFeeText.toLongOrNull() ?: 50L).coerceIn(1L, 100000L)
        val legacyScope = when {
            ownerPaidEnabled -> PaidScope.OWNER_LISTING
            userPaidEnabled -> PaidScope.USER_ACCESS
            else -> PaidScope.SEARCH_ROOMS
        }
        val legacyAmt = when (legacyScope) {
            PaidScope.OWNER_LISTING -> ownerAmt
            PaidScope.USER_ACCESS -> userAmt
            PaidScope.SEARCH_ROOMS -> searchAmt
        }
        return settings.copy(
            appNotice = appNotice,
            supportPhone = supportPhone,
            supportEmail = supportEmail,
            maintenanceMode = maintenanceMode,
            localities = localities.toList(),
            roomCategories = categories.toList(),
            promoBanners = promoBanners.toList(),
            paidModeEnabled = ownerPaidEnabled || userPaidEnabled,
            paidFeeAmountInr = legacyAmt,
            paidScope = legacyScope.name,
            ownerPaidEnabled = ownerPaidEnabled,
            ownerPaidAmountInr = ownerAmt,
            userPaidEnabled = userPaidEnabled,
            userPaidAmountInr = userAmt,
            paymentUpiId = paymentUpiId.trim(),
            paymentNote = paymentNote.trim(),
            searchLimitEnabled = searchLimitEnabled,
            freeSearchRoomLimit = (freeSearchLimitText.toLongOrNull() ?: 5L).coerceIn(1L, 500L),
            searchPaidUnlockEnabled = searchPaidUnlockEnabled,
            searchPaidAmountInr = searchAmt
        )
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateHeroBanner(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LavenderBackground)
            .verticalScroll(rememberScrollState())
    ) {
        MancherialGradientHeader(
            title = "Admin: Settings & Notices",
            subtitle = "Manage wallpaper, areas, categories, notices & broadcasts",
            language = language,
            onLanguageSelected = onLanguageSelected
        )

        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Home Wallpaper / Hero Banner Live Editor
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = VioletPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Home Wallpaper / Banner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Pick any photo from your phone to change the Home Banner live for all users (no APK update needed).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        if (settings.heroBannerImage.isNotBlank()) {
                            val bannerModel = remember(settings.heroBannerImage) {
                                decodeRoomImageModel(settings.heroBannerImage)
                            }
                            AsyncImage(
                                model = bannerModel,
                                contentDescription = "Current Home Wallpaper",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                error = painterResource(id = R.drawable.img_hero_mancherial),
                                placeholder = painterResource(id = R.drawable.img_hero_mancherial)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_mancherial),
                                contentDescription = "Default Mancherial Wallpaper",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                wallpaperPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("change_wallpaper_button")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Change Wallpaper")
                        }
                        if (settings.heroBannerImage.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onUpdateHeroBanner(null) },
                                enabled = !isSubmitting,
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("reset_wallpaper_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset")
                            }
                        }
                    }
                }
            }

            // App Notice & Support Settings
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("App Notice & Support", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = appNotice,
                        onValueChange = { appNotice = it },
                        label = { Text("Top App Notice Banner") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = supportPhone,
                        onValueChange = { supportPhone = it },
                        label = { Text("Support / WhatsApp Phone") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = supportEmail,
                        onValueChange = { supportEmail = it },
                        label = { Text("Support Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Maintenance Mode")
                        Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                    }
                }
            }

            // Separate Paid Amounts & ON/OFF (Owner Panel, User Panel, Rooms Limit)
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Paid Plans (Separate Fee per Panel)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Set separate ON/OFF switches and custom ₹ amounts for Owner Panel, User Panel, and More Search Rooms.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider()

                    // 1. OWNER PANEL FEE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("1. Owner Panel Paid Fee", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Charge room owners before posting new listings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = ownerPaidEnabled,
                            onCheckedChange = { checked ->
                                ownerPaidEnabled = checked
                                onSaveSettings(buildUpdatedSettings().copy(ownerPaidEnabled = checked, paidModeEnabled = checked || userPaidEnabled))
                            },
                            modifier = Modifier.testTag("admin_owner_paid_switch")
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(50L, 100L, 200L, 500L).forEach { preset ->
                            FilterChip(
                                selected = ownerPaidFeeText.toLongOrNull() == preset,
                                onClick = {
                                    ownerPaidFeeText = preset.toString()
                                    onSaveSettings(buildUpdatedSettings().copy(ownerPaidAmountInr = preset))
                                },
                                label = { Text("₹$preset") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = ownerPaidFeeText,
                        onValueChange = { ownerPaidFeeText = it.filter(Char::isDigit).take(6) },
                        label = { Text("Owner Panel Paid Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_owner_paid_fee_input")
                    )

                    HorizontalDivider()

                    // 2. USER PANEL FEE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("2. User Panel Paid Fee", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Charge renters to Call / WhatsApp / Enquire owners", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = userPaidEnabled,
                            onCheckedChange = { checked ->
                                userPaidEnabled = checked
                                onSaveSettings(buildUpdatedSettings().copy(userPaidEnabled = checked, paidModeEnabled = ownerPaidEnabled || checked))
                            },
                            modifier = Modifier.testTag("admin_user_paid_switch")
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(50L, 100L, 200L, 500L).forEach { preset ->
                            FilterChip(
                                selected = userPaidFeeText.toLongOrNull() == preset,
                                onClick = {
                                    userPaidFeeText = preset.toString()
                                    onSaveSettings(buildUpdatedSettings().copy(userPaidAmountInr = preset))
                                },
                                label = { Text("₹$preset") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = userPaidFeeText,
                        onValueChange = { userPaidFeeText = it.filter(Char::isDigit).take(6) },
                        label = { Text("User Panel Paid Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_user_paid_fee_input")
                    )

                    HorizontalDivider()

                    // Shared UPI Details
                    OutlinedTextField(
                        value = paymentUpiId,
                        onValueChange = { paymentUpiId = it },
                        label = { Text("Admin UPI ID (e.g. 9908156230@ybl)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_upi_id_input")
                    )
                    OutlinedTextField(
                        value = paymentNote,
                        onValueChange = { paymentNote = it },
                        label = { Text("Payment Instructions for Users") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveSettings(buildUpdatedSettings()) },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_paid_settings_button")
                    ) {
                        Text("Save Owner & User Paid Settings Live")
                    }
                }
            }

            // 3. Search Rooms Display Limit & More Rooms Paid Fee
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("3. Home & Search Rooms Limit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Show only 5 (or custom) rooms in Home & Search",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = searchLimitEnabled,
                            onCheckedChange = { checked ->
                                searchLimitEnabled = checked
                                onSaveSettings(buildUpdatedSettings().copy(searchLimitEnabled = checked))
                            },
                            modifier = Modifier.testTag("admin_search_limit_switch")
                        )
                    }

                    // Live Firestore confirmation banner so Admin always knows what is active right now
                    Surface(
                        color = if (settings.searchLimitEnabled) EmeraldContainer else AmberContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (settings.searchLimitEnabled) {
                                "LIVE NOW: Showing ${settings.freeSearchRoomLimit} rooms in Search • More Unlock: ${if (settings.searchPaidUnlockEnabled) "ON (₹${settings.effectiveSearchPaidAmount})" else "OFF"}"
                            } else {
                                "LIVE NOW: Search Limit is OFF — All rooms are visible"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (settings.searchLimitEnabled) EmeraldAvailable else AmberPending,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(1L, 2L, 3L, 5L, 10L, 20L).forEach { preset ->
                            FilterChip(
                                selected = freeSearchLimitText.toLongOrNull() == preset,
                                onClick = {
                                    freeSearchLimitText = preset.toString()
                                    searchLimitEnabled = true
                                    onSaveSettings(buildUpdatedSettings().copy(searchLimitEnabled = true, freeSearchRoomLimit = preset))
                                },
                                label = { Text("$preset ${if (preset == 1L) "Room" else "Rooms"}") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = freeSearchLimitText,
                        onValueChange = { freeSearchLimitText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Custom Rooms Count in Search (e.g. 5)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_search_limit_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Paid Option for More Rooms", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Turn ON so users pay ₹${searchPaidFeeText.ifBlank { "50" }} to unlock all remaining rooms; OFF hides pay button",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = searchPaidUnlockEnabled,
                            onCheckedChange = { checked ->
                                searchPaidUnlockEnabled = checked
                                val effectiveLimitOn = if (checked) true else searchLimitEnabled
                                searchLimitEnabled = effectiveLimitOn
                                onSaveSettings(
                                    buildUpdatedSettings().copy(
                                        searchLimitEnabled = effectiveLimitOn,
                                        searchPaidUnlockEnabled = checked
                                    )
                                )
                            },
                            modifier = Modifier.testTag("admin_search_paid_unlock_switch")
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(20L, 50L, 100L, 200L).forEach { preset ->
                            FilterChip(
                                selected = searchPaidFeeText.toLongOrNull() == preset,
                                onClick = {
                                    searchPaidFeeText = preset.toString()
                                    onSaveSettings(buildUpdatedSettings().copy(searchPaidAmountInr = preset))
                                },
                                label = { Text("₹$preset") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchPaidFeeText,
                        onValueChange = { searchPaidFeeText = it.filter(Char::isDigit).take(6) },
                        label = { Text("More Search Rooms Paid Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_search_paid_fee_input")
                    )

                    Button(
                        onClick = { onSaveSettings(buildUpdatedSettings()) },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_search_limit_button")
                    ) {
                        Text("Save Rooms Limit & More Fee Live")
                    }
                }
            }

            // Admin Sign-In & Console Security
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = VioletPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Admin Sign-In & Console Security", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Only the authorized Admin Google account can enter Admin. Add a secret 4–6 digit PIN & Google Re-Verify lock for extra safety.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Admin Security PIN Lock", fontWeight = FontWeight.Medium)
                        Switch(
                            checked = pinEnabled,
                            onCheckedChange = { pinEnabled = it },
                            modifier = Modifier.testTag("admin_security_pin_switch")
                        )
                    }
                    if (pinEnabled) {
                        OutlinedTextField(
                            value = newPinInput,
                            onValueChange = { newPinInput = it.filter(Char::isDigit).take(6) },
                            label = {
                                Text(
                                    if (securityConfig.pinHash.isNotBlank()) "Change Admin PIN (4–6 digits, optional)"
                                    else "Set 4–6 Digit Admin PIN *"
                                )
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_security_pin_input")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Verify Google on Admin Open", fontWeight = FontWeight.Medium)
                            Text(
                                text = "Require interactive Google Sign-In confirmation to enter Admin",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = requireGoogleReauth,
                            onCheckedChange = { requireGoogleReauth = it },
                            modifier = Modifier.testTag("admin_security_google_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-Lock Admin on Exit", fontWeight = FontWeight.Medium)
                        Switch(
                            checked = autoLockOnExit,
                            onCheckedChange = { autoLockOnExit = it },
                            modifier = Modifier.testTag("admin_security_autolock_switch")
                        )
                    }
                    Button(
                        onClick = {
                            onSaveSecurityConfig(pinEnabled, newPinInput, requireGoogleReauth, autoLockOnExit)
                            newPinInput = ""
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_security_button")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Admin Security Live")
                    }
                }
            }

            // Localities / Areas Manager
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Manage Areas / Localities", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Add areas like Mancherial, ACC, Luxettipet, Kyathanpally. Tap a chip to remove.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        localities.forEach { loc ->
                            InputChip(
                                selected = false,
                                onClick = { if (localities.size > 1) localities.remove(loc) },
                                label = { Text(loc) },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                    val missingSuggestions = SUGGESTED_LOCALITY_ADDITIONS.filter { sug ->
                        localities.none { it.equals(sug, ignoreCase = true) }
                    }
                    if (missingSuggestions.isNotEmpty()) {
                        Text("Quick Add Areas:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            missingSuggestions.forEach { sug ->
                                FilterChip(
                                    selected = false,
                                    onClick = { localities.add(sug) },
                                    label = { Text("+ $sug") }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newLocality,
                            onValueChange = { newLocality = it },
                            label = { Text("Add Area (e.g. Mancherial, ACC)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_new_locality_input")
                        )
                        Button(
                            onClick = {
                                val clean = newLocality.trim()
                                if (clean.length >= 2 && localities.none { it.equals(clean, ignoreCase = true) }) {
                                    localities.add(clean)
                                    newLocality = ""
                                }
                            },
                            modifier = Modifier.testTag("admin_add_locality_button")
                        ) { Text("Add") }
                    }
                    OutlinedButton(
                        onClick = { onSaveSettings(buildUpdatedSettings()) },
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_localities_button")
                    ) {
                        Text("Save Areas Live")
                    }
                }
            }

            // Room Categories Manager
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Manage Room Categories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            InputChip(
                                selected = false,
                                onClick = { if (categories.size > 1) categories.remove(cat) },
                                label = { Text(cat) },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCategory,
                            onValueChange = { newCategory = it },
                            label = { Text("New Category") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val clean = newCategory.trim()
                            if (clean.isNotEmpty() && !categories.contains(clean)) {
                                categories.add(clean)
                                newCategory = ""
                            }
                        }) { Text("Add") }
                    }
                }
            }

            // Advertisements / Promo Banners
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Manage Advertisements / Promo Texts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    promoBanners.forEach { banner ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(banner, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { promoBanners.remove(banner) }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove Ad")
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newBanner,
                            onValueChange = { newBanner = it },
                            label = { Text("New Promo / Ad Text") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val clean = newBanner.trim()
                            if (clean.isNotEmpty()) {
                                promoBanners.add(clean)
                                newBanner = ""
                            }
                        }) { Text("Add") }
                    }
                }
            }

            Button(
                onClick = { onSaveSettings(buildUpdatedSettings()) },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save App Settings", fontWeight = FontWeight.Bold)
            }

            // Send Broadcast Notification
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = PinkDeep)
                        Spacer(Modifier.width(6.dp))
                        Text("Send Broadcast Notification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = broadcastTitle,
                        onValueChange = { broadcastTitle = it },
                        label = { Text("Announcement Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = broadcastMsg,
                        onValueChange = { broadcastMsg = it },
                        label = { Text("Announcement Message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSendAnnouncement(broadcastTitle, broadcastMsg) {
                                broadcastTitle = ""
                                broadcastMsg = ""
                            }
                        },
                        enabled = !isSubmitting && broadcastTitle.isNotBlank() && broadcastMsg.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = PinkDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Send to All Users", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
