package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthManager
import com.example.data.PhotoStorageDataSource
import com.example.data.RoomDataSource
import com.example.data.StorageRepository
import com.example.data.unwrapFirestoreException
import com.example.model.AccountStatus
import com.example.model.AdminSecurityConfig
import com.example.model.AppLanguage
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.EnquiryItem
import com.example.model.EnquiryStatus
import com.example.model.FavouriteItem
import com.example.model.PaidScope
import com.example.model.PaymentRequest
import com.example.model.PaymentStatus
import com.example.model.ReportItem
import com.example.model.ReportStatus
import com.example.model.RoomApproval
import com.example.model.RoomAvailability
import com.example.model.RoomFilterState
import com.example.model.RoomListing
import com.example.model.RoomSortOption
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class WorkspaceMode {
    USER, OWNER, ADMIN
}

class MainViewModel(
    private val repository: RoomDataSource,
    private val storageRepository: PhotoStorageDataSource,
    val currentUserId: String,
    isBootstrappedAdminOverride: Boolean? = null
) : ViewModel() {

    val isBootstrappedAdmin: Boolean =
        isBootstrappedAdminOverride ?: AuthManager.isBootstrappedAdmin(Firebase.auth.currentUser)

    private val _language = MutableStateFlow(AppLanguage.BOTH)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _workspaceMode = MutableStateFlow(WorkspaceMode.USER)
    val workspaceMode: StateFlow<WorkspaceMode> = _workspaceMode.asStateFlow()

    private val _filterState = MutableStateFlow(RoomFilterState())
    val filterState: StateFlow<RoomFilterState> = _filterState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _previewSearchLimitAsFreeUser = MutableStateFlow(true)
    val previewSearchLimitAsFreeUser: StateFlow<Boolean> = _previewSearchLimitAsFreeUser.asStateFlow()

    private val _previewPaidLocksAsUser = MutableStateFlow(false)
    val previewPaidLocksAsUser: StateFlow<Boolean> = _previewPaidLocksAsUser.asStateFlow()

    fun setPreviewSearchLimitAsFreeUser(preview: Boolean) {
        _previewSearchLimitAsFreeUser.value = preview
    }

    fun setPreviewPaidLocksAsUser(preview: Boolean) {
        _previewPaidLocksAsUser.value = preview
    }

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { profile ->
            profile?.let { _language.value = it.languageEnum }
            UiState.Success(profile)
        }
        .catch { error ->
            val root = error.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val isAdminUser: StateFlow<Boolean> = repository.observeIsAdminRecord(currentUserId)
        .map { hasAdminRecord -> isBootstrappedAdmin || hasAdminRecord }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), isBootstrappedAdmin)

    val approvedRoomsState: StateFlow<UiState<List<RoomListing>>> = repository.observeApprovedRooms()
        .map<List<RoomListing>, UiState<List<RoomListing>>> { UiState.Success(it) }
        .catch { error ->
            val root = error.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Failed to load rooms"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val filteredRooms: StateFlow<List<RoomListing>> = combine(approvedRoomsState, _filterState) { roomsUi, filter ->
        val rooms = (roomsUi as? UiState.Success)?.data ?: return@combine emptyList()
        applyFiltersAndSort(rooms, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ownerRoomsState: StateFlow<UiState<List<RoomListing>>> = repository.observeOwnerRooms(currentUserId)
        .map<List<RoomListing>, UiState<List<RoomListing>>> { UiState.Success(it) }
        .catch { error ->
            val root = error.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Failed to load your listings"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val favouritesState: StateFlow<List<FavouriteItem>> = repository.observeUserFavourites(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val favouriteRoomIds: StateFlow<Set<String>> = favouritesState
        .map { list -> list.map { it.roomId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val userEnquiriesState: StateFlow<UiState<List<EnquiryItem>>> = repository.observeUserEnquiries(currentUserId)
        .map<List<EnquiryItem>, UiState<List<EnquiryItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = error.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Failed to load enquiries"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ownerEnquiriesState: StateFlow<UiState<List<EnquiryItem>>> = repository.observeOwnerEnquiries(currentUserId)
        .map<List<EnquiryItem>, UiState<List<EnquiryItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = error.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Failed to load owner enquiries"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<AppNotification>>> = repository.observeUserNotifications(currentUserId)
        .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
        .catch { error ->
            val root = error.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Failed to load notifications"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val unreadNotificationCount: StateFlow<Int> = notificationsState
        .map { state ->
            (state as? UiState.Success)?.data?.count { !it.readStatus } ?: 0
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val appSettings: StateFlow<AppSettings> = repository.observeAppSettings()
        .catch { emit(AppSettings()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    // Admin-only reactive streams (never attached unless user is verified Admin)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminAllRoomsState: StateFlow<UiState<List<RoomListing>>> = isAdminUser
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllRoomsForAdmin()
                .map<List<RoomListing>, UiState<List<RoomListing>>> { UiState.Success(it) }
                .catch { error -> emit(UiState.Error(error.unwrapFirestoreException().message ?: "Error")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminAllUsersState: StateFlow<UiState<List<UserProfile>>> = isAdminUser
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllUsersForAdmin()
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error -> emit(UiState.Error(error.unwrapFirestoreException().message ?: "Error")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminAllReportsState: StateFlow<UiState<List<ReportItem>>> = isAdminUser
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllReportsForAdmin()
                .map<List<ReportItem>, UiState<List<ReportItem>>> { UiState.Success(it) }
                .catch { error -> emit(UiState.Error(error.unwrapFirestoreException().message ?: "Error")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val userPaymentsState: StateFlow<UiState<List<PaymentRequest>>> = repository.observeUserPayments(currentUserId)
        .map<List<PaymentRequest>, UiState<List<PaymentRequest>>> { UiState.Success(it) }
        .catch { error ->
            val root = error.unwrapFirestoreException()
            emit(UiState.Error(root.message ?: "Failed to load payments"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminAllPaymentsState: StateFlow<UiState<List<PaymentRequest>>> = isAdminUser
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllPaymentsForAdmin()
                .map<List<PaymentRequest>, UiState<List<PaymentRequest>>> { UiState.Success(it) }
                .catch { error -> emit(UiState.Error(error.unwrapFirestoreException().message ?: "Error")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminSecurityConfig: StateFlow<AdminSecurityConfig> = isAdminUser
        .flatMapLatest { admin ->
            if (!admin) flowOf(AdminSecurityConfig())
            else repository.observeAdminSecurityConfig()
                .catch { emit(AdminSecurityConfig()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminSecurityConfig())

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        viewModelScope.launch {
            repository.updateLanguagePreference(lang)
        }
    }

    fun setWorkspaceMode(mode: WorkspaceMode) {
        if (mode == WorkspaceMode.ADMIN && !isAdminUser.value) {
            _snackbarMessage.value = "Admin access is restricted to authorized administrators."
            return
        }
        _workspaceMode.value = mode
    }

    fun updateFilter(transform: (RoomFilterState) -> RoomFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun resetFilters() {
        _filterState.value = RoomFilterState()
    }

    fun saveUserProfile(
        name: String,
        phone: String,
        role: UserRole,
        preferredLanguage: AppLanguage,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveUserRegistration(name, phone, role, preferredLanguage)
            _isSubmitting.value = false
            result.onSuccess {
                _language.value = preferredLanguage
                _snackbarMessage.value = "Profile saved successfully"
                onComplete()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Failed to save profile"
            }
        }
    }

    fun submitRoomWithPhotos(
        existingRoomId: String?,
        existingImageUrls: List<String>,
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
        availabilityStatus: RoomAvailability,
        isAdminEditor: Boolean = false,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val roomId = existingRoomId ?: repository.newRoomId()

            val finalImages = existingImageUrls.toMutableList()
            if (newPhotoUris.isNotEmpty()) {
                _uploadProgress.value = 0.05f
                val uploadRes = storageRepository.uploadRoomPhotos(
                    ownerId = currentUserId,
                    roomId = roomId,
                    imageUris = newPhotoUris.take((10 - finalImages.size).coerceAtLeast(0)),
                    onProgress = { _uploadProgress.value = it }
                )
                _uploadProgress.value = null
                uploadRes.onSuccess { encodedPhotos ->
                    finalImages.addAll(encodedPhotos)
                }.onFailure { err ->
                    _isSubmitting.value = false
                    _snackbarMessage.value =
                        "Photo processing failed (${err.localizedMessage ?: "Please try fewer or smaller photos"})."
                    return@launch
                }
            }

            val totalImageChars = finalImages.take(10).sumOf { it.length }
            if (totalImageChars > StorageRepository.MAX_TOTAL_FIRESTORE_IMAGE_CHARS) {
                _isSubmitting.value = false
                _snackbarMessage.value =
                    "Total photo size is too large for one listing. Please remove 1-2 photos and try again."
                return@launch
            }

            val canActAsAdmin = isAdminEditor && isAdminUser.value
            val result = repository.submitOrUpdateRoom(
                roomId = roomId,
                isEdit = existingRoomId != null,
                ownerName = ownerName,
                ownerPhone = ownerPhone,
                title = title,
                roomType = roomType,
                locality = locality,
                address = address,
                tenantPreference = tenantPreference,
                monthlyRent = monthlyRent,
                advanceAmount = advanceAmount,
                depositRefundable = depositRefundable,
                maintenance = maintenance,
                electricityCharges = electricityCharges,
                waterFacility = waterFacility,
                roomSize = roomSize,
                bedrooms = bedrooms,
                bathrooms = bathrooms,
                furnishing = furnishing,
                parking = parking,
                facilities = facilities,
                description = description,
                images = finalImages.take(10),
                latitude = latitude,
                longitude = longitude,
                availableFrom = availableFrom,
                availabilityStatus = availabilityStatus,
                isAdminEditor = canActAsAdmin
            )

            _isSubmitting.value = false
            result.onSuccess {
                _snackbarMessage.value = if (existingRoomId != null) {
                    "Room updated successfully"
                } else {
                    "Room submitted for Admin approval!"
                }
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Failed to save room"
            }
        }
    }

    fun toggleRoomAvailability(room: RoomListing) {
        if (room.ownerId != currentUserId && !isAdminUser.value) {
            _snackbarMessage.value = "Owners can only manage their own listings."
            return
        }
        val next = if (room.availabilityEnum == RoomAvailability.AVAILABLE) {
            RoomAvailability.BOOKED
        } else {
            RoomAvailability.AVAILABLE
        }
        viewModelScope.launch {
            repository.toggleRoomAvailability(room.roomId, next).onSuccess {
                _snackbarMessage.value = "Marked as ${next.name}"
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to update status"
            }
        }
    }

    fun deleteRoom(roomId: String, onDone: () -> Unit = {}) {
        val isOwnedByCurrentUser = (ownerRoomsState.value as? UiState.Success)?.data?.any {
            it.roomId == roomId && it.ownerId == currentUserId
        } == true
        if (!isOwnedByCurrentUser && !isAdminUser.value) {
            _snackbarMessage.value = "Owners can only delete their own listings."
            return
        }
        viewModelScope.launch {
            repository.deleteRoom(roomId).onSuccess {
                _snackbarMessage.value = "Listing deleted"
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Delete failed"
            }
        }
    }

    fun recordRoomView(roomId: String) {
        viewModelScope.launch {
            repository.incrementRoomViewCount(roomId)
        }
    }

    fun toggleFavourite(roomId: String) {
        val isFav = favouriteRoomIds.value.contains(roomId)
        viewModelScope.launch {
            repository.toggleFavourite(roomId, isFav).onSuccess {
                _snackbarMessage.value = if (isFav) "Removed from Favourites" else "Saved to Favourites"
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Could not update favourites"
            }
        }
    }

    fun sendEnquiry(room: RoomListing, senderName: String, senderPhone: String, message: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.sendEnquiry(room, senderName, senderPhone, message)
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarMessage.value = "Enquiry sent to ${room.ownerName}!"
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to send enquiry"
            }
        }
    }

    fun updateEnquiryStatus(enquiryId: String, status: EnquiryStatus) {
        viewModelScope.launch {
            repository.updateEnquiryStatus(enquiryId, status).onSuccess {
                _snackbarMessage.value = "Enquiry marked ${status.name}"
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Update failed"
            }
        }
    }

    fun submitReport(room: RoomListing, reporterName: String, reason: String, details: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.submitReport(room, reporterName, reason, details)
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarMessage.value = "Report submitted to Admin for review."
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Could not submit report"
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    // --- ADMIN ACTIONS ---

    fun adminUpdateRoom(
        room: RoomListing,
        approvalStatus: RoomApproval? = null,
        availabilityStatus: RoomAvailability? = null,
        featured: Boolean? = null,
        ownerVerified: Boolean? = null
    ) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        viewModelScope.launch {
            repository.adminUpdateRoom(room, approvalStatus, availabilityStatus, featured, ownerVerified)
                .onSuccess { _snackbarMessage.value = "Room updated by Admin" }
                .onFailure { _snackbarMessage.value = it.message ?: "Admin update failed" }
        }
    }

    fun adminToggleUserBlock(user: UserProfile) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        val next = if (user.statusEnum == AccountStatus.ACTIVE) AccountStatus.BLOCKED else AccountStatus.ACTIVE
        viewModelScope.launch {
            repository.adminSetUserAccountStatus(user.userId, next)
                .onSuccess { _snackbarMessage.value = "User ${user.name} is now ${next.name}" }
                .onFailure { _snackbarMessage.value = it.message ?: "Failed to update user" }
        }
    }

    fun adminDeleteUser(userId: String) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        viewModelScope.launch {
            repository.adminDeleteUser(userId)
                .onSuccess { _snackbarMessage.value = "User profile removed" }
                .onFailure { _snackbarMessage.value = it.message ?: "Failed to remove user" }
        }
    }

    fun submitPaymentRequest(
        userProfile: UserProfile,
        upiReference: String,
        note: String,
        purposeOverride: PaidScope? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val settings = appSettings.value
            val effectivePurpose = purposeOverride ?: settings.paidScopeEnum
            val feeAmount = settings.feeForScope(effectivePurpose)
            val res = repository.submitPaymentRequest(
                userProfile = userProfile,
                purpose = effectivePurpose,
                amountInr = feeAmount,
                upiReference = upiReference,
                note = note
            )
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarMessage.value = "Payment submitted! Admin will verify & activate your pass."
                onDone()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Could not submit payment"
            }
        }
    }

    fun adminHandlePayment(
        payment: PaymentRequest,
        status: PaymentStatus,
        adminNote: String
    ) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        viewModelScope.launch {
            repository.adminHandlePayment(payment, status, adminNote)
                .onSuccess {
                    _snackbarMessage.value = if (status == PaymentStatus.APPROVED) {
                        "Payment approved & user pass activated!"
                    } else {
                        "Payment marked rejected"
                    }
                }
                .onFailure { _snackbarMessage.value = it.message ?: "Failed to update payment" }
        }
    }

    fun adminToggleUserPaidAccess(user: UserProfile) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        val nextActive = !user.paidAccessActive
        val fee = appSettings.value.paidFeeAmountInr
        viewModelScope.launch {
            repository.adminSetUserPaidAccess(user.userId, nextActive, fee)
                .onSuccess {
                    _snackbarMessage.value = if (nextActive) {
                        "Paid pass activated for ${user.name}"
                    } else {
                        "Paid pass revoked for ${user.name}"
                    }
                }
                .onFailure { _snackbarMessage.value = it.message ?: "Failed to update user pass" }
        }
    }

    fun adminHandleReport(
        report: ReportItem,
        status: ReportStatus,
        actionNote: String,
        blockRoom: Boolean,
        deleteRoom: Boolean = false
    ) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        viewModelScope.launch {
            repository.adminHandleReport(report, status, actionNote, blockRoom, deleteRoom)
                .onSuccess {
                    _snackbarMessage.value = when {
                        deleteRoom -> "Fake listing deleted & report resolved"
                        blockRoom -> "Listing blocked & report resolved"
                        else -> "Report updated"
                    }
                }
                .onFailure { _snackbarMessage.value = it.message ?: "Action failed" }
        }
    }

    fun adminSaveSettings(settings: AppSettings) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.adminUpdateSettings(settings)
            _isSubmitting.value = false
            res.onSuccess { _snackbarMessage.value = "App settings saved" }
                .onFailure { _snackbarMessage.value = it.message ?: "Failed to save settings" }
        }
    }

    fun adminSaveSecurityConfig(
        pinEnabled: Boolean,
        newPinInput: String,
        requireGoogleReauth: Boolean,
        autoLockOnExit: Boolean
    ) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        val current = adminSecurityConfig.value
        val cleanPin = newPinInput.filter(Char::isDigit).trim()
        val finalSalt: String
        val finalHash: String
        if (pinEnabled) {
            if (cleanPin.isNotEmpty()) {
                if (cleanPin.length !in 4..6) {
                    _snackbarMessage.value = "Admin PIN must be 4 to 6 digits."
                    return
                }
                finalSalt = AuthManager.generatePinSalt()
                finalHash = AuthManager.hashAdminPin(cleanPin, finalSalt)
            } else if (current.pinHash.isNotBlank() && current.pinSalt.isNotBlank()) {
                finalSalt = current.pinSalt
                finalHash = current.pinHash
            } else {
                _snackbarMessage.value = "Enter a 4 to 6 digit Admin Security PIN."
                return
            }
        } else {
            finalSalt = current.pinSalt
            finalHash = current.pinHash
        }

        val updated = AdminSecurityConfig(
            pinEnabled = pinEnabled,
            pinHash = finalHash,
            pinSalt = finalSalt,
            requireGoogleReauthOnAdmin = requireGoogleReauth,
            autoLockOnExit = autoLockOnExit
        )
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.adminUpdateSecurityConfig(updated)
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarMessage.value = if (pinEnabled || requireGoogleReauth) {
                    "Admin Sign-In Security saved & active!"
                } else {
                    "Admin security settings updated."
                }
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to save security settings"
            }
        }
    }

    fun adminUpdateHeroBanner(imageUri: Uri?) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            if (imageUri == null) {
                applyHeroBannerEncoded("")
                return@launch
            }
            val encodedRes = storageRepository.uploadRoomPhotos(currentUserId, "hero_banner", listOf(imageUri)) {}
            val encoded = encodedRes.getOrNull()?.firstOrNull()
            if (encoded.isNullOrBlank()) {
                _isSubmitting.value = false
                _snackbarMessage.value = encodedRes.exceptionOrNull()?.message ?: "Could not process selected wallpaper"
                return@launch
            }
            applyHeroBannerEncoded(encoded)
        }
    }

    internal fun adminApplyHeroBannerEncoded(encoded: String) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            applyHeroBannerEncoded(encoded)
        }
    }

    private suspend fun applyHeroBannerEncoded(encoded: String) {
        if (encoded.length > 400_000) {
            _isSubmitting.value = false
            _snackbarMessage.value = "Selected wallpaper is too large. Try another photo."
            return
        }
        val saveRes = repository.adminUpdateSettings(appSettings.value.copy(heroBannerImage = encoded))
        _isSubmitting.value = false
        saveRes.onSuccess {
            _snackbarMessage.value = if (encoded.isBlank()) "Default home wallpaper restored!" else "Home wallpaper updated live!"
        }.onFailure {
            _snackbarMessage.value = it.message ?: "Failed to update wallpaper"
        }
    }

    fun adminSendAnnouncement(title: String, message: String, onDone: () -> Unit) {
        if (!isAdminUser.value) {
            _snackbarMessage.value = "Admin authorization required."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.adminSendBroadcastNotification(title, message)
            _isSubmitting.value = false
            res.onSuccess {
                _snackbarMessage.value = "Broadcast announcement sent!"
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to send announcement"
            }
        }
    }

    private fun applyFiltersAndSort(rooms: List<RoomListing>, filter: RoomFilterState): List<RoomListing> {
        val q = filter.searchQuery.trim().lowercase()
        val filtered = rooms.filter { room ->
            if (!filter.showBooked && room.availabilityEnum == RoomAvailability.BOOKED) return@filter false
            if (filter.locality != "All Areas" && !room.locality.equals(filter.locality, ignoreCase = true)) return@filter false
            if (filter.roomType != "All" && !room.roomType.equals(filter.roomType, ignoreCase = true)) return@filter false
            if (filter.tenantPreference != "Any" &&
                !room.tenantPreference.equals("Any", ignoreCase = true) &&
                !room.tenantPreference.equals(filter.tenantPreference, ignoreCase = true)
            ) return@filter false
            if (filter.maxRent != null && room.monthlyRent > filter.maxRent) return@filter false
            if (filter.minRent != null && room.monthlyRent < filter.minRent) return@filter false
            if (filter.maxAdvance != null && room.advanceAmount > filter.maxAdvance) return@filter false
            if (filter.furnishing != "Any" && !room.furnishing.equals(filter.furnishing, ignoreCase = true)) return@filter false

            val facLower = room.facilities.map { it.lowercase() }
            if (filter.attachedBathroom && facLower.none { it.contains("bathroom") } && room.bathrooms <= 0L) return@filter false
            if (filter.parkingAvailable && room.parking.equals("None", ignoreCase = true) && facLower.none { it.contains("parking") }) return@filter false
            if (filter.waterFacility && room.waterFacility.isBlank() && facLower.none { it.contains("water") }) return@filter false
            if (filter.electricity && room.electricityCharges.isBlank() && facLower.none { it.contains("electricity") }) return@filter false
            if (filter.kitchen && facLower.none { it.contains("kitchen") }) return@filter false
            if (filter.lift && facLower.none { it.contains("lift") }) return@filter false
            if (filter.ac && facLower.none { it == "ac" || it.contains("air") }) return@filter false
            if (filter.wifi && facLower.none { it.contains("wi-fi") || it.contains("wifi") }) return@filter false
            if (filter.immediateOnly && !room.availableFrom.contains("immediate", ignoreCase = true)) return@filter false

            if (q.isNotEmpty()) {
                val hay = "${room.title} ${room.locality} ${room.address} ${room.roomType} ${room.description} ${room.facilities.joinToString(" ")}".lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }

        return when (filter.sortOption) {
            RoomSortOption.RENT_LOW_TO_HIGH -> filtered.sortedWith(
                compareByDescending<RoomListing> { it.featured }.thenBy { it.monthlyRent }
            )
            RoomSortOption.RENT_HIGH_TO_LOW -> filtered.sortedWith(
                compareByDescending<RoomListing> { it.featured }.thenByDescending { it.monthlyRent }
            )
            RoomSortOption.NEWEST -> filtered.sortedWith(
                compareByDescending<RoomListing> { it.featured }.thenByDescending { it.createdAt?.seconds ?: 0L }
            )
        }
    }
}
