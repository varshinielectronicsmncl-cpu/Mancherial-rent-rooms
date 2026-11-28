package com.example

import android.net.Uri
import com.example.data.AuthManager
import com.example.data.PhotoStorageDataSource
import com.example.data.RoomDataSource
import com.example.model.AccountStatus
import com.example.model.AppLanguage
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.DEFAULT_LOCALITIES
import com.example.model.EnquiryItem
import com.example.model.EnquiryStatus
import com.example.model.FavouriteItem
import com.example.model.NotificationType
import com.example.model.ReportItem
import com.example.model.ReportStatus
import com.example.model.RoomApproval
import com.example.model.RoomAvailability
import com.example.model.RoomListing
import com.example.model.RoomSortOption
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.coordsForLocality
import com.example.i18n.Strings
import com.example.util.buildDialUriString
import com.example.util.buildWhatsAppDirectUrlString
import com.example.util.buildWhatsAppUrlString
import com.example.util.decodeRoomImageModel
import com.example.util.formatInr
import java.util.Base64
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.WorkspaceMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class MancherialAppVerificationTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.attachCoreCollectors(vm: MainViewModel) {
        backgroundScope.launch { vm.userProfileState.collect {} }
        backgroundScope.launch { vm.isAdminUser.collect {} }
        backgroundScope.launch { vm.approvedRoomsState.collect {} }
        backgroundScope.launch { vm.filteredRooms.collect {} }
        backgroundScope.launch { vm.ownerRoomsState.collect {} }
        backgroundScope.launch { vm.favouriteRoomIds.collect {} }
        backgroundScope.launch { vm.userEnquiriesState.collect {} }
        backgroundScope.launch { vm.ownerEnquiriesState.collect {} }
        backgroundScope.launch { vm.notificationsState.collect {} }
        backgroundScope.launch { vm.adminAllRoomsState.collect {} }
        backgroundScope.launch { vm.adminAllUsersState.collect {} }
        backgroundScope.launch { vm.adminAllReportsState.collect {} }
    }

    @Test
    fun indianPhoneNormalization_acceptsValidNumbersAndRejectsInvalid() {
        assertEquals("+919876543210", AuthManager.normalizeIndianPhone("9876543210"))
        assertEquals("+919876543210", AuthManager.normalizeIndianPhone("+91 98765-43210"))
        assertEquals("+919876543210", AuthManager.normalizeIndianPhone("919876543210"))
        assertEquals("+919876543210", AuthManager.normalizeIndianPhone("09876543210"))

        assertNull(AuthManager.normalizeIndianPhone("5876543210")) // Doesn't start with 6-9
        assertNull(AuthManager.normalizeIndianPhone("98765"))      // Too short
        assertNull(AuthManager.normalizeIndianPhone(""))           // Blank
    }

    @Test
    fun tenantAndOwnerRegistration_saveCorrectRolesAndProfiles() = runTest(testDispatcher) {
        val backend = InMemoryMancherialBackend()
        val storage = FakePhotoStorage()

        // 1. Tenant OTP login + registration
        val tenantPhone = AuthManager.normalizeIndianPhone("9123456789")!!
        val tenantVm = MainViewModel(
            repository = backend.asUser("tenant_1"),
            storageRepository = storage,
            currentUserId = "tenant_1",
            isBootstrappedAdminOverride = false
        )
        attachCoreCollectors(tenantVm)
        advanceUntilIdle()

        var tenantSaved = false
        tenantVm.saveUserProfile(
            name = "Ramesh Tenant",
            phone = tenantPhone,
            role = UserRole.USER,
            preferredLanguage = AppLanguage.BOTH
        ) { tenantSaved = true }
        advanceUntilIdle()

        assertTrue(tenantSaved)
        val tenantProfile = (tenantVm.userProfileState.value as UiState.Success).data
        assertEquals("Ramesh Tenant", tenantProfile?.name)
        assertEquals("+919123456789", tenantProfile?.phone)
        assertEquals(UserRole.USER, tenantProfile?.roleEnum)

        // 2. Owner OTP login + registration
        val ownerPhone = AuthManager.normalizeIndianPhone("+91 98765 43210")!!
        val ownerVm = MainViewModel(
            repository = backend.asUser("owner_1"),
            storageRepository = storage,
            currentUserId = "owner_1",
            isBootstrappedAdminOverride = false
        )
        attachCoreCollectors(ownerVm)
        advanceUntilIdle()

        var ownerSaved = false
        ownerVm.saveUserProfile(
            name = "Srinivas Owner",
            phone = ownerPhone,
            role = UserRole.OWNER,
            preferredLanguage = AppLanguage.TE
        ) { ownerSaved = true }
        advanceUntilIdle()

        assertTrue(ownerSaved)
        val ownerProfile = (ownerVm.userProfileState.value as UiState.Success).data
        assertEquals("Srinivas Owner", ownerProfile?.name)
        assertEquals("+919876543210", ownerProfile?.phone)
        assertEquals(UserRole.OWNER, ownerProfile?.roleEnum)
    }

    @Test
    fun addRoomWithCustomRent3750_pendingUntilAdminApproves_thenVisibleAndFilterable() = runTest(testDispatcher) {
        val backend = InMemoryMancherialBackend()
        backend.adminIds.value = setOf("admin_1")
        val storage = FakePhotoStorage()

        val ownerVm = MainViewModel(
            repository = backend.asUser("owner_1"),
            storageRepository = storage,
            currentUserId = "owner_1",
            isBootstrappedAdminOverride = false
        )
        val tenantVm = MainViewModel(
            repository = backend.asUser("tenant_1"),
            storageRepository = storage,
            currentUserId = "tenant_1",
            isBootstrappedAdminOverride = false
        )
        val adminVm = MainViewModel(
            repository = backend.asUser("admin_1"),
            storageRepository = storage,
            currentUserId = "admin_1",
            isBootstrappedAdminOverride = true
        )

        attachCoreCollectors(ownerVm)
        attachCoreCollectors(tenantVm)
        attachCoreCollectors(adminVm)
        advanceUntilIdle()

        // Seed 2 already-approved comparison rooms (₹2,500 and ₹6,000)
        backend.seedApprovedRoom(
            RoomListing(
                roomId = "room_low",
                ownerId = "owner_seed",
                ownerName = "Seed Owner 1",
                ownerPhone = "+919000000001",
                title = "Compact Single Room",
                roomType = "Single Room",
                locality = "Naspur",
                address = "Main Road, Naspur",
                monthlyRent = 2500L,
                advanceAmount = 2500L,
                maintenance = 0L,
                approvalStatus = RoomApproval.APPROVED.name,
                availabilityStatus = RoomAvailability.AVAILABLE.name
            )
        )
        backend.seedApprovedRoom(
            RoomListing(
                roomId = "room_high",
                ownerId = "owner_seed",
                ownerName = "Seed Owner 2",
                ownerPhone = "+919000000002",
                title = "Spacious 2BHK Flat",
                roomType = "2BHK",
                locality = "R.P. Road",
                address = "Near Clock Tower, R.P. Road",
                monthlyRent = 6000L,
                advanceAmount = 12000L,
                maintenance = 500L,
                approvalStatus = RoomApproval.APPROVED.name,
                availabilityStatus = RoomAvailability.AVAILABLE.name
            )
        )
        advanceUntilIdle()

        // Owner adds room with custom Monthly Rent ₹3,750 and attached photos (capped cleanly to <=10)
        var submitted = false
        val photoUrls = (1..12).map { "https://firebasestorage.example/rooms/owner_1/photo_$it.jpg" }
        ownerVm.submitRoomWithPhotos(
            existingRoomId = null,
            existingImageUrls = photoUrls,
            newPhotoUris = emptyList(),
            ownerName = "Srinivas Owner",
            ownerPhone = "+919876543210",
            title = "Cozy 1BHK near R.P. Road",
            roomType = "1BHK",
            locality = "R.P. Road",
            address = "House 4-12, R.P. Road, Mancherial",
            tenantPreference = "Family",
            monthlyRent = 3750L,
            advanceAmount = 7500L,
            depositRefundable = true,
            maintenance = 250L,
            electricityCharges = "As per meter",
            waterFacility = "24x7 Bore + Municipal",
            roomSize = "550 sq.ft",
            bedrooms = 1L,
            bathrooms = 1L,
            furnishing = "Semi-Furnished",
            parking = "Bike",
            facilities = listOf("Attached Bathroom", "Water Facility", "Wi-Fi"),
            description = "Clean 1BHK for small family",
            latitude = 18.8729,
            longitude = 79.4478,
            availableFrom = "Immediate",
            availabilityStatus = RoomAvailability.AVAILABLE
        ) { submitted = true }
        advanceUntilIdle()

        assertTrue(submitted)
        assertEquals("₹3,750", formatInr(3750L))

        val ownerRooms = (ownerVm.ownerRoomsState.value as UiState.Success).data
        assertEquals(1, ownerRooms.size)
        val createdRoom = ownerRooms.first()
        assertEquals(3750L, createdRoom.monthlyRent)
        assertEquals(7500L, createdRoom.advanceAmount)
        assertEquals(250L, createdRoom.maintenance)
        assertEquals(10, createdRoom.images.size) // 10-photo cap enforced
        assertEquals(RoomApproval.PENDING, createdRoom.approvalEnum)

        // Pending room MUST NOT appear on Tenant Home yet
        assertFalse(tenantVm.filteredRooms.value.any { it.roomId == createdRoom.roomId })

        // Unauthorized non-admin cannot approve or enter Admin Workspace
        assertFalse(ownerVm.isAdminUser.value)
        ownerVm.setWorkspaceMode(WorkspaceMode.ADMIN)
        assertEquals(WorkspaceMode.USER, ownerVm.workspaceMode.value)
        ownerVm.adminUpdateRoom(createdRoom, approvalStatus = RoomApproval.APPROVED)
        advanceUntilIdle()
        assertEquals(RoomApproval.PENDING, backend.rooms.value.first { it.roomId == createdRoom.roomId }.approvalEnum)

        // Authorized Admin logs in, switches to ADMIN mode, and approves ₹3,750 room
        assertTrue(adminVm.isAdminUser.value)
        adminVm.setWorkspaceMode(WorkspaceMode.ADMIN)
        assertEquals(WorkspaceMode.ADMIN, adminVm.workspaceMode.value)
        adminVm.adminUpdateRoom(createdRoom, approvalStatus = RoomApproval.APPROVED, ownerVerified = true)
        advanceUntilIdle()

        // Approved ₹3,750 room now visible to Tenant + owner received approval notification
        assertTrue(tenantVm.filteredRooms.value.any { it.roomId == createdRoom.roomId })
        val ownerNotifs = (ownerVm.notificationsState.value as UiState.Success).data
        assertTrue(ownerNotifs.any { it.typeEnum == NotificationType.APPROVAL && it.roomId == createdRoom.roomId })

        // Rent filtering verification around ₹3,750
        tenantVm.updateFilter { it.copy(maxRent = 3000L) }
        advanceUntilIdle()
        assertEquals(listOf("room_low"), tenantVm.filteredRooms.value.map { it.roomId })

        tenantVm.updateFilter { it.copy(minRent = 3750L, maxRent = 3750L) }
        advanceUntilIdle()
        assertEquals(listOf(createdRoom.roomId), tenantVm.filteredRooms.value.map { it.roomId })

        tenantVm.updateFilter { it.copy(minRent = 3000L, maxRent = 5000L) }
        advanceUntilIdle()
        assertEquals(listOf(createdRoom.roomId), tenantVm.filteredRooms.value.map { it.roomId })

        // Sort Low -> High and High -> Low across all 3 rooms
        tenantVm.resetFilters()
        tenantVm.updateFilter { it.copy(sortOption = RoomSortOption.RENT_LOW_TO_HIGH) }
        advanceUntilIdle()
        assertEquals(listOf(2500L, 3750L, 6000L), tenantVm.filteredRooms.value.map { it.monthlyRent })

        tenantVm.updateFilter { it.copy(sortOption = RoomSortOption.RENT_HIGH_TO_LOW) }
        advanceUntilIdle()
        assertEquals(listOf(6000L, 3750L, 2500L), tenantVm.filteredRooms.value.map { it.monthlyRent })

        // Booked status toggle hides room when showBooked == false and reveals when showBooked == true
        val approvedCreatedRoom = backend.rooms.value.first { it.roomId == createdRoom.roomId }
        ownerVm.toggleRoomAvailability(approvedCreatedRoom)
        advanceUntilIdle()
        assertFalse(tenantVm.filteredRooms.value.any { it.roomId == createdRoom.roomId })

        tenantVm.updateFilter { it.copy(showBooked = true) }
        advanceUntilIdle()
        val bookedRoomInList = tenantVm.filteredRooms.value.first { it.roomId == createdRoom.roomId }
        assertEquals(RoomAvailability.BOOKED, bookedRoomInList.availabilityEnum)
    }

    @Test
    fun callOwnerAndWhatsAppHelpers_buildValidIntentsStrings() {
        assertEquals("tel:+919876543210", buildDialUriString("+91 98765-43210"))
        assertEquals("tel:9876543210", buildDialUriString("9876543210"))
        assertNull(buildDialUriString("   "))

        val wa10 = buildWhatsAppUrlString("9876543210", "Cozy 1BHK near R.P. Road")!!
        assertTrue(wa10.startsWith("https://wa.me/919876543210?text="))
        assertTrue(wa10.contains("Cozy%201BHK%20near%20R.P.%20Road"))

        val wa12 = buildWhatsAppUrlString("+91 98765 43210", "Studio Room")!!
        assertTrue(wa12.startsWith("https://wa.me/919876543210?text="))

        assertNull(buildWhatsAppUrlString("", "Room"))

        val directAdminWa = buildWhatsAppDirectUrlString(
            phone = "9908156230",
            customMessage = "Hello LED PROJECTS, this is Mancherial To-Let Admin contacting you."
        )!!
        assertTrue(directAdminWa.startsWith("https://wa.me/919908156230?text="))
        assertTrue(directAdminWa.contains("Mancherial%20To-Let%20Admin"))
        assertNull(buildWhatsAppDirectUrlString("   ", "Hello"))
    }

    @Test
    fun physicalInspectionDisclaimer_containsBothLanguagesAndOwnerRenterResponsibility() {
        val en = Strings.physicalInspectionNote.get(AppLanguage.EN)
        val te = Strings.physicalInspectionNote.get(AppLanguage.TE)
        val both = Strings.physicalInspectionNote.compact(AppLanguage.BOTH)

        assertTrue(en.contains("physically", ignoreCase = true))
        assertTrue(en.contains("Room Owner", ignoreCase = true))
        assertTrue(en.contains("Renter", ignoreCase = true))
        assertTrue(te.contains("Physical"))
        assertTrue(te.contains("బాధ్యత"))
        assertTrue(both.contains(en) && both.contains(te))
    }

    @Test
    fun ownerIsolationFavouritesEnquiriesAndAdminReportModeration() = runTest(testDispatcher) {
        val backend = InMemoryMancherialBackend()
        backend.adminIds.value = setOf("admin_1")
        val storage = FakePhotoStorage()

        backend.seedApprovedRoom(
            RoomListing(
                roomId = "room_owner1",
                ownerId = "owner_1",
                ownerName = "Owner One",
                ownerPhone = "+919876543210",
                title = "Genuine 1BHK",
                monthlyRent = 3750L,
                approvalStatus = RoomApproval.APPROVED.name,
                availabilityStatus = RoomAvailability.AVAILABLE.name
            )
        )

        val otherOwnerVm = MainViewModel(backend.asUser("owner_2"), storage, "owner_2", false)
        val tenantVm = MainViewModel(backend.asUser("tenant_1"), storage, "tenant_1", false)
        val owner1Vm = MainViewModel(backend.asUser("owner_1"), storage, "owner_1", false)
        val adminVm = MainViewModel(backend.asUser("admin_1"), storage, "admin_1", true)

        attachCoreCollectors(otherOwnerVm)
        attachCoreCollectors(tenantVm)
        attachCoreCollectors(owner1Vm)
        attachCoreCollectors(adminVm)
        advanceUntilIdle()

        val room = backend.rooms.value.first()

        // Other owner cannot toggle or delete owner_1's listing
        otherOwnerVm.toggleRoomAvailability(room)
        otherOwnerVm.deleteRoom(room.roomId)
        advanceUntilIdle()
        assertEquals(1, backend.rooms.value.size)
        assertEquals(RoomAvailability.AVAILABLE, backend.rooms.value.first().availabilityEnum)

        // Tenant toggles favourite & sends enquiry -> owner receives enquiry + notification
        tenantVm.toggleFavourite(room.roomId)
        advanceUntilIdle()
        assertTrue(tenantVm.favouriteRoomIds.value.contains(room.roomId))

        var enquirySent = false
        tenantVm.sendEnquiry(room, "Ramesh", "+919123456789", "Can I visit at 5 PM?") { enquirySent = true }
        advanceUntilIdle()
        assertTrue(enquirySent)
        assertEquals(1, (owner1Vm.ownerEnquiriesState.value as UiState.Success).data.size)
        assertTrue((owner1Vm.notificationsState.value as UiState.Success).data.any {
            it.typeEnum == NotificationType.ENQUIRY
        })

        // Tenant submits report -> Admin deletes fake listing & resolves report
        var reportSubmitted = false
        tenantVm.submitReport(room, "Ramesh", "Fake listing", "Wrong address") { reportSubmitted = true }
        advanceUntilIdle()
        assertTrue(reportSubmitted)

        val report = (adminVm.adminAllReportsState.value as UiState.Success).data.first()
        adminVm.adminHandleReport(
            report = report,
            status = ReportStatus.RESOLVED,
            actionNote = "Removed fake listing",
            blockRoom = false,
            deleteRoom = true
        )
        advanceUntilIdle()

        assertTrue(backend.rooms.value.isEmpty())
        assertEquals(ReportStatus.RESOLVED, backend.reports.value.first().statusEnum)

        // Admin blocks fake user
        backend.users.value = listOf(
            UserProfile(id = "spam_user", userId = "spam_user", name = "Spammer", accountStatus = AccountStatus.ACTIVE.name)
        )
        advanceUntilIdle()
        adminVm.adminToggleUserBlock(backend.users.value.first())
        advanceUntilIdle()
        assertEquals(AccountStatus.BLOCKED, backend.users.value.first().statusEnum)
    }

    @Test
    fun oversizedPhotos_rejectedGracefullyBeforeFirestoreWrite() = runTest(testDispatcher) {
        val backend = InMemoryMancherialBackend()
        val storage = FakePhotoStorage()
        val ownerVm = MainViewModel(backend.asUser("owner_1"), storage, "owner_1", false)
        attachCoreCollectors(ownerVm)
        advanceUntilIdle()

        val hugeChunk = "data:image/jpeg;base64," + "A".repeat(450_000)
        var submitted = false
        ownerVm.submitRoomWithPhotos(
            existingRoomId = null,
            existingImageUrls = listOf(hugeChunk, hugeChunk),
            newPhotoUris = emptyList(),
            ownerName = "Owner",
            ownerPhone = "+919876543210",
            title = "Oversized Test Room",
            roomType = "1BHK",
            locality = "R.P. Road",
            address = "Main Road, Mancherial",
            tenantPreference = "Family",
            monthlyRent = 4500L,
            advanceAmount = 9000L,
            depositRefundable = true,
            maintenance = 0L,
            electricityCharges = "Meter",
            waterFacility = "24x7",
            roomSize = "500 sq.ft",
            bedrooms = 1L,
            bathrooms = 1L,
            furnishing = "Unfurnished",
            parking = "Bike",
            facilities = emptyList(),
            description = "Test",
            latitude = 18.87,
            longitude = 79.44,
            availableFrom = "Immediate",
            availabilityStatus = RoomAvailability.AVAILABLE
        ) { submitted = true }
        advanceUntilIdle()

        assertFalse(submitted)
        assertTrue(ownerVm.snackbarMessage.value?.contains("too large") == true)
        assertTrue(backend.rooms.value.isEmpty())
    }

    @Test
    fun decodeRoomImageModel_decodesDataUriAndPreservesUrls() {
        val sampleBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4, 5)
        val b64 = Base64.getEncoder().encodeToString(sampleBytes)
        val dataUri = "data:image/jpeg;base64,$b64"

        val decoded = decodeRoomImageModel(dataUri)
        assertTrue(decoded is ByteArray)
        assertTrue(sampleBytes.contentEquals(decoded as ByteArray))

        val httpsUrl = "https://example.com/room.jpg"
        assertEquals(httpsUrl, decodeRoomImageModel(httpsUrl))
    }

    @Test
    fun adminUpdateHeroBanner_andDefaultAccLocality_workAsExpected() = runTest(testDispatcher) {
        assertTrue(DEFAULT_LOCALITIES.contains("Mancherial"))
        assertTrue(DEFAULT_LOCALITIES.contains("ACC"))
        val accCoords = coordsForLocality("ACC")
        assertTrue(accCoords.first > 18.0 && accCoords.second > 79.0)

        val backend = InMemoryMancherialBackend()
        val storage = FakePhotoStorage()
        val adminVm = MainViewModel(backend.asUser("admin_1"), storage, "admin_1", true)
        backgroundScope.launch { adminVm.appSettings.collect {} }
        attachCoreCollectors(adminVm)
        advanceUntilIdle()

        adminVm.adminApplyHeroBannerEncoded("data:image/jpeg;base64,hero_banner_sample")
        advanceUntilIdle()
        assertEquals("data:image/jpeg;base64,hero_banner_sample", backend.settings.value.heroBannerImage)

        adminVm.adminUpdateHeroBanner(null)
        advanceUntilIdle()
        assertEquals("", backend.settings.value.heroBannerImage)
    }

    private class FakePhotoStorage : PhotoStorageDataSource {
        override suspend fun uploadRoomPhotos(
            ownerId: String,
            roomId: String,
            imageUris: List<Uri>,
            onProgress: (Float) -> Unit
        ): Result<List<String>> {
            val urls = imageUris.take(10).mapIndexed { index, _ ->
                onProgress((index + 1).toFloat() / imageUris.size.coerceAtLeast(1))
                "https://firebasestorage.example/rooms/$ownerId/$roomId/img_$index.jpg"
            }
            return Result.success(urls)
        }
    }

    private class InMemoryMancherialBackend {
        val rooms = MutableStateFlow<List<RoomListing>>(emptyList())
        val users = MutableStateFlow<List<UserProfile>>(emptyList())
        val favourites = MutableStateFlow<List<FavouriteItem>>(emptyList())
        val enquiries = MutableStateFlow<List<EnquiryItem>>(emptyList())
        val reports = MutableStateFlow<List<ReportItem>>(emptyList())
        val notifications = MutableStateFlow<List<AppNotification>>(emptyList())
        val adminIds = MutableStateFlow<Set<String>>(emptySet())
        val settings = MutableStateFlow(AppSettings())
        private val seq = AtomicInteger(1)

        fun seedApprovedRoom(room: RoomListing) {
            rooms.value = rooms.value + room
        }

        fun asUser(uid: String): RoomDataSource = object : RoomDataSource {
            override fun newRoomId(): String = "room_${seq.getAndIncrement()}"

            override fun observeIsAdminRecord(userId: String): Flow<Boolean> =
                adminIds.map { it.contains(userId) }

            override fun observeUserProfile(userId: String): Flow<UserProfile?> =
                users.map { list -> list.firstOrNull { it.userId == userId } }

            override fun observeApprovedRooms(): Flow<List<RoomListing>> =
                rooms.map { list -> list.filter { it.approvalEnum == RoomApproval.APPROVED } }

            override fun observeOwnerRooms(ownerId: String): Flow<List<RoomListing>> =
                rooms.map { list -> list.filter { it.ownerId == ownerId } }

            override fun observeAllRoomsForAdmin(): Flow<List<RoomListing>> = rooms
            override fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = users

            override fun observeUserFavourites(userId: String): Flow<List<FavouriteItem>> =
                favourites.map { list -> list.filter { it.userId == userId } }

            override fun observeUserEnquiries(userId: String): Flow<List<EnquiryItem>> =
                enquiries.map { list -> list.filter { it.userId == userId } }

            override fun observeOwnerEnquiries(ownerId: String): Flow<List<EnquiryItem>> =
                enquiries.map { list -> list.filter { it.ownerId == ownerId } }

            override fun observeUserNotifications(userId: String): Flow<List<AppNotification>> =
                notifications.map { list -> list.filter { it.userId == userId || it.userId == "ALL" } }

            override fun observeAllReportsForAdmin(): Flow<List<ReportItem>> = reports
            override fun observeAppSettings(): Flow<AppSettings> = settings

            override suspend fun saveUserRegistration(
                name: String,
                phone: String,
                role: UserRole,
                preferredLanguage: AppLanguage
            ): Result<Unit> {
                val safeRole = if (role == UserRole.OWNER) UserRole.OWNER else UserRole.USER
                val existing = users.value.firstOrNull { it.userId == uid }
                val updated = existing?.copy(
                    name = name,
                    phone = phone,
                    role = safeRole.name,
                    preferredLanguage = preferredLanguage.code
                ) ?: UserProfile(
                    id = uid,
                    userId = uid,
                    name = name,
                    phone = phone,
                    role = safeRole.name,
                    preferredLanguage = preferredLanguage.code,
                    accountStatus = AccountStatus.ACTIVE.name
                )
                users.value = users.value.filterNot { it.userId == uid } + updated
                return Result.success(Unit)
            }

            override suspend fun updateLanguagePreference(language: AppLanguage): Result<Unit> {
                users.value = users.value.map {
                    if (it.userId == uid) it.copy(preferredLanguage = language.code) else it
                }
                return Result.success(Unit)
            }

            override suspend fun submitOrUpdateRoom(
                roomId: String,
                isEdit: Boolean,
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
                images: List<String>,
                latitude: Double,
                longitude: Double,
                availableFrom: String,
                availabilityStatus: RoomAvailability,
                isAdminEditor: Boolean
            ): Result<Unit> {
                val listing = RoomListing(
                    roomId = roomId,
                    ownerId = uid,
                    ownerName = ownerName,
                    ownerPhone = ownerPhone,
                    ownerVerified = false,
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
                    images = images.take(10),
                    latitude = latitude,
                    longitude = longitude,
                    availableFrom = availableFrom,
                    availabilityStatus = availabilityStatus.name,
                    approvalStatus = if (isAdminEditor) RoomApproval.APPROVED.name else RoomApproval.PENDING.name
                )
                rooms.value = rooms.value.filterNot { it.roomId == roomId } + listing
                return Result.success(Unit)
            }

            override suspend fun toggleRoomAvailability(roomId: String, newStatus: RoomAvailability): Result<Unit> {
                rooms.value = rooms.value.map {
                    if (it.roomId == roomId) it.copy(availabilityStatus = newStatus.name) else it
                }
                return Result.success(Unit)
            }

            override suspend fun deleteRoom(roomId: String): Result<Unit> {
                rooms.value = rooms.value.filterNot { it.roomId == roomId }
                return Result.success(Unit)
            }

            override suspend fun incrementRoomViewCount(roomId: String): Result<Unit> {
                rooms.value = rooms.value.map {
                    if (it.roomId == roomId) it.copy(viewCount = it.viewCount + 1) else it
                }
                return Result.success(Unit)
            }

            override suspend fun toggleFavourite(roomId: String, currentlyFavourite: Boolean): Result<Unit> {
                val favId = "${uid}_${roomId}"
                favourites.value = if (currentlyFavourite) {
                    favourites.value.filterNot { it.favouriteId == favId }
                } else {
                    favourites.value + FavouriteItem(favouriteId = favId, userId = uid, roomId = roomId)
                }
                return Result.success(Unit)
            }

            override suspend fun sendEnquiry(
                room: RoomListing,
                senderName: String,
                senderPhone: String,
                message: String
            ): Result<Unit> {
                val id = "enq_${seq.getAndIncrement()}"
                enquiries.value = enquiries.value + EnquiryItem(
                    enquiryId = id,
                    userId = uid,
                    userName = senderName,
                    userPhone = senderPhone,
                    ownerId = room.ownerId,
                    roomId = room.roomId,
                    roomTitle = room.title,
                    message = message,
                    status = EnquiryStatus.NEW.name
                )
                notifications.value = notifications.value + AppNotification(
                    notificationId = "notif_${seq.getAndIncrement()}",
                    userId = room.ownerId,
                    title = "New Room Enquiry",
                    message = message,
                    type = NotificationType.ENQUIRY.name,
                    roomId = room.roomId
                )
                return Result.success(Unit)
            }

            override suspend fun updateEnquiryStatus(enquiryId: String, status: EnquiryStatus): Result<Unit> {
                enquiries.value = enquiries.value.map {
                    if (it.enquiryId == enquiryId) it.copy(status = status.name) else it
                }
                return Result.success(Unit)
            }

            override suspend fun submitReport(
                room: RoomListing,
                reporterName: String,
                reason: String,
                details: String
            ): Result<Unit> {
                reports.value = reports.value + ReportItem(
                    reportId = "rep_${seq.getAndIncrement()}",
                    userId = uid,
                    reporterName = reporterName,
                    roomId = room.roomId,
                    roomTitle = room.title,
                    reason = reason,
                    details = details,
                    status = ReportStatus.OPEN.name
                )
                return Result.success(Unit)
            }

            override suspend fun markNotificationRead(notificationId: String): Result<Unit> {
                notifications.value = notifications.value.map {
                    if (it.notificationId == notificationId) it.copy(readStatus = true) else it
                }
                return Result.success(Unit)
            }

            override suspend fun adminUpdateRoom(
                room: RoomListing,
                approvalStatus: RoomApproval?,
                availabilityStatus: RoomAvailability?,
                featured: Boolean?,
                ownerVerified: Boolean?
            ): Result<Unit> {
                rooms.value = rooms.value.map { existing ->
                    if (existing.roomId == room.roomId) {
                        existing.copy(
                            approvalStatus = approvalStatus?.name ?: existing.approvalStatus,
                            availabilityStatus = availabilityStatus?.name ?: existing.availabilityStatus,
                            featured = featured ?: existing.featured,
                            ownerVerified = ownerVerified ?: existing.ownerVerified
                        )
                    } else existing
                }
                if (approvalStatus == RoomApproval.APPROVED || approvalStatus == RoomApproval.REJECTED) {
                    notifications.value = notifications.value + AppNotification(
                        notificationId = "notif_${seq.getAndIncrement()}",
                        userId = room.ownerId,
                        title = if (approvalStatus == RoomApproval.APPROVED) "Room Approved!" else "Room Rejected",
                        message = room.title,
                        type = if (approvalStatus == RoomApproval.APPROVED) NotificationType.APPROVAL.name else NotificationType.REJECTION.name,
                        roomId = room.roomId
                    )
                }
                return Result.success(Unit)
            }

            override suspend fun adminSetUserAccountStatus(userId: String, status: AccountStatus): Result<Unit> {
                users.value = users.value.map {
                    if (it.userId == userId) it.copy(accountStatus = status.name) else it
                }
                return Result.success(Unit)
            }

            override suspend fun adminDeleteUser(userId: String): Result<Unit> {
                users.value = users.value.filterNot { it.userId == userId }
                return Result.success(Unit)
            }

            override suspend fun adminHandleReport(
                report: ReportItem,
                newStatus: ReportStatus,
                actionNote: String,
                blockReportedRoom: Boolean,
                deleteReportedRoom: Boolean
            ): Result<Unit> {
                reports.value = reports.value.map {
                    if (it.reportId == report.reportId) it.copy(status = newStatus.name, adminAction = actionNote) else it
                }
                if (deleteReportedRoom) {
                    rooms.value = rooms.value.filterNot { it.roomId == report.roomId }
                } else if (blockReportedRoom) {
                    rooms.value = rooms.value.map {
                        if (it.roomId == report.roomId) it.copy(approvalStatus = RoomApproval.BLOCKED.name) else it
                    }
                }
                return Result.success(Unit)
            }

            override suspend fun adminUpdateSettings(settings: AppSettings): Result<Unit> {
                this@InMemoryMancherialBackend.settings.value = settings
                return Result.success(Unit)
            }

            override suspend fun adminSendBroadcastNotification(title: String, message: String): Result<Unit> {
                notifications.value = notifications.value + AppNotification(
                    notificationId = "notif_${seq.getAndIncrement()}",
                    userId = "ALL",
                    title = title,
                    message = message,
                    type = NotificationType.ANNOUNCEMENT.name
                )
                return Result.success(Unit)
            }
        }
    }
}
