package com.example.data

import android.net.Uri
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
import com.example.model.RoomListing
import com.example.model.UserProfile
import com.example.model.UserRole
import kotlinx.coroutines.flow.Flow

interface PhotoStorageDataSource {
    suspend fun uploadRoomPhotos(
        ownerId: String,
        roomId: String,
        imageUris: List<Uri>,
        onProgress: (Float) -> Unit
    ): Result<List<String>>
}

interface RoomDataSource {
    fun newRoomId(): String
    fun observeIsAdminRecord(userId: String): Flow<Boolean>
    fun observeUserProfile(userId: String): Flow<UserProfile?>
    fun observeApprovedRooms(): Flow<List<RoomListing>>
    fun observeOwnerRooms(ownerId: String): Flow<List<RoomListing>>
    fun observeAllRoomsForAdmin(): Flow<List<RoomListing>>
    fun observeAllUsersForAdmin(): Flow<List<UserProfile>>
    fun observeUserFavourites(userId: String): Flow<List<FavouriteItem>>
    fun observeUserEnquiries(userId: String): Flow<List<EnquiryItem>>
    fun observeOwnerEnquiries(ownerId: String): Flow<List<EnquiryItem>>
    fun observeUserNotifications(userId: String): Flow<List<AppNotification>>
    fun observeAllReportsForAdmin(): Flow<List<ReportItem>>
    fun observeUserPayments(userId: String): Flow<List<PaymentRequest>>
    fun observeAllPaymentsForAdmin(): Flow<List<PaymentRequest>>
    fun observeAdminSecurityConfig(): Flow<AdminSecurityConfig>
    fun observeAppSettings(): Flow<AppSettings>

    suspend fun saveUserRegistration(
        name: String,
        phone: String,
        role: UserRole,
        preferredLanguage: AppLanguage
    ): Result<Unit>

    suspend fun updateLanguagePreference(language: AppLanguage): Result<Unit>

    suspend fun submitOrUpdateRoom(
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
        isAdminEditor: Boolean = false
    ): Result<Unit>

    suspend fun toggleRoomAvailability(roomId: String, newStatus: RoomAvailability): Result<Unit>
    suspend fun deleteRoom(roomId: String): Result<Unit>
    suspend fun incrementRoomViewCount(roomId: String): Result<Unit>
    suspend fun toggleFavourite(roomId: String, currentlyFavourite: Boolean): Result<Unit>
    suspend fun sendEnquiry(room: RoomListing, senderName: String, senderPhone: String, message: String): Result<Unit>
    suspend fun updateEnquiryStatus(enquiryId: String, status: EnquiryStatus): Result<Unit>
    suspend fun submitReport(room: RoomListing, reporterName: String, reason: String, details: String): Result<Unit>
    suspend fun markNotificationRead(notificationId: String): Result<Unit>

    suspend fun adminUpdateRoom(
        room: RoomListing,
        approvalStatus: RoomApproval? = null,
        availabilityStatus: RoomAvailability? = null,
        featured: Boolean? = null,
        ownerVerified: Boolean? = null
    ): Result<Unit>

    suspend fun adminSetUserAccountStatus(userId: String, status: AccountStatus): Result<Unit>
    suspend fun adminDeleteUser(userId: String): Result<Unit>
    suspend fun adminHandleReport(
        report: ReportItem,
        newStatus: ReportStatus,
        actionNote: String,
        blockReportedRoom: Boolean,
        deleteReportedRoom: Boolean = false
    ): Result<Unit>

    suspend fun submitPaymentRequest(
        userProfile: UserProfile,
        purpose: PaidScope,
        amountInr: Long,
        upiReference: String,
        note: String
    ): Result<Unit>

    suspend fun adminHandlePayment(
        payment: PaymentRequest,
        newStatus: PaymentStatus,
        adminNote: String
    ): Result<Unit>

    suspend fun adminSetUserPaidAccess(
        userId: String,
        active: Boolean,
        amountInr: Long
    ): Result<Unit>

    suspend fun adminUpdateSettings(settings: AppSettings): Result<Unit>
    suspend fun adminUpdateSecurityConfig(config: AdminSecurityConfig): Result<Unit>
    suspend fun adminSendBroadcastNotification(title: String, message: String): Result<Unit>
}
