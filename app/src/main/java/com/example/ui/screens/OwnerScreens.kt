package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.util.decodeRoomImageModel
import com.example.i18n.Strings
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.EnquiryItem
import com.example.model.EnquiryStatus
import com.example.model.FACILITY_OPTIONS
import com.example.model.FURNISHING_OPTIONS
import com.example.model.PARKING_OPTIONS
import com.example.model.RoomApproval
import com.example.model.RoomAvailability
import com.example.model.RoomListing
import com.example.model.TENANT_PREFERENCES
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.coordsForLocality
import com.example.ui.components.ApprovalBadge
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocationPickerCard
import com.example.ui.components.MancherialGradientHeader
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
import com.example.util.forwardGeocodeAddress
import com.example.util.openWhatsApp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun OwnerDashboardScreen(
    userProfile: UserProfile?,
    ownerRoomsUi: UiState<List<RoomListing>>,
    ownerEnquiriesUi: UiState<List<EnquiryItem>>,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onAddRoomClick: () -> Unit,
    onViewMyRooms: () -> Unit,
    onViewEnquiries: () -> Unit,
    onSwitchToUserMode: () -> Unit
) {
    val rooms = (ownerRoomsUi as? UiState.Success)?.data ?: emptyList()
    val enquiries = (ownerEnquiriesUi as? UiState.Success)?.data ?: emptyList()

    val totalViews = rooms.sumOf { it.viewCount }
    val pendingCount = rooms.count { it.approvalEnum == RoomApproval.PENDING }
    val approvedCount = rooms.count { it.approvalEnum == RoomApproval.APPROVED }
    val bookedCount = rooms.count { it.availabilityEnum == RoomAvailability.BOOKED }
    val newEnquiries = enquiries.count { it.statusEnum == EnquiryStatus.NEW }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LavenderBackground)
            .verticalScroll(rememberScrollState())
    ) {
        MancherialGradientHeader(
            title = Strings.ownerPanel.get(language),
            subtitle = "Welcome, ${userProfile?.name ?: "Owner"}",
            language = language,
            onLanguageSelected = onLanguageSelected
        ) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSwitchToUserMode,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("switch_to_user_mode_button")
            ) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Switch to Tenant Browse Mode")
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OwnerStatCard("Total Rooms", "${rooms.size}", VioletPrimary, Modifier.weight(1f))
                OwnerStatCard("Approved Live", "$approvedCount", EmeraldAvailable, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OwnerStatCard("Pending Admin", "$pendingCount", AmberPending, Modifier.weight(1f))
                OwnerStatCard("Booked", "$bookedCount", PinkDeep, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OwnerStatCard("Total Views", "$totalViews", TealAccent, Modifier.weight(1f))
                OwnerStatCard("New Enquiries", "$newEnquiries", VioletPrimary, Modifier.weight(1f))
            }

            Button(
                onClick = onAddRoomClick,
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("owner_add_room_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add New Room Listing • కొత్త గది చేర్చండి", fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onViewMyRooms,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Text("My Rooms (${rooms.size})")
                }
                OutlinedButton(
                    onClick = onViewEnquiries,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Text("Enquiries (${enquiries.size})")
                }
            }
        }
    }
}

