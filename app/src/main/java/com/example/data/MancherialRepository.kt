package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AccountStatus
import com.example.model.AdminSecurityConfig
import com.example.model.AppLanguage
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.EnquiryItem
import com.example.model.EnquiryStatus
import com.example.model.FavouriteItem
import com.example.model.NotificationType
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MancherialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : RoomDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    override fun newRoomId(): String = "room_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    // --- REALTIME STREAMS ---

    override fun observeIsAdminRecord(userId: String): Flow<Boolean> =
        db.collection("admins").document(userId)
            .snapshots()
            .map { it.exists() }
            .catch { emit(false) }

    override fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emit(null)
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(unwrapped, OperationType.GET, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    override fun observeApprovedRooms(): Flow<List<RoomListing>> =
        db.collection("rooms")
            .whereEqualTo("approvalStatus", RoomApproval.APPROVED.name)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "rooms")
                throw error
            }

    override fun observeOwnerRooms(ownerId: String): Flow<List<RoomListing>> =
        db.collection("rooms")
            .whereEqualTo("ownerId", ownerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == ownerId) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "rooms")
                }
                throw error
            }

    override fun observeAllRoomsForAdmin(): Flow<List<RoomListing>> =
        db.collection("rooms")
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "rooms")
                throw error
            }

    override fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "users")
                throw error
            }

    override fun observeUserFavourites(userId: String): Flow<List<FavouriteItem>> =
        db.collection("favourites")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FavouriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "favourites")
                }
                throw error
            }

    override fun observeUserEnquiries(userId: String): Flow<List<EnquiryItem>> =
        db.collection("enquiries")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(EnquiryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "enquiries")
                }
                throw error
            }

    override fun observeOwnerEnquiries(ownerId: String): Flow<List<EnquiryItem>> =
        db.collection("enquiries")
            .whereEqualTo("ownerId", ownerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(EnquiryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == ownerId) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "enquiries")
                }
                throw error
            }

    override fun observeUserNotifications(userId: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereIn("userId", listOf(userId, "ALL"))
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "notifications")
                }
                throw error
            }

    override fun observeAllReportsForAdmin(): Flow<List<ReportItem>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "reports")
                throw error
            }

    override fun observeUserPayments(userId: String): Flow<List<PaymentRequest>> =
        db.collection("payments")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "payments")
                }
                throw error
            }

    override fun observeAllPaymentsForAdmin(): Flow<List<PaymentRequest>> =
        db.collection("payments")
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "payments")
                throw error
            }

    override fun observeAdminSecurityConfig(): Flow<AdminSecurityConfig> =
        db.collection("adminSecurity").document("config")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(AdminSecurityConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AdminSecurityConfig()
                } else {
                    AdminSecurityConfig()
                }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.GET, "adminSecurity/config")
                throw error
            }

    override fun observeAppSettings(): Flow<AppSettings> =
        db.collection("settings").document("app_config")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppSettings()
                } else {
                    AppSettings()
                }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.GET, "settings/app_config")
                throw error
            }

    // --- USER PROFILE & AUTH ACTIONS ---

    override suspend fun saveUserRegistration(
        name: String,
        phone: String,
        role: UserRole,
        preferredLanguage: AppLanguage
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
            val uid = user.uid
            docPath = "users/$uid"
            val trimmedName = name.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Name is required" }
            val trimmedPhone = phone.trim().take(20)
            val isAdminAccount = AuthManager.isBootstrappedAdmin(user)
            val safeRole = when {
                isAdminAccount && role == UserRole.ADMIN -> UserRole.ADMIN
                role == UserRole.OWNER -> UserRole.OWNER
                else -> UserRole.USER
            }

            val existingDoc = db.collection("users").document(uid).get().await()
            if (existingDoc.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "name" to trimmedName,
                    "phone" to trimmedPhone,
                    "preferredLanguage" to preferredLanguage.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingDoc.getString("role") != UserRole.ADMIN.name || isAdminAccount) {
                    updates["role"] = safeRole.name
                }
                db.collection("users").document(uid).update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to trimmedName,
                    "phone" to trimmedPhone,
                    "email" to (user.email ?: "").take(120),
                    "role" to (if (isAdminAccount) UserRole.ADMIN.name else safeRole.name),
                    "preferredLanguage" to preferredLanguage.code,
                    "accountStatus" to AccountStatus.ACTIVE.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users").document(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateLanguagePreference(language: AppLanguage): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "preferredLanguage" to language.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- OWNER ROOM MANAGEMENT ---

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
        val docPath = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanAddress = address.trim()
            val cleanPhone = ownerPhone.trim()
            val cleanOwnerName = ownerName.trim()
            require(cleanTitle.length in 3..120) { "Title must be 3 to 120 characters" }
            require(cleanAddress.length in 5..300) { "Address must be 5 to 300 characters" }
            require(cleanPhone.length in 5..20) { "Valid owner phone number is required" }
            require(cleanOwnerName.isNotEmpty()) { "Owner name is required" }
            require(monthlyRent in 500L..500000L) { "Monthly rent must be between ₹500 and ₹5,00,000" }
            require(advanceAmount in 0L..2000000L) { "Advance must be ₹0 to ₹20,00,000" }

            if (isEdit) {
                val updateMap = mutableMapOf<String, Any>(
                    "ownerName" to cleanOwnerName.take(80),
                    "ownerPhone" to cleanPhone,
                    "title" to cleanTitle,
                    "roomType" to roomType.take(60),
                    "locality" to locality.take(80),
                    "address" to cleanAddress,
                    "tenantPreference" to tenantPreference.take(60),
                    "monthlyRent" to monthlyRent,
                    "advanceAmount" to advanceAmount,
                    "depositRefundable" to depositRefundable,
                    "maintenance" to maintenance.coerceIn(0L, 100000L),
                    "electricityCharges" to electricityCharges.trim().take(100),
                    "waterFacility" to waterFacility.trim().take(100),
                    "roomSize" to roomSize.trim().take(60),
                    "bedrooms" to bedrooms.coerceIn(0L, 20L),
                    "bathrooms" to bathrooms.coerceIn(0L, 20L),
                    "furnishing" to furnishing.take(40),
                    "parking" to parking.take(40),
                    "facilities" to facilities.take(20),
                    "description" to description.trim().take(2000),
                    "images" to images.take(10),
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "availableFrom" to availableFrom.trim().take(40),
                    "availabilityStatus" to availabilityStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!isAdminEditor) {
                    updateMap["approvalStatus"] = RoomApproval.PENDING.name
                }
                db.collection("rooms").document(roomId).update(updateMap).await()
            } else {
                val createMap = mapOf(
                    "ownerId" to uid,
                    "ownerName" to cleanOwnerName.take(80),
                    "ownerPhone" to cleanPhone,
                    "ownerVerified" to false,
                    "title" to cleanTitle,
                    "roomType" to roomType.take(60),
                    "locality" to locality.take(80),
                    "address" to cleanAddress,
                    "tenantPreference" to tenantPreference.take(60),
                    "monthlyRent" to monthlyRent,
                    "advanceAmount" to advanceAmount,
                    "depositRefundable" to depositRefundable,
                    "maintenance" to maintenance.coerceIn(0L, 100000L),
                    "electricityCharges" to electricityCharges.trim().take(100),
                    "waterFacility" to waterFacility.trim().take(100),
                    "roomSize" to roomSize.trim().take(60),
                    "bedrooms" to bedrooms.coerceIn(0L, 20L),
                    "bathrooms" to bathrooms.coerceIn(0L, 20L),
                    "furnishing" to furnishing.take(40),
                    "parking" to parking.take(40),
                    "facilities" to facilities.take(20),
                    "description" to description.trim().take(2000),
                    "images" to images.take(10),
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "availableFrom" to availableFrom.trim().take(40),
                    "availabilityStatus" to availabilityStatus.name,
                    "approvalStatus" to if (isAdminEditor) RoomApproval.APPROVED.name else RoomApproval.PENDING.name,
                    "featured" to false,
                    "viewCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("rooms").document(roomId).set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleRoomAvailability(roomId: String, newStatus: RoomAvailability): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "availabilityStatus" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteRoom(roomId: String): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun incrementRoomViewCount(roomId: String): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId).update(
                mapOf("viewCount" to FieldValue.increment(1L))
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-critical metric increment; avoid interrupting room view
            Result.success(Unit)
        }
    }

    // --- FAVOURITES, ENQUIRIES, REPORTS, NOTIFICATIONS ---

    override suspend fun toggleFavourite(roomId: String, currentlyFavourite: Boolean): Result<Unit> {
        var docPath = "favourites/unknown"
        return try {
            val uid = requireUserId()
            val favId = "${uid}_${roomId}"
            docPath = "favourites/$favId"
            val ref = db.collection("favourites").document(favId)
            if (currentlyFavourite) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "roomId" to roomId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun sendEnquiry(
        room: RoomListing,
        senderName: String,
        senderPhone: String,
        message: String
    ): Result<Unit> {
        val enquiryId = "enq_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "enquiries/$enquiryId"
        return try {
            val uid = requireUserId()
            val cleanMsg = message.trim()
            require(cleanMsg.length in 2..1000) { "Please enter a message (2-1000 characters)" }

            val enquiryPayload = mapOf(
                "userId" to uid,
                "userName" to senderName.trim().ifEmpty { "Tenant" }.take(80),
                "userPhone" to senderPhone.trim().take(20),
                "ownerId" to room.ownerId,
                "roomId" to room.roomId,
                "roomTitle" to room.title.take(120),
                "message" to cleanMsg,
                "status" to EnquiryStatus.NEW.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("enquiries").document(enquiryId).set(enquiryPayload).await()

            // Create notification for the room owner
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val notifPayload = mapOf(
                "userId" to room.ownerId,
                "title" to "New Room Enquiry",
                "message" to "${senderName.ifBlank { "A tenant" }} enquired about \"${room.title.take(60)}\": ${cleanMsg.take(120)}",
                "type" to NotificationType.ENQUIRY.name,
                "roomId" to room.roomId,
                "readStatus" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("notifications").document(notifId).set(notifPayload).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateEnquiryStatus(enquiryId: String, status: EnquiryStatus): Result<Unit> {
        val docPath = "enquiries/$enquiryId"
        return try {
            requireUserId()
            db.collection("enquiries").document(enquiryId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun submitReport(
        room: RoomListing,
        reporterName: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "reports/$reportId"
        return try {
            val uid = requireUserId()
            require(reason.trim().length >= 2) { "Select a report reason" }
            val payload = mapOf(
                "userId" to uid,
                "reporterName" to reporterName.trim().ifEmpty { "User" }.take(80),
                "roomId" to room.roomId,
                "roomTitle" to room.title.take(120),
                "reason" to reason.trim().take(120),
                "details" to details.trim().take(1000),
                "status" to ReportStatus.OPEN.name,
                "adminAction" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("reports").document(reportId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val docPath = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update("readStatus", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- ADMIN ACTIONS ---

    override suspend fun adminUpdateRoom(
        room: RoomListing,
        approvalStatus: RoomApproval?,
        availabilityStatus: RoomAvailability?,
        featured: Boolean?,
        ownerVerified: Boolean?
    ): Result<Unit> {
        val docPath = "rooms/${room.roomId}"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            approvalStatus?.let { updates["approvalStatus"] = it.name }
            availabilityStatus?.let { updates["availabilityStatus"] = it.name }
            featured?.let { updates["featured"] = it }
            ownerVerified?.let { updates["ownerVerified"] = it }
            db.collection("rooms").document(room.roomId).update(updates).await()

            // Notify owner on approval or rejection
            if (approvalStatus == RoomApproval.APPROVED || approvalStatus == RoomApproval.REJECTED || approvalStatus == RoomApproval.BLOCKED) {
                val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val (type, title, msg) = when (approvalStatus) {
                    RoomApproval.APPROVED -> Triple(
                        NotificationType.APPROVAL.name,
                        "Room Approved & Live!",
                        "Your listing \"${room.title}\" in ${room.locality} is now live for tenants in Mancherial."
                    )
                    RoomApproval.REJECTED -> Triple(
                        NotificationType.REJECTION.name,
                        "Room Listing Needs Changes",
                        "Your listing \"${room.title}\" was rejected by Admin. Please review details and resubmit."
                    )
                    else -> Triple(
                        NotificationType.REJECTION.name,
                        "Room Listing Blocked",
                        "Your listing \"${room.title}\" was blocked due to policy/report review."
                    )
                }
                db.collection("notifications").document(notifId).set(
                    mapOf(
                        "userId" to room.ownerId,
                        "title" to title,
                        "message" to msg,
                        "type" to type,
                        "roomId" to room.roomId,
                        "readStatus" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun adminSetUserAccountStatus(userId: String, status: AccountStatus): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            requireUserId()
            db.collection("users").document(userId).update(
                mapOf(
                    "accountStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun adminDeleteUser(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val currentUid = requireUserId()
            require(userId != currentUid) { "Cannot delete your own admin account" }
            db.collection("users").document(userId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun adminHandleReport(
        report: ReportItem,
        newStatus: ReportStatus,
        actionNote: String,
        blockReportedRoom: Boolean,
        deleteReportedRoom: Boolean
    ): Result<Unit> {
        val docPath = "reports/${report.reportId}"
        return try {
            requireUserId()
            db.collection("reports").document(report.reportId).update(
                mapOf(
                    "status" to newStatus.name,
                    "adminAction" to actionNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (deleteReportedRoom) {
                db.collection("rooms").document(report.roomId).delete().await()
            } else if (blockReportedRoom) {
                db.collection("rooms").document(report.roomId).update(
                    mapOf(
                        "approvalStatus" to RoomApproval.BLOCKED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun submitPaymentRequest(
        userProfile: UserProfile,
        purpose: PaidScope,
        amountInr: Long,
        upiReference: String,
        note: String
    ): Result<Unit> {
        val paymentId = "pay_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "payments/$paymentId"
        return try {
            val uid = requireUserId()
            val cleanRef = upiReference.trim()
            require(cleanRef.length in 4..60) { "Enter valid UPI Transaction ID / UTR (min 4 chars)" }
            val safeAmount = amountInr.coerceIn(1L, 100000L)
            val payload = mapOf(
                "userId" to uid,
                "userName" to userProfile.name.trim().ifEmpty { "User" }.take(80),
                "userPhone" to userProfile.phone.trim().take(20),
                "userEmail" to userProfile.email.trim().take(120),
                "purpose" to purpose.name,
                "amountInr" to safeAmount,
                "upiReference" to cleanRef,
                "note" to note.trim().take(300),
                "status" to PaymentStatus.PENDING.name,
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("payments").document(paymentId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun adminHandlePayment(
        payment: PaymentRequest,
        newStatus: PaymentStatus,
        adminNote: String
    ): Result<Unit> {
        val docPath = "payments/${payment.paymentId}"
        return try {
            requireUserId()
            val cleanNote = adminNote.trim().take(300)
            db.collection("payments").document(payment.paymentId).update(
                mapOf(
                    "status" to newStatus.name,
                    "adminNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (newStatus == PaymentStatus.APPROVED) {
                val passField = when (payment.purposeEnum) {
                    PaidScope.OWNER_LISTING -> "ownerPassActive"
                    PaidScope.USER_ACCESS -> "userPassActive"
                    PaidScope.SEARCH_ROOMS -> "searchRoomsPassActive"
                }
                db.collection("users").document(payment.userId).update(
                    mapOf(
                        passField to true,
                        "paidPlanAmountInr" to payment.amountInr.coerceIn(0L, 100000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val title = if (newStatus == PaymentStatus.APPROVED) {
                "Paid Pass Activated (₹${payment.amountInr})"
            } else {
                "Payment Verification Update"
            }
            val msg = if (newStatus == PaymentStatus.APPROVED) {
                "Your payment (${payment.upiReference}) was verified by Admin. Paid access is now active!"
            } else {
                "Your payment (${payment.upiReference}) could not be verified. ${cleanNote.ifBlank { "Please contact Admin Support." }}"
            }
            db.collection("notifications").document(notifId).set(
                mapOf(
                    "userId" to payment.userId,
                    "title" to title,
                    "message" to msg.take(600),
                    "type" to NotificationType.PAYMENT.name,
                    "readStatus" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun adminSetUserPaidAccess(
        userId: String,
        active: Boolean,
        amountInr: Long
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            requireUserId()
            db.collection("users").document(userId).update(
                mapOf(
                    "paidAccessActive" to active,
                    "ownerPassActive" to active,
                    "userPassActive" to active,
                    "searchRoomsPassActive" to active,
                    "paidPlanAmountInr" to if (active) amountInr.coerceIn(0L, 100000L) else 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun adminUpdateSettings(settings: AppSettings): Result<Unit> {
        val docPath = "settings/app_config"
        return try {
            requireUserId()
            val payload = mapOf(
                "appName" to settings.appName.trim().ifEmpty { "Mancherial To-Let" }.take(60),
                "appNotice" to settings.appNotice.trim().take(500),
                "heroBannerImage" to settings.heroBannerImage.take(400_000),
                "localities" to settings.localities.take(50),
                "roomCategories" to settings.roomCategories.take(30),
                "promoBanners" to settings.promoBanners.take(20),
                "maintenanceMode" to settings.maintenanceMode,
                "supportPhone" to settings.supportPhone.trim().take(20),
                "supportEmail" to settings.supportEmail.trim().take(120),
                "paidModeEnabled" to settings.paidModeEnabled,
                "paidFeeAmountInr" to settings.paidFeeAmountInr.coerceIn(1L, 100000L),
                "paidScope" to settings.paidScopeEnum.name,
                "ownerPaidEnabled" to settings.ownerPaidEnabled,
                "ownerPaidAmountInr" to settings.ownerPaidAmountInr.coerceIn(1L, 100000L),
                "userPaidEnabled" to settings.userPaidEnabled,
                "userPaidAmountInr" to settings.userPaidAmountInr.coerceIn(1L, 100000L),
                "paymentUpiId" to settings.paymentUpiId.trim().take(100),
                "paymentNote" to settings.paymentNote.trim().take(300),
                "searchLimitEnabled" to settings.searchLimitEnabled,
                "freeSearchRoomLimit" to settings.freeSearchRoomLimit.coerceIn(1L, 500L),
                "searchPaidUnlockEnabled" to settings.searchPaidUnlockEnabled,
                "searchPaidAmountInr" to settings.searchPaidAmountInr.coerceIn(1L, 100000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("settings").document("app_config").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun adminUpdateSecurityConfig(config: AdminSecurityConfig): Result<Unit> {
        val docPath = "adminSecurity/config"
        return try {
            requireUserId()
            val payload = mapOf(
                "pinEnabled" to config.pinEnabled,
                "pinHash" to config.pinHash.take(128),
                "pinSalt" to config.pinSalt.take(64),
                "requireGoogleReauthOnAdmin" to config.requireGoogleReauthOnAdmin,
                "autoLockOnExit" to config.autoLockOnExit,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("adminSecurity").document("config").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun adminSendBroadcastNotification(title: String, message: String): Result<Unit> {
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "notifications/$notifId"
        return try {
            requireUserId()
            require(title.trim().isNotEmpty() && message.trim().isNotEmpty()) {
                "Title and message are required"
            }
            db.collection("notifications").document(notifId).set(
                mapOf(
                    "userId" to "ALL",
                    "title" to title.trim().take(120),
                    "message" to message.trim().take(600),
                    "type" to NotificationType.ANNOUNCEMENT.name,
                    "readStatus" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
