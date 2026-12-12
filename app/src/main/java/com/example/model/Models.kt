package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String, val label: String) {
    BOTH("BOTH", "EN + తెలుగు"),
    EN("EN", "English"),
    TE("TE", "తెలుగు");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code == raw } ?: BOTH
    }
}

enum class UserRole {
    USER, OWNER, ADMIN;

    companion object {
        fun fromString(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

enum class AccountStatus {
    ACTIVE, BLOCKED;

    companion object {
        fun fromString(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class RoomAvailability {
    AVAILABLE, BOOKED;

    companion object {
        fun fromString(raw: String?): RoomAvailability =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class RoomApproval {
    PENDING, APPROVED, REJECTED, BLOCKED;

    companion object {
        fun fromString(raw: String?): RoomApproval =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class EnquiryStatus {
    NEW, CONTACTED, CLOSED;

    companion object {
        fun fromString(raw: String?): EnquiryStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class ReportStatus {
    OPEN, RESOLVED, DISMISSED;

    companion object {
        fun fromString(raw: String?): ReportStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class NotificationType {
    APPROVAL, REJECTION, ENQUIRY, BOOKED, NEW_LISTING, ANNOUNCEMENT, PAYMENT;

    companion object {
        fun fromString(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: ANNOUNCEMENT
    }
}

enum class PaymentStatus {
    PENDING, APPROVED, REJECTED;

    companion object {
        fun fromString(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaidScope(val labelEn: String, val labelTe: String) {
    OWNER_LISTING("Owner Room Post Fee", "గది పోస్ట్ ఫీజు"),
    SEARCH_ROOMS("More Search Rooms Pass", "మరిన్ని గదులు చూసే పాస్"),
    USER_ACCESS("Full Contact & Search Pass", "యూజర్ పూర్తి యాక్సెస్ పాస్");

    companion object {
        fun fromString(raw: String?): PaidScope =
            entries.firstOrNull { it.name == raw } ?: OWNER_LISTING
    }
}

enum class RoomSortOption(val labelEn: String, val labelTe: String) {
    NEWEST("Newest First", "కొత్తవి ముందు"),
    RENT_LOW_TO_HIGH("Rent: Low to High", "తక్కువ అద్దె నుండి"),
    RENT_HIGH_TO_LOW("Rent: High to Low", "ఎక్కువ అద్దె నుండి")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val role: String = UserRole.USER.name,
    val preferredLanguage: String = AppLanguage.BOTH.code,
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val paidAccessActive: Boolean = false,
    val paidPlanAmountInr: Long = 0L,
    val ownerPassActive: Boolean = false,
    val userPassActive: Boolean = false,
    val searchRoomsPassActive: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.fromString(role)
    val statusEnum: AccountStatus get() = AccountStatus.fromString(accountStatus)
    val languageEnum: AppLanguage get() = AppLanguage.fromCode(preferredLanguage)

    fun hasPassFor(scope: PaidScope): Boolean = paidAccessActive || when (scope) {
        PaidScope.OWNER_LISTING -> ownerPassActive
        PaidScope.USER_ACCESS -> userPassActive
        PaidScope.SEARCH_ROOMS -> searchRoomsPassActive
    }
}

@Keep
@IgnoreExtraProperties
data class RoomListing(
    @DocumentId val roomId: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val ownerVerified: Boolean = false,
    val title: String = "",
    val roomType: String = "1BHK",
    val locality: String = "Mancherial",
    val address: String = "",
    val tenantPreference: String = "Any",
    val monthlyRent: Long = 0L,
    val advanceAmount: Long = 0L,
    val depositRefundable: Boolean = true,
    val maintenance: Long = 0L,
    val electricityCharges: String = "As per meter",
    val waterFacility: String = "24x7 Bore + Municipal",
    val roomSize: String = "",
    val bedrooms: Long = 1L,
    val bathrooms: Long = 1L,
    val furnishing: String = "Unfurnished",
    val parking: String = "Bike",
    val facilities: List<String> = emptyList(),
    val description: String = "",
    val images: List<String> = emptyList(),
    val latitude: Double = 18.8714,
    val longitude: Double = 79.4443,
    val availableFrom: String = "Immediate",
    val availabilityStatus: String = RoomAvailability.AVAILABLE.name,
    val approvalStatus: String = RoomApproval.PENDING.name,
    val featured: Boolean = false,
    val viewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val availabilityEnum: RoomAvailability get() = RoomAvailability.fromString(availabilityStatus)
    val approvalEnum: RoomApproval get() = RoomApproval.fromString(approvalStatus)
}

@Keep
@IgnoreExtraProperties
data class FavouriteItem(
    @DocumentId val favouriteId: String = "",
    val userId: String = "",
    val roomId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EnquiryItem(
    @DocumentId val enquiryId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val ownerId: String = "",
    val roomId: String = "",
    val roomTitle: String = "",
    val message: String = "",
    val status: String = EnquiryStatus.NEW.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: EnquiryStatus get() = EnquiryStatus.fromString(status)
}

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val reportId: String = "",
    val userId: String = "",
    val reporterName: String = "",
    val roomId: String = "",
    val roomTitle: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = ReportStatus.OPEN.name,
    val adminAction: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: ReportStatus get() = ReportStatus.fromString(status)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val notificationId: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = NotificationType.ANNOUNCEMENT.name,
    val roomId: String = "",
    val readStatus: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: NotificationType get() = NotificationType.fromString(type)
}

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "app_config",
    val appName: String = "Mancherial To-Let",
    val appNotice: String = "Direct from Owners • Zero Brokerage • Mancherial District",
    val heroBannerImage: String = "",
    val localities: List<String> = DEFAULT_LOCALITIES,
    val roomCategories: List<String> = DEFAULT_ROOM_TYPES,
    val promoBanners: List<String> = listOf(
        "Direct Owner Rooms in Mancherial • Zero Brokerage",
        "Verify property details in person before paying any advance"
    ),
    val maintenanceMode: Boolean = false,
    val supportPhone: String = "+91 90000 00000",
    val supportEmail: String = "varshinielectronics.mncl@gmail.com",
    val paidModeEnabled: Boolean = false,
    val paidFeeAmountInr: Long = 100L,
    val paidScope: String = PaidScope.OWNER_LISTING.name,
    val ownerPaidEnabled: Boolean = false,
    val ownerPaidAmountInr: Long = 200L,
    val userPaidEnabled: Boolean = false,
    val userPaidAmountInr: Long = 100L,
    val paymentUpiId: String = "",
    val paymentNote: String = "Pay via PhonePe / GPay / UPI and submit your 12-digit UTR / Transaction ID for Admin activation.",
    val searchLimitEnabled: Boolean = true,
    val freeSearchRoomLimit: Long = 5L,
    val searchPaidUnlockEnabled: Boolean = true,
    val searchPaidAmountInr: Long = 50L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val paidScopeEnum: PaidScope get() = PaidScope.fromString(paidScope)

    val isOwnerPaidRequired: Boolean
        get() = ownerPaidEnabled || (paidModeEnabled && paidScopeEnum == PaidScope.OWNER_LISTING)

    val isUserPaidRequired: Boolean
        get() = userPaidEnabled || (paidModeEnabled && paidScopeEnum == PaidScope.USER_ACCESS)

    val effectiveOwnerPaidAmount: Long
        get() = when {
            ownerPaidEnabled -> ownerPaidAmountInr
            paidModeEnabled && paidScopeEnum == PaidScope.OWNER_LISTING -> paidFeeAmountInr
            else -> ownerPaidAmountInr
        }.coerceIn(1L, 100000L)

    val effectiveUserPaidAmount: Long
        get() = when {
            userPaidEnabled -> userPaidAmountInr
            paidModeEnabled && paidScopeEnum == PaidScope.USER_ACCESS -> paidFeeAmountInr
            else -> userPaidAmountInr
        }.coerceIn(1L, 100000L)

    val effectiveSearchPaidAmount: Long
        get() = when {
            searchPaidAmountInr > 0L -> searchPaidAmountInr
            else -> paidFeeAmountInr
        }.coerceIn(1L, 100000L)

    fun feeForScope(scope: PaidScope): Long = when (scope) {
        PaidScope.OWNER_LISTING -> effectiveOwnerPaidAmount
        PaidScope.USER_ACCESS -> effectiveUserPaidAmount
        PaidScope.SEARCH_ROOMS -> effectiveSearchPaidAmount
    }
}

@Keep
@IgnoreExtraProperties
data class AdminSecurityConfig(
    @DocumentId val id: String = "config",
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val requireGoogleReauthOnAdmin: Boolean = false,
    val autoLockOnExit: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SearchLimitResult(
    val visibleRooms: List<RoomListing>,
    val totalCount: Int,
    val isLimited: Boolean,
    val lockedExtraCount: Int
)

fun applySearchRoomLimit(
    rooms: List<RoomListing>,
    settings: AppSettings,
    hasActivePaidPass: Boolean
): SearchLimitResult {
    if (!settings.searchLimitEnabled || hasActivePaidPass) {
        return SearchLimitResult(
            visibleRooms = rooms,
            totalCount = rooms.size,
            isLimited = false,
            lockedExtraCount = 0
        )
    }
    val safeLimit = settings.freeSearchRoomLimit.coerceIn(1L, 500L).toInt()
    return if (rooms.size > safeLimit) {
        SearchLimitResult(
            visibleRooms = rooms.take(safeLimit),
            totalCount = rooms.size,
            isLimited = true,
            lockedExtraCount = rooms.size - safeLimit
        )
    } else {
        SearchLimitResult(
            visibleRooms = rooms,
            totalCount = rooms.size,
            isLimited = false,
            lockedExtraCount = 0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val paymentId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val userEmail: String = "",
    val purpose: String = PaidScope.OWNER_LISTING.name,
    val amountInr: Long = 100L,
    val upiReference: String = "",
    val note: String = "",
    val status: String = PaymentStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: PaymentStatus get() = PaymentStatus.fromString(status)
    val purposeEnum: PaidScope get() = PaidScope.fromString(purpose)
}

data class RoomFilterState(
    val searchQuery: String = "",
    val locality: String = "All Areas",
    val maxRent: Long? = null,
    val minRent: Long? = null,
    val maxAdvance: Long? = null,
    val tenantPreference: String = "Any",
    val roomType: String = "All",
    val furnishing: String = "Any",
    val attachedBathroom: Boolean = false,
    val parkingAvailable: Boolean = false,
    val waterFacility: Boolean = false,
    val electricity: Boolean = false,
    val kitchen: Boolean = false,
    val lift: Boolean = false,
    val ac: Boolean = false,
    val wifi: Boolean = false,
    val immediateOnly: Boolean = false,
    val showBooked: Boolean = false,
    val sortOption: RoomSortOption = RoomSortOption.NEWEST
) {
    val activeExtraFilterCount: Int
        get() = listOf(
            minRent != null,
            maxAdvance != null,
            furnishing != "Any",
            attachedBathroom,
            parkingAvailable,
            waterFacility,
            electricity,
            kitchen,
            lift,
            ac,
            wifi,
            immediateOnly
        ).count { it }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

val DEFAULT_LOCALITIES = listOf(
    "Mancherial",
    "ACC",
    "R.P. Road",
    "Market Area",
    "Naspur",
    "CCC",
    "Hajipur",
    "Garmilla",
    "Other Areas"
)

val SUGGESTED_LOCALITY_ADDITIONS = listOf(
    "Mancherial",
    "ACC",
    "Kyathanpally",
    "Luxettipet",
    "Bellampally",
    "IB Colony"
)

val DEFAULT_ROOM_TYPES = listOf(
    "Single Room",
    "1BHK",
    "2BHK",
    "3BHK",
    "PG / Hostel",
    "Shared Room",
    "Shop / Commercial Space"
)

val TENANT_PREFERENCES = listOf(
    "Any",
    "Family",
    "Bachelors",
    "Students",
    "Working Professionals",
    "Ladies"
)

val FURNISHING_OPTIONS = listOf(
    "Unfurnished",
    "Semi-Furnished",
    "Furnished"
)

val PARKING_OPTIONS = listOf(
    "None",
    "Bike",
    "Car & Bike"
)

val FACILITY_OPTIONS = listOf(
    "Attached Bathroom",
    "Parking Available",
    "Water Facility",
    "Electricity",
    "Kitchen",
    "Lift",
    "AC",
    "Wi-Fi",
    "Balcony",
    "24x7 Security",
    "Geyser"
)

val RENT_FILTER_STEPS = listOf<Long?>(
    null, 2000L, 3000L, 5000L, 7000L, 10000L, 15000L, 20000L
)

data class LocalityCoord(val name: String, val lat: Double, val lng: Double)

val MANCHERIAL_LOCALITY_COORDS = listOf(
    LocalityCoord("Mancherial", 18.8714, 79.4443),
    LocalityCoord("ACC", 18.8825, 79.4618),
    LocalityCoord("R.P. Road", 18.8729, 79.4478),
    LocalityCoord("Market Area", 18.8705, 79.4422),
    LocalityCoord("Naspur", 18.8942, 79.4526),
    LocalityCoord("CCC", 18.8878, 79.4712),
    LocalityCoord("Hajipur", 18.8978, 79.3879),
    LocalityCoord("Garmilla", 18.8801, 79.4310),
    LocalityCoord("Ramnagar", 18.8768, 79.4392),
    LocalityCoord("Kyathanpally", 18.9196, 79.4596),
    LocalityCoord("IB Colony", 18.8746, 79.4508),
    LocalityCoord("Reddy Colony", 18.8758, 79.4465),
    LocalityCoord("High Tech City", 18.8855, 79.4415),
    LocalityCoord("Srirampur", 18.8594, 79.4932),
    LocalityCoord("Bellampally", 19.0561, 79.4926),
    LocalityCoord("Luxettipet", 18.8673, 79.2089),
    LocalityCoord("Mandamarri", 18.9822, 79.4810),
    LocalityCoord("Other Areas", 18.8714, 79.4443)
)

fun coordsForLocality(locality: String): Pair<Double, Double> {
    val clean = locality.trim()
    val found = MANCHERIAL_LOCALITY_COORDS.firstOrNull {
        it.name.equals(clean, ignoreCase = true)
    } ?: MANCHERIAL_LOCALITY_COORDS.firstOrNull {
        clean.isNotBlank() && it.name != "Other Areas" && clean.contains(it.name, ignoreCase = true)
    }
    return if (found != null) found.lat to found.lng else 18.8714 to 79.4443
}

fun isDefaultLocalityCoords(locality: String, latitude: Double, longitude: Double): Boolean {
    val locCoords = coordsForLocality(locality)
    val matchesLocalityDefault = kotlin.math.abs(latitude - locCoords.first) < 0.00025 &&
        kotlin.math.abs(longitude - locCoords.second) < 0.00025
    val matchesTownDefault = kotlin.math.abs(latitude - 18.8714) < 0.00025 &&
        kotlin.math.abs(longitude - 79.4443) < 0.00025
    return matchesLocalityDefault || matchesTownDefault
}