@Composable
private fun OwnerStatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun MyListingsScreen(
    ownerRoomsUi: UiState<List<RoomListing>>,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onAddRoomClick: () -> Unit,
    onEditRoom: (RoomListing) -> Unit,
    onViewRoom: (RoomListing) -> Unit,
    onToggleAvailability: (RoomListing) -> Unit,
    onDeleteRoom: (String) -> Unit
) {
    var roomToDelete by remember { mutableStateOf<RoomListing?>(null) }

    if (roomToDelete != null) {
        AlertDialog(
            onDismissRequest = { roomToDelete = null },
            title = { Text("Delete Listing?") },
            text = { Text("Remove \"${roomToDelete!!.title}\" permanently?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRoom(roomToDelete!!.roomId)
                        roomToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { roomToDelete = null }) { Text("Cancel") } }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(LavenderBackground)) {
        MancherialGradientHeader(
            title = Strings.navMyListings.get(language),
            subtitle = "Manage your posted rooms & availability",
            language = language,
            onLanguageSelected = onLanguageSelected
        )

        when (ownerRoomsUi) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VioletPrimary)
            }
            is UiState.Error -> EmptyStateView(title = "Error", subtitle = ownerRoomsUi.message)
            is UiState.Success -> {
                if (ownerRoomsUi.data.isEmpty()) {
                    EmptyStateView(
                        title = "No Rooms Posted Yet",
                        subtitle = "List your vacant room, 1BHK, 2BHK, PG or shop in Mancherial directly to tenants.",
                        actionLabel = "+ Add New Room",
                        onAction = onAddRoomClick
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Button(
                                onClick = onAddRoomClick,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add New Room")
                            }
                        }
                        items(ownerRoomsUi.data, key = { it.roomId }) { room ->
                            OwnerRoomItemCard(
                                room = room,
                                language = language,
                                onView = { onViewRoom(room) },
                                onEdit = { onEditRoom(room) },
                                onToggleAvailability = { onToggleAvailability(room) },
                                onDelete = { roomToDelete = room }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerRoomItemCard(
    room: RoomListing,
    language: AppLanguage,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onToggleAvailability: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth().clickable { onView() }
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ApprovalBadge(status = room.approvalStatus, language = language)
                AvailabilityBadge(
                    isAvailable = room.availabilityEnum == RoomAvailability.AVAILABLE,
                    language = language
                )
            }
            Text(room.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "${room.locality} • ${room.roomType} • ${formatInr(room.monthlyRent)}/mo",
                style = MaterialTheme.typography.bodyMedium,
                color = VioletPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = TealAccent)
                Spacer(Modifier.width(4.dp))
                Text("${room.viewCount} views • Posted ${formatPostedDate(room.createdAt)}", style = MaterialTheme.typography.labelSmall)
            }
            when (room.approvalEnum) {
                RoomApproval.PENDING -> Text(
                    text = "Awaiting Admin approval before tenants can see this listing.",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberPending
                )
                RoomApproval.REJECTED -> Text(
                    text = "Not live — tap Edit to revise details and resubmit for approval.",
                    style = MaterialTheme.typography.labelSmall,
                    color = PinkDeep
                )
                RoomApproval.BLOCKED -> Text(
                    text = "Listing blocked by Admin. Contact support if you need assistance.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
                RoomApproval.APPROVED -> Unit
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", maxLines = 1)
                }
                Button(
                    onClick = onToggleAvailability,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (room.availabilityEnum == RoomAvailability.AVAILABLE) PinkDeep else EmeraldAvailable
                    ),
                    modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize()
                ) {
                    Text(
                        if (room.availabilityEnum == RoomAvailability.AVAILABLE) "Mark Booked" else "Mark Available",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun OwnerEnquiriesScreen(
    enquiriesUi: UiState<List<EnquiryItem>>,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onUpdateStatus: (String, EnquiryStatus) -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(LavenderBackground)) {
        MancherialGradientHeader(
            title = "Tenant Enquiries",
            subtitle = "Respond to prospective tenants directly",
            language = language,
            onLanguageSelected = onLanguageSelected
        )
        when (enquiriesUi) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VioletPrimary)
            }
            is UiState.Error -> EmptyStateView(title = "Error", subtitle = enquiriesUi.message)
            is UiState.Success -> {
                if (enquiriesUi.data.isEmpty()) {
                    EmptyStateView(
                        title = "No Enquiries Yet",
                        subtitle = "When tenants enquire about your rooms, their contact info and messages appear here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(enquiriesUi.data, key = { it.enquiryId }) { enq ->
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(enq.roomTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        StatusChip(enq.status, LavenderSurfaceVariant, VioletPrimary)
                                    }
                                    Text("From: ${enq.userName} (${enq.userPhone.ifBlank { "No phone" }})", style = MaterialTheme.typography.labelMedium, color = TealAccent)
                                    Text(enq.message, style = MaterialTheme.typography.bodyMedium)
                                    if (enq.userPhone.isNotBlank()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { dialPhone(context, enq.userPhone) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Call")
                                            }
                                            Button(
                                                onClick = { openWhatsApp(context, enq.userPhone, enq.roomTitle) },
                                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("WhatsApp")
                                            }
                                        }
                                    }
                                    if (enq.statusEnum != EnquiryStatus.CLOSED) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (enq.statusEnum == EnquiryStatus.NEW) {
                                                OutlinedButton(
                                                    onClick = { onUpdateStatus(enq.enquiryId, EnquiryStatus.CONTACTED) },
                                                    modifier = Modifier.weight(1f)
                                                ) { Text("Mark Contacted") }
                                            }
                                            OutlinedButton(
                                                onClick = { onUpdateStatus(enq.enquiryId, EnquiryStatus.CLOSED) },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Close") }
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
fun AddOrEditRoomScreen(
    editingRoom: RoomListing?,
    userProfile: UserProfile?,
    settings: AppSettings,
    language: AppLanguage,
    isSubmitting: Boolean,
    uploadProgress: Float?,
    isAdminEditor: Boolean,
    requiresPaidPostPass: Boolean = false,
    onRequirePaidPass: () -> Unit = {},
    onLanguageSelected: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onDeleteRoom: (() -> Unit)? = null,
    onSubmit: (
        existingRoomId: String?,
        existingImages: List<String>,
        newPhotoUris: List<Uri>,
        ownerName: String,
        ownerPhone: String,
        title: String,
        roomType: String,
        locality: String,
        address: String,
        tenantPreference: String,
        monthlyRent: Long,
        advanceAmount: Long,
        depositRefundable: Boolean,
        maintenance: Long,
        electricityCharges: String,
        waterFacility: String,
        roomSize: String,
        bedrooms: Long,
        bathrooms: Long,
        furnishing: String,
        parking: String,
        facilities: List<String>,
        description: String,
        latitude: Double,
        longitude: Double,
        availableFrom: String,
        availabilityStatus: RoomAvailability
    ) -> Unit
) {
    val baseLocalities = settings.localities.ifEmpty { listOf("Mancherial", "ACC") }
    val customAreaOption = "Custom Area (Type)"
    val localities = baseLocalities + customAreaOption
    val categories = settings.roomCategories.ifEmpty { listOf("1BHK") }

    val initialLocalityIsPreset = editingRoom == null || baseLocalities.any { it.equals(editingRoom.locality, ignoreCase = true) }
    var title by remember(editingRoom) { mutableStateOf(editingRoom?.title ?: "") }
    var roomType by remember(editingRoom) { mutableStateOf(editingRoom?.roomType ?: categories.first()) }
    var locality by remember(editingRoom) {
        mutableStateOf(
            if (initialLocalityIsPreset) (editingRoom?.locality ?: baseLocalities.first())
            else customAreaOption
        )
    }
    var customLocality by remember(editingRoom) {
        mutableStateOf(if (initialLocalityIsPreset) "" else editingRoom.locality)
    }
    var address by remember(editingRoom) { mutableStateOf(editingRoom?.address ?: "") }
    var rentText by remember(editingRoom) { mutableStateOf(editingRoom?.monthlyRent?.toString() ?: "") }
    var advanceText by remember(editingRoom) { mutableStateOf(editingRoom?.advanceAmount?.toString() ?: "0") }
    var depositRefundable by remember(editingRoom) { mutableStateOf(editingRoom?.depositRefundable ?: true) }
    var maintenanceText by remember(editingRoom) { mutableStateOf(editingRoom?.maintenance?.toString() ?: "0") }
    var electricity by remember(editingRoom) { mutableStateOf(editingRoom?.electricityCharges ?: "As per meter") }
    var water by remember(editingRoom) { mutableStateOf(editingRoom?.waterFacility ?: "24x7 Bore + Municipal Water") }
    var roomSize by remember(editingRoom) { mutableStateOf(editingRoom?.roomSize ?: "") }
    var bedroomsText by remember(editingRoom) { mutableStateOf((editingRoom?.bedrooms ?: 1L).toString()) }
    var bathroomsText by remember(editingRoom) { mutableStateOf((editingRoom?.bathrooms ?: 1L).toString()) }
    var furnishing by remember(editingRoom) { mutableStateOf(editingRoom?.furnishing ?: FURNISHING_OPTIONS.first()) }
    var parking by remember(editingRoom) { mutableStateOf(editingRoom?.parking ?: PARKING_OPTIONS[1]) }
    var tenantPref by remember(editingRoom) { mutableStateOf(editingRoom?.tenantPreference ?: "Any") }
    var availableFrom by remember(editingRoom) { mutableStateOf(editingRoom?.availableFrom ?: "Immediate") }
    var isAvailable by remember(editingRoom) {
        mutableStateOf((editingRoom?.availabilityEnum ?: RoomAvailability.AVAILABLE) == RoomAvailability.AVAILABLE)
    }
    var description by remember(editingRoom) { mutableStateOf(editingRoom?.description ?: "") }
    var ownerName by remember(editingRoom, userProfile) {
        mutableStateOf(editingRoom?.ownerName ?: userProfile?.name ?: "")
    }
    var ownerPhone by remember(editingRoom, userProfile) {
        mutableStateOf(editingRoom?.ownerPhone ?: userProfile?.phone ?: "")
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val initialCoords = coordsForLocality(locality)
    var lat by remember(editingRoom) { mutableStateOf(editingRoom?.latitude ?: initialCoords.first) }
    var lng by remember(editingRoom) { mutableStateOf(editingRoom?.longitude ?: initialCoords.second) }
    var pinManuallyAdjusted by remember(editingRoom) { mutableStateOf(editingRoom != null) }
    var isGeocodingOnSubmit by remember { mutableStateOf(false) }

    val selectedFacilities = remember(editingRoom) {
        mutableStateListOf<String>().apply {
            addAll(editingRoom?.facilities ?: listOf("Water Facility", "Electricity"))
        }
    }

    val existingImages = remember(editingRoom) {
        mutableStateListOf<String>().apply { addAll(editingRoom?.images ?: emptyList()) }
    }
    val newPhotoUris = remember { mutableStateListOf<Uri>() }

    val remainingSlots = (10 - existingImages.size - newPhotoUris.size).coerceAtLeast(0)
    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val allowed = uris.take((10 - existingImages.size - newPhotoUris.size).coerceAtLeast(0))
            newPhotoUris.addAll(allowed)
        }
    }

    var formError by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog && editingRoom != null && onDeleteRoom != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Room Listing?") },
            text = { Text("Permanently remove \"${editingRoom.title}\"? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteRoom()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(LavenderBackground)) {
        MancherialGradientHeader(
            title = if (editingRoom != null) "Edit Room Listing" else "Add New Room",
            subtitle = "Up to 10 photos • Approved by Admin before going live",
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
            if (editingRoom == null && requiresPaidPostPass) {
                val ownerFee = settings.effectiveOwnerPaidAmount
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AmberContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Owner Posting Pass Required • ${formatInr(ownerFee)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AmberPending
                        )
                        Text(
                            text = "Admin enabled Owner Room Post Fee (${formatInr(ownerFee)}). Pay via UPI & submit UTR to unlock posting rooms.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = onRequirePaidPass,
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("owner_pay_post_pass_button")
                        ) {
                            Text("Pay ${formatInr(ownerFee)} & Unlock Posting")
                        }
                    }
                }
            }

            // Photos Section
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Room Photos (${existingImages.size + newPhotoUris.size}/10)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = {
                                if (remainingSlots > 0) {
                                    multiPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                } else {
                                    onStatusMessage("Maximum 10 photos reached")
                                }
                            },
                            enabled = remainingSlots > 0 && !isSubmitting,
                            modifier = Modifier.testTag("pick_room_photos_button")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Photos")
                        }
                    }

                    if (existingImages.isNotEmpty() || newPhotoUris.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            existingImages.forEach { url ->
                                val existingModel = remember(url) { decodeRoomImageModel(url) }
                                Box(modifier = Modifier.size(92.dp)) {
                                    AsyncImage(
                                        model = existingModel,
                                        contentDescription = "Existing room photo",
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .clickable { existingImages.remove(url) }
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.padding(4.dp))
                                    }
                                }
                            }
                            newPhotoUris.forEach { uri ->
                                Box(modifier = Modifier.size(92.dp)) {
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = "Selected room photo",
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .clickable { newPhotoUris.remove(uri) }
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.padding(4.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (uploadProgress != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Saving photos: ${(uploadProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            LinearProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            // Basic Info Card
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Room Title * (e.g. Spacious 1BHK near R.P. Road)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("room_title_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DropdownSelector(
                            label = "Room Type",
                            selectedValue = roomType,
                            options = categories,
                            onSelected = { roomType = it },
                            modifier = Modifier.weight(1f)
                        )
                        DropdownSelector(
                            label = "Area / Locality",
                            selectedValue = locality,
                            options = localities,
                            onSelected = { newLoc ->
                                locality = newLoc
                                if (!pinManuallyAdjusted) {
                                    val c = coordsForLocality(if (newLoc == customAreaOption) customLocality else newLoc)
                                    lat = c.first
                                    lng = c.second
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (locality == customAreaOption) {
                        OutlinedTextField(
                            value = customLocality,
                            onValueChange = { updated ->
                                customLocality = updated
                                if (!pinManuallyAdjusted && updated.trim().length >= 3) {
                                    val c = coordsForLocality(updated)
                                    lat = c.first
                                    lng = c.second
                                }
                            },
                            label = { Text("Enter Area Name * (e.g. Mancherial, ACC)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("custom_locality_input")
                        )
                    }

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Full Address & Landmark *") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("room_address_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rentText,
                            onValueChange = { rentText = it.filter(Char::isDigit).take(6) },
                            label = { Text("Monthly Rent (₹) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("room_rent_input")
                        )
                        OutlinedTextField(
                            value = advanceText,
                            onValueChange = { advanceText = it.filter(Char::isDigit).take(7) },
                            label = { Text("Advance / Deposit (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Refundable Deposit", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = depositRefundable, onCheckedChange = { depositRefundable = it })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = maintenanceText,
                            onValueChange = { maintenanceText = it.filter(Char::isDigit).take(5) },
                            label = { Text("Maintenance (₹/mo)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = electricity,
                            onValueChange = { electricity = it },
                            label = { Text("Electricity Charges") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = water,
                            onValueChange = { water = it },
                            label = { Text("Water Facility") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = roomSize,
                            onValueChange = { roomSize = it },
                            label = { Text("Room Size (e.g. 500 sq.ft)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bedroomsText,
                            onValueChange = { bedroomsText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Bedrooms") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bathroomsText,
                            onValueChange = { bathroomsText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Bathrooms") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DropdownSelector(
                            label = "Furnishing",
                            selectedValue = furnishing,
                            options = FURNISHING_OPTIONS,
                            onSelected = { furnishing = it },
                            modifier = Modifier.weight(1f)
                        )
                        DropdownSelector(
                            label = "Parking",
                            selectedValue = parking,
                            options = PARKING_OPTIONS,
                            onSelected = { parking = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DropdownSelector(
                            label = "Preferred For",
                            selectedValue = tenantPref,
                            options = TENANT_PREFERENCES,
                            onSelected = { tenantPref = it },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = availableFrom,
                            onValueChange = { availableFrom = it },
                            label = { Text("Available From") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Facilities & Description
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Facilities", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FACILITY_OPTIONS.forEach { fac ->
                            val selected = selectedFacilities.contains(fac)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) selectedFacilities.remove(fac)
                                    else if (selectedFacilities.size < 20) selectedFacilities.add(fac)
                                },
                                label = { Text(fac) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Room Description") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text("Owner Name *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ownerPhone,
                            onValueChange = { ownerPhone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(14) },
                            label = { Text("Owner Phone *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("room_phone_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAvailable) "Status: Available" else "Status: Booked",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(checked = isAvailable, onCheckedChange = { isAvailable = it })
                    }
                }
            }

            // Location Picker Map
            val activeLocalityName = if (locality == customAreaOption) customLocality.trim().ifBlank { "Mancherial" } else locality
            LocationPickerCard(
                latitude = lat,
                longitude = lng,
                locality = activeLocalityName,
                addressText = address,
                onCoordinatesChanged = { newLat, newLng ->
                    lat = newLat
                    lng = newLng
                    pinManuallyAdjusted = true
                },
                onAddressResolved = { detected ->
                    address = detected
                },
                onStatusMessage = onStatusMessage
            )

            if (!formError.isNullOrBlank()) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = formError!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            com.example.ui.components.PhysicalInspectionDisclaimerCard(language = language)

            Button(
                onClick = {
                    if (editingRoom == null && requiresPaidPostPass) {
                        onRequirePaidPass()
                        return@Button
                    }
                    val rent = rentText.toLongOrNull() ?: 0L
                    val adv = advanceText.toLongOrNull() ?: 0L
                    val maint = maintenanceText.toLongOrNull() ?: 0L
                    val beds = bedroomsText.toLongOrNull() ?: 1L
                    val baths = bathroomsText.toLongOrNull() ?: 1L
                    val resolvedLocality = if (locality == customAreaOption) customLocality.trim() else locality
                    when {
                        title.trim().length < 3 -> formError = "Room title must be at least 3 characters."
                        resolvedLocality.length < 2 -> formError = "Please enter the area / locality name (e.g. Mancherial, ACC)."
                        address.trim().length < 5 -> formError = "Please enter the full address (min 5 chars)."
                        rent < 500L -> formError = "Monthly rent must be at least ₹500."
                        ownerName.trim().isEmpty() -> formError = "Owner name is required."
                        ownerPhone.filter(Char::isDigit).length < 10 -> formError = "Valid 10-digit owner phone is required."
                        else -> {
                            formError = null
                            scope.launch {
                                var submitLat = lat
                                var submitLng = lng
                                if (!pinManuallyAdjusted) {
                                    isGeocodingOnSubmit = true
                                    val geocoded = withTimeoutOrNull(1800L) {
                                        forwardGeocodeAddress(context, address, resolvedLocality)
                                    }
                                    if (geocoded != null) {
                                        submitLat = geocoded.first
                                        submitLng = geocoded.second
                                        lat = submitLat
                                        lng = submitLng
                                    }
                                    isGeocodingOnSubmit = false
                                }
                                onSubmit(
                                    editingRoom?.roomId,
                                    existingImages.toList(),
                                    newPhotoUris.toList(),
                                    ownerName,
                                    ownerPhone,
                                    title,
                                    roomType,
                                    resolvedLocality,
                                    address,
                                    tenantPref,
                                    rent,
                                    adv,
                                    depositRefundable,
                                    maint,
                                    electricity,
                                    water,
                                    roomSize,
                                    beds,
                                    baths,
                                    furnishing,
                                    parking,
                                    selectedFacilities.toList(),
                                    description,
                                    submitLat,
                                    submitLng,
                                    availableFrom,
                                    if (isAvailable) RoomAvailability.AVAILABLE else RoomAvailability.BOOKED
                                )
                            }
                        }
                    }
                },
                enabled = !isSubmitting && !isGeocodingOnSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("submit_room_button")
            ) {
                if (isSubmitting || isGeocodingOnSubmit) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                } else {
                    Text(
                        text = when {
                            editingRoom != null -> "Save Changes"
                            requiresPaidPostPass -> "Pay ${formatInr(settings.paidFeeAmountInr)} to Submit Room"
                            else -> "Submit Listing for Approval"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (editingRoom != null && onDeleteRoom != null) {
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("edit_room_delete_button")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete This Listing", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
