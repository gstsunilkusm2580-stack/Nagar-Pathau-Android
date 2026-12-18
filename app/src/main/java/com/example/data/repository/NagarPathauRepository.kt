package com.example.data.repository

import android.content.Context
import com.example.core.geo.BarbardiyaBoundary
import com.example.core.localization.AppLanguage
import com.example.core.security.SecureDocumentStorage
import com.example.core.security.SecurityUtils
import com.example.data.local.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class NagarPathauRepository(
  private val context: Context,
  private val dao: NagarPathauDao,
  private val sessionStore: SessionDataStore,
) {
  val loggedInUserId: Flow<String?> = sessionStore.loggedInUserId
  val language: Flow<AppLanguage> = sessionStore.language
  val darkMode: Flow<Boolean> = sessionStore.darkMode

  val allUsers: Flow<List<UserEntity>> = dao.observeAllUsers()
  val allDriverProfiles: Flow<List<DriverProfileEntity>> = dao.observeAllDriverProfiles()
  val allRides: Flow<List<RideEntity>> = dao.observeAllRides()
  val allOffers: Flow<List<FareOfferEntity>> = dao.observeAllOffers()
  val allPayments: Flow<List<PaymentEntity>> = dao.observeAllPayments()
  val commissionRecords: Flow<List<CommissionRecordEntity>> = dao.observeCommissionRecords()
  val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()
  val notifications: Flow<List<NotificationEntity>> = dao.observeNotifications()
  val complaints: Flow<List<ComplaintEntity>> = dao.observeComplaints()
  val staffPermissions: Flow<List<StaffPermissionEntity>> = dao.observeStaffPermissions()
  val activityLogs: Flow<List<AdminActivityLogEntity>> = dao.observeActivityLogs()
  val systemSettings: Flow<SystemSettingEntity> = dao.observeSystemSettings().map { it ?: SystemSettingEntity() }

  fun observeFavorites(userId: String): Flow<List<FavoriteLocationEntity>> = dao.observeFavorites(userId)

  suspend fun ensureSeeded() {
    SeedDatabase.seedIfEmpty(dao)
  }

  suspend fun setLanguage(lang: AppLanguage) = sessionStore.setLanguage(lang)
  suspend fun setDarkMode(enabled: Boolean) = sessionStore.setDarkMode(enabled)

  /**
   * Backend authorization check: reads current authenticated user from Session + DB
   * and verifies role & granular staff permission before any admin operation.
   */
  private suspend fun requireAuthorizedAdmin(
    requireSuperAdmin: Boolean = false,
    staffPermCheck: ((StaffPermissionEntity) -> Boolean)? = null,
  ): Result<UserEntity> {
    val uid = sessionStore.loggedInUserId.first()
      ?: return Result.failure(SecurityException("Access Denied: Authentication required."))
    val user = dao.getUserById(uid)
      ?: return Result.failure(SecurityException("Access Denied: Account not found."))
    if (user.isBlocked) {
      return Result.failure(SecurityException("Access Denied: Account is blocked."))
    }
    if (user.role != UserRole.SUPER_ADMIN.name && user.role != UserRole.STAFF.name) {
      return Result.failure(SecurityException("Access Denied: Only authorized Company Administrators may perform this action."))
    }
    if (requireSuperAdmin && user.role != UserRole.SUPER_ADMIN.name) {
      return Result.failure(SecurityException("Access Denied: Super Admin authorization required."))
    }
    if (user.role == UserRole.STAFF.name && staffPermCheck != null) {
      val perm = dao.observeStaffPermissionForUser(user.id).first()
        ?: return Result.failure(SecurityException("Access Denied: No staff permissions assigned."))
      if (!staffPermCheck(perm)) {
        return Result.failure(SecurityException("Access Denied: Your staff role lacks permission for this action."))
      }
    }
    return Result.success(user)
  }

  suspend fun login(identifier: String, password: String, allowedRoles: Set<UserRole>): Result<UserEntity> {
    val cleanId = identifier.trim()
    if (cleanId.isBlank() || password.isBlank()) {
      return Result.failure(IllegalArgumentException("Enter your credentials to sign in."))
    }
    val user = dao.findUserByIdentifier(cleanId)
      ?: return Result.failure(IllegalArgumentException("Invalid credentials or account not found."))
    if (!SecurityUtils.verifyPassword(password, user.passwordHash)) {
      return Result.failure(IllegalArgumentException("Invalid password."))
    }
    if (user.isBlocked) {
      return Result.failure(IllegalStateException("This account is blocked by Nagar Pathau Admin."))
    }
    val role = UserRole.entries.firstOrNull { it.name == user.role }
    if (role == null || role !in allowedRoles) {
      return Result.failure(
        SecurityException("Access Denied: ${user.role} accounts cannot sign in through this portal.")
      )
    }
    sessionStore.setLoggedInUserId(user.id)
    return Result.success(user)
  }

  suspend fun quickDemoLogin(userId: String): Result<UserEntity> {
    val user = dao.getUserById(userId) ?: return Result.failure(IllegalArgumentException("Demo user missing"))
    if (user.role == UserRole.SUPER_ADMIN.name || user.role == UserRole.STAFF.name) {
      return Result.failure(SecurityException("Access Denied: Company Administrator accounts require secure email & password sign-in."))
    }
    if (user.isBlocked) return Result.failure(IllegalStateException("Account blocked"))
    sessionStore.setLoggedInUserId(user.id)
    return Result.success(user)
  }

  suspend fun logout() {
    sessionStore.setLoggedInUserId(null)
  }

  suspend fun registerCustomer(
    fullName: String,
    phone: String,
    address: String,
    wardNumber: Int,
    password: String,
    photoUri: String,
  ): Result<UserEntity> {
    if (fullName.isBlank() || phone.isBlank() || address.isBlank() || password.length < 4) {
      return Result.failure(IllegalArgumentException("Please fill all required fields (password >= 4 chars)"))
    }
    if (dao.findUserByIdentifier(phone.trim()) != null) {
      return Result.failure(IllegalArgumentException("Mobile number already registered"))
    }
    val privatePhoto = SecureDocumentStorage.savePickedImagePrivately(context, photoUri, "cust_profile")
    val user = UserEntity(
      id = "cust_${UUID.randomUUID().toString().take(8)}",
      role = UserRole.CUSTOMER.name,
      fullName = fullName.trim(),
      phone = phone.trim(),
      address = address.trim(),
      wardNumber = wardNumber,
      passwordHash = SecurityUtils.createPasswordRecord(password),
      photoUri = privatePhoto.ifBlank { photoUri },
      isOtpVerified = true,
    )
    dao.upsertUser(user)
    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = user.id,
        roleFilter = "CUSTOMER",
        titleEn = "Account Ready",
        titleNe = "खाता तयार छ",
        bodyEn = "Welcome ${user.fullName}! Book Bike & Auto rides across Barbardiya's 11 wards.",
        bodyNe = "स्वागत छ ${user.fullName}! बार्बर्दियाका ११ वडामा बाइक र अटो बुक गर्नुहोस्।",
        type = "SYSTEM",
      )
    )
    sessionStore.setLoggedInUserId(user.id)
    return Result.success(user)
  }

  suspend fun registerDriver(
    fullName: String,
    phone: String,
    address: String,
    wardNumber: Int,
    password: String,
    licenseNumber: String,
    vehicleCategory: String,
    vehicleModel: String,
    vehiclePlate: String,
    photoUri: String,
    documentUri: String,
    bluebookPhotoUri: String,
    vehiclePhotoUri: String,
  ): Result<UserEntity> {
    if (fullName.isBlank() || phone.isBlank() || address.isBlank() || password.length < 4 ||
      licenseNumber.isBlank() || vehicleModel.isBlank() || vehiclePlate.isBlank()
    ) {
      return Result.failure(IllegalArgumentException("All driver, licence, and vehicle details are mandatory."))
    }
    if (photoUri.isBlank() || documentUri.isBlank() || bluebookPhotoUri.isBlank() || vehiclePhotoUri.isBlank()) {
      return Result.failure(
        IllegalArgumentException("Mandatory photos missing: Profile, Driving Licence, Bluebook, and Vehicle photos are all required.")
      )
    }
    if (dao.findUserByIdentifier(phone.trim()) != null) {
      return Result.failure(IllegalArgumentException("Mobile number already registered."))
    }

    val userId = "drv_${UUID.randomUUID().toString().take(8)}"
    val privateProfile = SecureDocumentStorage.savePickedImagePrivately(context, photoUri, "${userId}_profile")
    val privateLicence = SecureDocumentStorage.savePickedImagePrivately(context, documentUri, "${userId}_licence")
    val privateBluebook = SecureDocumentStorage.savePickedImagePrivately(context, bluebookPhotoUri, "${userId}_bluebook")
    val privateVehicle = SecureDocumentStorage.savePickedImagePrivately(context, vehiclePhotoUri, "${userId}_vehicle")

    val user = UserEntity(
      id = userId,
      role = UserRole.DRIVER.name,
      fullName = fullName.trim(),
      phone = phone.trim(),
      address = address.trim(),
      wardNumber = wardNumber,
      passwordHash = SecurityUtils.createPasswordRecord(password),
      photoUri = privateProfile.ifBlank { photoUri },
    )
    val landmark = BarbardiyaBoundary.landmarks.firstOrNull { it.wardNumber == wardNumber && it.isInsideBarbardiya }
      ?: BarbardiyaBoundary.landmarks.first { it.wardNumber == 6 }
    val profile = DriverProfileEntity(
      userId = userId,
      vehicleCategory = vehicleCategory,
      vehicleModel = vehicleModel.trim(),
      vehiclePlate = vehiclePlate.trim().uppercase(),
      licenseNumber = licenseNumber.trim().uppercase(),
      documentUri = privateLicence.ifBlank { documentUri },
      bluebookPhotoUri = privateBluebook.ifBlank { bluebookPhotoUri },
      vehiclePhotoUri = privateVehicle.ifBlank { vehiclePhotoUri },
      verificationStatus = DriverVerificationStatus.PENDING.name,
      rejectionReason = "",
      isOnline = false,
      currentLat = landmark.lat,
      currentLng = landmark.lng,
    )
    dao.upsertUser(user)
    dao.upsertDriverProfile(profile)
    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = "ALL",
        roleFilter = "ADMIN",
        titleEn = "Driver Verification Required",
        titleNe = "चालक प्रमाणीकरण आवश्यक",
        bodyEn = "${user.fullName} ($vehicleCategory - ${profile.vehiclePlate}) submitted licence, bluebook & vehicle documents.",
        bodyNe = "${user.fullName} ($vehicleCategory) ले कागजात प्रमाणीकरणका लागि पठाएका छन्।",
        type = "ADMIN",
      )
    )
    sessionStore.setLoggedInUserId(userId)
    return Result.success(user)
  }

  suspend fun resubmitDriverDocuments(
    driverId: String,
    licenseNumber: String,
    vehicleModel: String,
    vehiclePlate: String,
    photoUri: String,
    documentUri: String,
    bluebookPhotoUri: String,
    vehiclePhotoUri: String,
  ): Result<Unit> {
    val user = dao.getUserById(driverId) ?: return Result.failure(IllegalArgumentException("Driver not found"))
    val existing = dao.getDriverProfile(driverId) ?: return Result.failure(IllegalArgumentException("Profile not found"))
    if (licenseNumber.isBlank() || vehicleModel.isBlank() || vehiclePlate.isBlank() ||
      photoUri.isBlank() || documentUri.isBlank() || bluebookPhotoUri.isBlank() || vehiclePhotoUri.isBlank()
    ) {
      return Result.failure(IllegalArgumentException("Complete all fields and upload Profile, Licence, Bluebook, and Vehicle photos."))
    }

    val pProfile = SecureDocumentStorage.savePickedImagePrivately(context, photoUri, "${driverId}_profile")
    val pLicence = SecureDocumentStorage.savePickedImagePrivately(context, documentUri, "${driverId}_licence")
    val pBluebook = SecureDocumentStorage.savePickedImagePrivately(context, bluebookPhotoUri, "${driverId}_bluebook")
    val pVehicle = SecureDocumentStorage.savePickedImagePrivately(context, vehiclePhotoUri, "${driverId}_vehicle")

    dao.upsertUser(user.copy(photoUri = pProfile.ifBlank { photoUri }))
    dao.upsertDriverProfile(
      existing.copy(
        licenseNumber = licenseNumber.trim().uppercase(),
        vehicleModel = vehicleModel.trim(),
        vehiclePlate = vehiclePlate.trim().uppercase(),
        documentUri = pLicence.ifBlank { documentUri },
        bluebookPhotoUri = pBluebook.ifBlank { bluebookPhotoUri },
        vehiclePhotoUri = pVehicle.ifBlank { vehiclePhotoUri },
        verificationStatus = DriverVerificationStatus.PENDING.name,
        rejectionReason = "",
        isOnline = false,
      )
    )
    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = "ALL",
        roleFilter = "ADMIN",
        titleEn = "Driver Documents Resubmitted",
        titleNe = "चालक कागजात पुनः पेश",
        bodyEn = "${user.fullName} resubmitted verification documents.",
        bodyNe = "${user.fullName} ले कागजात पुनः पेश गरेका छन्।",
        type = "ADMIN",
      )
    )
    return Result.success(Unit)
  }

  suspend fun updateUserProfile(user: UserEntity) {
    val privatePhoto = SecureDocumentStorage.savePickedImagePrivately(context, user.photoUri, "${user.id}_profile")
    dao.upsertUser(user.copy(photoUri = privatePhoto.ifBlank { user.photoUri }))
  }

  suspend fun addFavoriteLocation(userId: String, label: String, addressName: String, ward: Int, lat: Double, lng: Double) {
    dao.upsertFavorite(
      FavoriteLocationEntity(
        id = "fav_${UUID.randomUUID().toString().take(8)}",
        userId = userId,
        label = label.trim(),
        addressName = addressName,
        wardNumber = ward,
        lat = lat,
        lng = lng,
      )
    )
  }

  suspend fun removeFavorite(id: String) = dao.deleteFavorite(id)

  suspend fun createRideRequest(
    customer: UserEntity,
    vehicleCategory: String,
    pickupName: String,
    pickupWard: Int,
    pickupLat: Double,
    pickupLng: Double,
    dropName: String,
    dropWard: Int,
    dropLat: Double,
    dropLng: Double,
    offeredFare: Int,
  ): Result<RideEntity> {
    val settings = systemSettings.first()
    val pickupOk = BarbardiyaBoundary.isLocationAuthorized(pickupLat, pickupLng, settings.allowedMunicipalitiesCsv)
    val dropOk = BarbardiyaBoundary.isLocationAuthorized(dropLat, dropLng, settings.allowedMunicipalitiesCsv)
    if (!pickupOk || !dropOk) {
      return Result.failure(
        IllegalStateException("Outside Barbardiya Municipality service boundary. Both pickup and drop-off must be inside approved wards.")
      )
    }
    if (offeredFare < 20) {
      return Result.failure(IllegalArgumentException("Please enter a valid fare offer (minimum NPR 20)"))
    }
    val dist = max(0.6, BarbardiyaBoundary.distanceKm(pickupLat, pickupLng, dropLat, dropLng))
    val eta = BarbardiyaBoundary.estimateMinutes(dist, vehicleCategory)
    val rideId = "ride_${UUID.randomUUID().toString().take(8)}"
    val ride = RideEntity(
      id = rideId,
      customerId = customer.id,
      customerName = customer.fullName,
      customerPhone = customer.phone,
      vehicleCategory = vehicleCategory,
      pickupName = pickupName,
      pickupWard = pickupWard,
      pickupLat = pickupLat,
      pickupLng = pickupLng,
      dropName = dropName,
      dropWard = dropWard,
      dropLat = dropLat,
      dropLng = dropLng,
      distanceKm = dist,
      etaMinutes = eta,
      customerOfferFare = offeredFare,
      finalFare = offeredFare,
      status = RideStatus.REQUESTED.name,
    )
    dao.upsertRide(ride)

    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = "ALL",
        roleFilter = "DRIVER",
        titleEn = "New $vehicleCategory Ride Request (NPR $offeredFare)",
        titleNe = "नयाँ $vehicleCategory राइड अनुरोध (रू $offeredFare)",
        bodyEn = "$pickupName -> $dropName ($dist km)",
        bodyNe = "$pickupName -> $dropName ($dist कि.मि.)",
        type = "RIDE",
      )
    )

    // Strictly match APPROVED, online, non-blocked drivers located INSIDE Barbardiya service area
    val drivers = dao.observeAllUsers().first().filter { it.role == UserRole.DRIVER.name && !it.isBlocked }
    val profiles = dao.observeAllDriverProfiles().first().associateBy { it.userId }
    val matchingOnline = drivers.filter { drv ->
      val p = profiles[drv.id]
      p != null &&
        p.verificationStatus == DriverVerificationStatus.APPROVED.name &&
        p.isOnline &&
        p.vehicleCategory == vehicleCategory &&
        BarbardiyaBoundary.isLocationAuthorized(p.currentLat, p.currentLng, settings.allowedMunicipalitiesCsv)
    }
    matchingOnline.forEachIndexed { idx, drv ->
      val prof = profiles[drv.id]!!
      val proposed = if (idx == 0) offeredFare else offeredFare + 15
      val msg = if (proposed == offeredFare) {
        "Ready to pick you up in 4 mins at NPR $proposed"
      } else {
        "Counter offer: NPR $proposed due to ward distance ($dist km)"
      }
      dao.upsertOffer(
        FareOfferEntity(
          id = "off_${UUID.randomUUID().toString().take(8)}",
          rideId = rideId,
          driverId = drv.id,
          driverName = drv.fullName,
          driverRating = drv.ratingAvg,
          vehicleModel = prof.vehicleModel,
          vehiclePlate = prof.vehiclePlate,
          proposedFare = proposed,
          message = msg,
          status = "PENDING",
        )
      )
    }
    if (matchingOnline.isNotEmpty()) {
      dao.upsertRide(ride.copy(status = RideStatus.NEGOTIATING.name))
    }
    return Result.success(ride)
  }

  suspend fun submitDriverOffer(rideId: String, driver: UserEntity, profile: DriverProfileEntity, proposedFare: Int, message: String): Result<Unit> {
    if (profile.verificationStatus != DriverVerificationStatus.APPROVED.name || driver.isBlocked) {
      return Result.failure(SecurityException("Only verified approved drivers can send fare offers."))
    }
    val settings = systemSettings.first()
    if (!BarbardiyaBoundary.isLocationAuthorized(profile.currentLat, profile.currentLng, settings.allowedMunicipalitiesCsv)) {
      return Result.failure(IllegalStateException("Driver is outside Barbardiya service boundary."))
    }
    val ride = dao.getRideById(rideId) ?: return Result.failure(IllegalArgumentException("Ride not found"))
    dao.upsertOffer(
      FareOfferEntity(
        id = "off_${UUID.randomUUID().toString().take(8)}",
        rideId = rideId,
        driverId = driver.id,
        driverName = driver.fullName,
        driverRating = driver.ratingAvg,
        vehicleModel = profile.vehicleModel,
        vehiclePlate = profile.vehiclePlate,
        proposedFare = proposedFare,
        message = message.ifBlank { "Driver offer: NPR $proposedFare" },
        status = "PENDING",
      )
    )
    dao.upsertRide(ride.copy(status = RideStatus.NEGOTIATING.name))
    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = ride.customerId,
        roleFilter = "CUSTOMER",
        titleEn = "Driver Fare Offer: NPR $proposedFare",
        titleNe = "चालकको भाडा प्रस्ताव: रू $proposedFare",
        bodyEn = "${driver.fullName} (${profile.vehiclePlate}) offered NPR $proposedFare.",
        bodyNe = "${driver.fullName} ले रू $proposedFare प्रस्ताव गरे।",
        type = "RIDE",
      )
    )
    return Result.success(Unit)
  }

  suspend fun driverAcceptDirect(rideId: String, driver: UserEntity, profile: DriverProfileEntity): Result<Unit> {
    if (profile.verificationStatus != DriverVerificationStatus.APPROVED.name || driver.isBlocked) {
      return Result.failure(SecurityException("Only verified approved drivers can accept rides."))
    }
    val settings = systemSettings.first()
    if (!BarbardiyaBoundary.isLocationAuthorized(profile.currentLat, profile.currentLng, settings.allowedMunicipalitiesCsv)) {
      return Result.failure(IllegalStateException("Driver location is outside Barbardiya service area."))
    }
    val ride = dao.getRideById(rideId) ?: return Result.failure(IllegalArgumentException("Ride not found"))
    val updated = ride.copy(
      driverId = driver.id,
      driverName = driver.fullName,
      driverPhone = driver.phone,
      vehiclePlate = profile.vehiclePlate,
      finalFare = ride.customerOfferFare,
      status = RideStatus.CONFIRMED.name,
    )
    dao.upsertRide(updated)
    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = ride.customerId,
        roleFilter = "CUSTOMER",
        titleEn = "Ride Confirmed!",
        titleNe = "राइड पक्का भयो!",
        bodyEn = "${driver.fullName} (${profile.vehiclePlate}) accepted NPR ${ride.customerOfferFare} and is on the way.",
        bodyNe = "${driver.fullName} ले रू ${ride.customerOfferFare} मा राइड स्वीकार गरे।",
        type = "RIDE",
      )
    )
    return Result.success(Unit)
  }

  suspend fun customerConfirmOffer(rideId: String, offer: FareOfferEntity) {
    val ride = dao.getRideById(rideId) ?: return
    val driver = dao.getUserById(offer.driverId)
    dao.upsertOffer(offer.copy(status = "ACCEPTED"))
    dao.rejectOtherOffers(rideId, offer.id)
    val updated = ride.copy(
      driverId = offer.driverId,
      driverName = offer.driverName,
      driverPhone = driver?.phone ?: "",
      vehiclePlate = offer.vehiclePlate,
      finalFare = offer.proposedFare,
      status = RideStatus.CONFIRMED.name,
    )
    dao.upsertRide(updated)
    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = offer.driverId,
        roleFilter = "DRIVER",
        titleEn = "Customer Confirmed Your Ride!",
        titleNe = "ग्राहकले तपाईंको राइड पक्का गरे!",
        bodyEn = "Proceed to ${ride.pickupName} for NPR ${offer.proposedFare}.",
        bodyNe = "रू ${offer.proposedFare} को लागि ${ride.pickupName} जानुहोस्।",
        type = "RIDE",
      )
    )
  }

  suspend fun updateRideStatus(rideId: String, newStatus: RideStatus, cancelReason: String = "") {
    val ride = dao.getRideById(rideId) ?: return
    val updated = ride.copy(
      status = newStatus.name,
      cancelReason = if (newStatus == RideStatus.CANCELLED) cancelReason else ride.cancelReason,
      completedAt = if (newStatus == RideStatus.COMPLETED) System.currentTimeMillis() else ride.completedAt,
    )
    dao.upsertRide(updated)
    val (titleEn, titleNe) = when (newStatus) {
      RideStatus.DRIVER_ARRIVED -> "Driver Arrived at Pickup" to "चालक पिकअप स्थानमा आइपुगे"
      RideStatus.IN_PROGRESS -> "Ride Started" to "यात्रा सुरु भयो"
      RideStatus.COMPLETED -> "Ride Completed" to "यात्रा सम्पन्न भयो"
      RideStatus.CANCELLED -> "Ride Cancelled" to "यात्रा रद्द भयो"
      else -> "Ride Updated" to "यात्रा अद्यावधिक"
    }
    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = ride.customerId,
        roleFilter = "CUSTOMER",
        titleEn = titleEn,
        titleNe = titleNe,
        bodyEn = "${ride.pickupName} -> ${ride.dropName} (${newStatus.name})",
        bodyNe = "${ride.pickupName} -> ${ride.dropName}",
        type = "RIDE",
      )
    )
  }

  suspend fun processPayment(rideId: String, method: PaymentMethod, referenceCode: String): Result<PaymentEntity> {
    val ride = dao.getRideById(rideId) ?: return Result.failure(IllegalArgumentException("Ride not found"))
    if (ride.paymentStatus == PaymentStatus.PAID.name) {
      return Result.failure(IllegalStateException("Ride already paid"))
    }
    val settings = systemSettings.first()
    val gross = ride.finalFare.toDouble()
    val rawCommission = (gross * (settings.commissionPercent / 100.0)) + settings.fixedCommissionNpr
    val commission = ((rawCommission * 100.0).roundToInt() / 100.0).coerceAtMost(gross)
    val driverNet = ((gross - commission) * 100.0).roundToInt() / 100.0
    val ref = referenceCode.ifBlank {
      when (method) {
        PaymentMethod.CASH -> "CASH-${ride.id.takeLast(4).uppercase()}"
        PaymentMethod.ESEWA -> "ESW-${(100000..999999).random()}"
        PaymentMethod.KHALTI -> "KHL-${(100000..999999).random()}"
      }
    }
    val payment = PaymentEntity(
      id = "pay_${UUID.randomUUID().toString().take(8)}",
      rideId = ride.id,
      customerId = ride.customerId,
      driverId = ride.driverId ?: "unassigned",
      grossAmount = gross,
      companyCommission = commission,
      driverEarning = driverNet,
      method = method.name,
      transactionRef = ref,
      status = PaymentStatus.PAID.name,
    )
    dao.upsertPayment(payment)
    dao.upsertRide(
      ride.copy(
        paymentMethod = method.name,
        paymentStatus = PaymentStatus.PAID.name,
        paymentRef = ref,
        status = if (ride.status != RideStatus.COMPLETED.name) RideStatus.COMPLETED.name else ride.status,
        completedAt = ride.completedAt ?: System.currentTimeMillis(),
      )
    )
    ride.driverId?.let { dId ->
      dao.getDriverProfile(dId)?.let { prof ->
        dao.upsertDriverProfile(
          prof.copy(
            totalEarnings = prof.totalEarnings + driverNet,
            commissionDue = prof.commissionDue + commission,
            completedRides = prof.completedRides + 1,
          )
        )
      }
    }
    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = ride.driverId ?: "ALL",
        roleFilter = "DRIVER",
        titleEn = "Payment Received (NPR ${ride.finalFare})",
        titleNe = "भुक्तानी प्राप्त भयो (रू ${ride.finalFare})",
        bodyEn = "Paid via ${method.name} ($ref). Your earning: NPR $driverNet.",
        bodyNe = "${method.name} बाट रू ${ride.finalFare} भुक्तानी भयो।",
        type = "PAYMENT",
      )
    )
    return Result.success(payment)
  }

  suspend fun submitRating(rideId: String, isCustomerRatingDriver: Boolean, stars: Int, review: String) {
    val ride = dao.getRideById(rideId) ?: return
    val clamped = stars.coerceIn(1, 5)
    if (isCustomerRatingDriver) {
      dao.upsertRide(ride.copy(customerRatedDriver = clamped, customerReview = review.trim()))
      ride.driverId?.let { dId ->
        dao.getUserById(dId)?.let { drv ->
          val newCount = drv.ratingCount + 1
          val newAvg = ((drv.ratingAvg * drv.ratingCount) + clamped) / newCount
          dao.upsertUser(drv.copy(ratingAvg = (newAvg * 100.0).roundToInt() / 100.0, ratingCount = newCount))
        }
      }
    } else {
      dao.upsertRide(ride.copy(driverRatedCustomer = clamped, driverReview = review.trim()))
      dao.getUserById(ride.customerId)?.let { cust ->
        val newCount = cust.ratingCount + 1
        val newAvg = ((cust.ratingAvg * cust.ratingCount) + clamped) / newCount
        dao.upsertUser(cust.copy(ratingAvg = (newAvg * 100.0).roundToInt() / 100.0, ratingCount = newCount))
      }
    }
  }

  suspend fun toggleDriverOnline(driverId: String, online: Boolean): Result<Unit> {
    val prof = dao.getDriverProfile(driverId) ?: return Result.failure(IllegalArgumentException("Driver profile missing"))
    if (prof.verificationStatus != DriverVerificationStatus.APPROVED.name && online) {
      return Result.failure(SecurityException("Only approved drivers can go online."))
    }
    dao.upsertDriverProfile(prof.copy(isOnline = online))
    return Result.success(Unit)
  }

  // ---- SECURE ADMIN-ONLY BACKEND OPERATIONS ----

  suspend fun updateDriverVerification(driverId: String, status: DriverVerificationStatus, rejectionReason: String): Result<Unit> {
    val admin = requireAuthorizedAdmin(staffPermCheck = { it.canVerifyDrivers }).getOrElse { return Result.failure(it) }
    val prof = dao.getDriverProfile(driverId) ?: return Result.failure(IllegalArgumentException("Driver not found"))
    if (status == DriverVerificationStatus.REJECTED && rejectionReason.isBlank()) {
      return Result.failure(IllegalArgumentException("Please enter a clear rejection reason for the driver."))
    }
    dao.upsertDriverProfile(
      prof.copy(
        verificationStatus = status.name,
        rejectionReason = if (status == DriverVerificationStatus.REJECTED) rejectionReason.trim() else "",
        isOnline = if (status == DriverVerificationStatus.APPROVED) prof.isOnline else false,
      )
    )
    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = driverId,
        roleFilter = "DRIVER",
        titleEn = "Driver Verification: ${status.name}",
        titleNe = "चालक प्रमाणीकरण: ${status.name}",
        bodyEn = if (status == DriverVerificationStatus.REJECTED) {
          "Rejected: $rejectionReason. Please update & resubmit your documents."
        } else {
          "Approved by ${admin.fullName}. You can now go online and accept rides!"
        },
        bodyNe = if (status == DriverVerificationStatus.REJECTED) "अस्वीकृत: $rejectionReason" else "${admin.fullName} द्वारा स्वीकृत।",
        type = "ADMIN",
      )
    )
    logAdmin(admin, "DRIVER_VERIFICATION", "Set driver $driverId verification to ${status.name} ($rejectionReason)")
    return Result.success(Unit)
  }

  suspend fun toggleUserBlocked(targetUserId: String, blocked: Boolean): Result<Unit> {
    val admin = requireAuthorizedAdmin(staffPermCheck = { it.canManageCustomers || it.canVerifyDrivers })
      .getOrElse { return Result.failure(it) }
    val target = dao.getUserById(targetUserId) ?: return Result.failure(IllegalArgumentException("User not found"))
    dao.upsertUser(target.copy(isBlocked = blocked))
    if (blocked) {
      dao.getDriverProfile(targetUserId)?.let { dao.upsertDriverProfile(it.copy(isOnline = false)) }
    }
    logAdmin(admin, if (blocked) "BLOCK_ACCOUNT" else "UNBLOCK_ACCOUNT", "${target.fullName} (${target.role})")
    return Result.success(Unit)
  }

  suspend fun collectDriverCommission(driverId: String, amountPaid: Double, notes: String): Result<Unit> {
    val admin = requireAuthorizedAdmin(staffPermCheck = { it.canViewLimitedFinance })
      .getOrElse { return Result.failure(it) }
    val prof = dao.getDriverProfile(driverId) ?: return Result.failure(IllegalArgumentException("Driver not found"))
    val user = dao.getUserById(driverId) ?: return Result.failure(IllegalArgumentException("User not found"))
    val paid = amountPaid.coerceAtLeast(0.0)
    dao.upsertDriverProfile(
      prof.copy(
        commissionDue = max(0.0, prof.commissionDue - paid),
        commissionPaid = prof.commissionPaid + paid,
      )
    )
    val receipt = "NP-REC-${(1000..9999).random()}"
    dao.insertCommissionRecord(
      CommissionRecordEntity(
        id = "com_${UUID.randomUUID().toString().take(8)}",
        driverId = driverId,
        driverName = user.fullName,
        amountPaid = paid,
        receiptNumber = receipt,
        verifiedByAdmin = admin.fullName,
        notes = notes.ifBlank { "Commission settled at company desk" },
      )
    )
    logAdmin(admin, "COLLECT_COMMISSION", "Collected NPR $paid from ${user.fullName} ($receipt)")
    return Result.success(Unit)
  }

  suspend fun recordExpense(title: String, category: String, amount: Double, notes: String): Result<Unit> {
    val admin = requireAuthorizedAdmin(staffPermCheck = { it.canViewLimitedFinance })
      .getOrElse { return Result.failure(it) }
    dao.insertExpense(
      ExpenseEntity(
        id = "exp_${UUID.randomUUID().toString().take(8)}",
        title = title.trim(),
        category = category,
        amount = amount,
        recordedBy = admin.fullName,
        notes = notes.trim(),
      )
    )
    logAdmin(admin, "RECORD_EXPENSE", "$category expense: $title (NPR $amount)")
    return Result.success(Unit)
  }

  suspend fun refundPayment(payment: PaymentEntity): Result<Unit> {
    val admin = requireAuthorizedAdmin(requireSuperAdmin = true).getOrElse { return Result.failure(it) }
    dao.upsertPayment(payment.copy(status = PaymentStatus.REFUNDED.name))
    dao.getRideById(payment.rideId)?.let { ride ->
      dao.upsertRide(ride.copy(paymentStatus = PaymentStatus.REFUNDED.name))
    }
    dao.insertExpense(
      ExpenseEntity(
        id = "exp_${UUID.randomUUID().toString().take(8)}",
        title = "Ride Refund (${payment.transactionRef})",
        category = "REFUND",
        amount = payment.grossAmount,
        recordedBy = admin.fullName,
        notes = "Refunded customer payment for ride ${payment.rideId}",
      )
    )
    logAdmin(admin, "REFUND_PAYMENT", "Refunded NPR ${payment.grossAmount} (${payment.transactionRef})")
    return Result.success(Unit)
  }

  suspend fun createStaffOrAdminAccount(
    fullName: String,
    phone: String,
    email: String,
    address: String,
    password: String,
    role: UserRole,
    permissions: StaffPermissionEntity?,
  ): Result<UserEntity> {
    val superAdmin = requireAuthorizedAdmin(requireSuperAdmin = true).getOrElse { return Result.failure(it) }
    if (dao.findUserByIdentifier(email.trim()) != null || dao.findUserByIdentifier(phone.trim()) != null) {
      return Result.failure(IllegalArgumentException("Email or phone already exists"))
    }
    val id = "${role.name.lowercase()}_${UUID.randomUUID().toString().take(6)}"
    val user = UserEntity(
      id = id,
      role = role.name,
      fullName = fullName.trim(),
      phone = phone.trim(),
      email = email.trim(),
      address = address.trim(),
      passwordHash = SecurityUtils.createPasswordRecord(password),
      isOtpVerified = true,
    )
    dao.upsertUser(user)
    if (role == UserRole.STAFF && permissions != null) {
      dao.upsertStaffPermission(permissions.copy(userId = id, updatedBy = superAdmin.fullName))
    }
    logAdmin(superAdmin, "CREATE_${role.name}", "Created ${user.fullName} (${user.email})")
    return Result.success(user)
  }

  suspend fun updateStaffPermission(permission: StaffPermissionEntity): Result<Unit> {
    val superAdmin = requireAuthorizedAdmin(requireSuperAdmin = true).getOrElse { return Result.failure(it) }
    dao.upsertStaffPermission(permission.copy(updatedBy = superAdmin.fullName))
    logAdmin(superAdmin, "UPDATE_STAFF_PERMS", "Updated permissions for ${permission.userId}")
    return Result.success(Unit)
  }

  suspend fun broadcastNotification(titleEn: String, titleNe: String, bodyEn: String, bodyNe: String, roleFilter: String): Result<Unit> {
    val admin = requireAuthorizedAdmin().getOrElse { return Result.failure(it) }
    dao.insertNotification(
      NotificationEntity(
        id = "notif_${UUID.randomUUID().toString().take(8)}",
        targetUserId = "ALL",
        roleFilter = roleFilter,
        titleEn = titleEn.trim(),
        titleNe = titleNe.ifBlank { titleEn.trim() },
        bodyEn = bodyEn.trim(),
        bodyNe = bodyNe.ifBlank { bodyEn.trim() },
        type = "ADMIN",
      )
    )
    logAdmin(admin, "BROADCAST_NOTICE", "Sent to $roleFilter: $titleEn")
    return Result.success(Unit)
  }

  suspend fun submitComplaint(reporter: UserEntity, targetName: String, category: String, description: String) {
    dao.upsertComplaint(
      ComplaintEntity(
        id = "cmp_${UUID.randomUUID().toString().take(8)}",
        reporterId = reporter.id,
        reporterName = reporter.fullName,
        reporterRole = reporter.role,
        targetName = targetName.ifBlank { "General Service" },
        category = category,
        description = description.trim(),
        status = "OPEN",
      )
    )
  }

  suspend fun respondComplaint(complaint: ComplaintEntity, newStatus: String, response: String): Result<Unit> {
    val admin = requireAuthorizedAdmin(staffPermCheck = { it.canHandleComplaints }).getOrElse { return Result.failure(it) }
    dao.upsertComplaint(complaint.copy(status = newStatus, adminResponse = response.trim()))
    logAdmin(admin, "UPDATE_COMPLAINT", "Marked ${complaint.id} as $newStatus")
    return Result.success(Unit)
  }

  suspend fun updateSystemSettings(settings: SystemSettingEntity): Result<Unit> {
    val admin = requireAuthorizedAdmin(requireSuperAdmin = true).getOrElse { return Result.failure(it) }
    dao.upsertSystemSettings(settings)
    logAdmin(admin, "UPDATE_SETTINGS", "Commission ${settings.commissionPercent}% + NPR ${settings.fixedCommissionNpr}; Municipalities: ${settings.allowedMunicipalitiesCsv}")
    return Result.success(Unit)
  }

  suspend fun adminCancelRide(rideId: String, reason: String): Result<Unit> {
    val admin = requireAuthorizedAdmin(staffPermCheck = { it.canMonitorRides }).getOrElse { return Result.failure(it) }
    updateRideStatus(rideId, RideStatus.CANCELLED, reason)
    logAdmin(admin, "ADMIN_CANCEL_RIDE", "Cancelled ride $rideId: $reason")
    return Result.success(Unit)
  }

  suspend fun markNotificationRead(id: String) = dao.markNotificationRead(id)

  private suspend fun logAdmin(actor: UserEntity, action: String, details: String) {
    dao.insertActivityLog(
      AdminActivityLogEntity(
        id = "log_${UUID.randomUUID().toString().take(8)}",
        actorName = actor.fullName,
        actorRole = actor.role,
        action = action,
        details = details,
      )
    )
  }
}
