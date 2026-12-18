package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.geo.BarbardiyaBoundary
import com.example.core.geo.LocationHelper
import com.example.core.geo.WardLandmark
import com.example.core.localization.AppLanguage
import com.example.data.local.*
import com.example.data.repository.NagarPathauRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AccountingSummary(
  val totalRevenue: Double = 0.0,
  val companyCommission: Double = 0.0,
  val driverEarnings: Double = 0.0,
  val cashTotal: Double = 0.0,
  val digitalTotal: Double = 0.0,
  val dailyIncome: Double = 0.0,
  val weeklyIncome: Double = 0.0,
  val monthlyIncome: Double = 0.0,
  val yearlyIncome: Double = 0.0,
  val totalExpenses: Double = 0.0,
  val staffExpenses: Double = 0.0,
  val operationalExpenses: Double = 0.0,
  val refundTotal: Double = 0.0,
  val outstandingDriverCommission: Double = 0.0,
  val netProfit: Double = 0.0,
)

data class BookingDraft(
  val vehicleCategory: String = VehicleCategory.BIKE.name,
  val pickupName: String = "Barbardiya Municipal Office (Ward 6)",
  val pickupWard: Int = 6,
  val pickupLat: Double = 28.2690,
  val pickupLng: Double = 81.3310,
  val dropName: String = "Jayanagar Bazaar (Ward 2)",
  val dropWard: Int = 2,
  val dropLat: Double = 28.2790,
  val dropLng: Double = 81.2860,
  val offeredFareText: String = "125",
  val locationsConfirmed: Boolean = true,
)

data class NagarPathauUiState(
  val isReady: Boolean = false,
  val language: AppLanguage = AppLanguage.EN,
  val darkMode: Boolean = false,
  val currentUser: UserEntity? = null,
  val currentDriverProfile: DriverProfileEntity? = null,
  val currentStaffPermission: StaffPermissionEntity? = null,
  val users: List<UserEntity> = emptyList(),
  val driverProfiles: List<DriverProfileEntity> = emptyList(),
  val rides: List<RideEntity> = emptyList(),
  val offers: List<FareOfferEntity> = emptyList(),
  val payments: List<PaymentEntity> = emptyList(),
  val commissionRecords: List<CommissionRecordEntity> = emptyList(),
  val expenses: List<ExpenseEntity> = emptyList(),
  val notifications: List<NotificationEntity> = emptyList(),
  val complaints: List<ComplaintEntity> = emptyList(),
  val favorites: List<FavoriteLocationEntity> = emptyList(),
  val staffPermissions: List<StaffPermissionEntity> = emptyList(),
  val activityLogs: List<AdminActivityLogEntity> = emptyList(),
  val settings: SystemSettingEntity = SystemSettingEntity(),
  val accounting: AccountingSummary = AccountingSummary(),
  val bookingDraft: BookingDraft = BookingDraft(),
  val selectedRideId: String? = null,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
)

class NagarPathauViewModel(application: Application) : AndroidViewModel(application) {
  private val db = NagarPathauDatabase.getInstance(application)
  private val sessionStore = SessionDataStore(application)
  private val repo = NagarPathauRepository(application.applicationContext, db.dao(), sessionStore)

  private val _bookingDraft = MutableStateFlow(BookingDraft())
  private val _selectedRideId = MutableStateFlow<String?>(null)
  private val _statusMessage = MutableStateFlow<String?>(null)
  private val _errorMessage = MutableStateFlow<String?>(null)
  private val _isReady = MutableStateFlow(false)

  init {
    viewModelScope.launch {
      repo.ensureSeeded()
      _isReady.value = true
    }
  }

  private val baseDataFlow = combine(
    repo.loggedInUserId,
    repo.language,
    repo.darkMode,
    repo.allUsers,
    repo.allDriverProfiles,
  ) { uid, lang, dark, users, profiles ->
    listOf(uid, lang, dark, users, profiles)
  }

  private val rideDataFlow = combine(
    repo.allRides,
    repo.allOffers,
    repo.allPayments,
    repo.commissionRecords,
    repo.expenses,
  ) { rides, offers, payments, commRecords, expenses ->
    listOf(rides, offers, payments, commRecords, expenses)
  }

  private val adminDataFlow = combine(
    repo.notifications,
    repo.complaints,
    repo.staffPermissions,
    repo.activityLogs,
    repo.systemSettings,
  ) { notifs, complaints, perms, logs, settings ->
    listOf(notifs, complaints, perms, logs, settings)
  }

  private val uiLocalFlow = combine(
    _isReady,
    _bookingDraft,
    _selectedRideId,
    _statusMessage,
    _errorMessage,
  ) { ready, draft, rideId, status, err ->
    listOf(ready, draft, rideId, status, err)
  }

  @Suppress("UNCHECKED_CAST")
  val uiState: StateFlow<NagarPathauUiState> = combine(
    baseDataFlow,
    rideDataFlow,
    adminDataFlow,
    uiLocalFlow,
  ) { base, rideData, adminData, local ->
    val uid = base[0] as String?
    val lang = base[1] as AppLanguage
    val dark = base[2] as Boolean
    val users = base[3] as List<UserEntity>
    val profiles = base[4] as List<DriverProfileEntity>

    val rides = rideData[0] as List<RideEntity>
    val offers = rideData[1] as List<FareOfferEntity>
    val payments = rideData[2] as List<PaymentEntity>
    val commRecords = rideData[3] as List<CommissionRecordEntity>
    val expenses = rideData[4] as List<ExpenseEntity>

    val notifs = adminData[0] as List<NotificationEntity>
    val complaints = adminData[1] as List<ComplaintEntity>
    val perms = adminData[2] as List<StaffPermissionEntity>
    val logs = adminData[3] as List<AdminActivityLogEntity>
    val settings = adminData[4] as SystemSettingEntity

    val ready = local[0] as Boolean
    val draft = local[1] as BookingDraft
    val selectedRide = local[2] as String?
    val statusMsg = local[3] as String?
    val errMsg = local[4] as String?

    val currentUser = users.firstOrNull { it.id == uid }
    val driverProfile = profiles.firstOrNull { it.userId == uid }
    val staffPerm = perms.firstOrNull { it.userId == uid }
    val isAdmin = currentUser?.role in listOf(UserRole.SUPER_ADMIN.name, UserRole.STAFF.name)

    // Privacy isolation: only authorized company admins receive private driver doc URIs & financial ledgers
    val sanitizedProfiles = if (isAdmin) {
      profiles
    } else {
      profiles.map { p ->
        if (p.userId == uid) p else p.copy(documentUri = "", bluebookPhotoUri = "", vehiclePhotoUri = "")
      }
    }

    val accounting = if (isAdmin) computeAccounting(payments, expenses, profiles) else AccountingSummary()

    NagarPathauUiState(
      isReady = ready,
      language = lang,
      darkMode = dark,
      currentUser = currentUser,
      currentDriverProfile = driverProfile,
      currentStaffPermission = staffPerm,
      users = users,
      driverProfiles = sanitizedProfiles,
      rides = rides,
      offers = offers,
      payments = if (isAdmin) payments else emptyList(),
      commissionRecords = if (isAdmin || currentUser?.role == UserRole.DRIVER.name) commRecords else emptyList(),
      expenses = if (isAdmin) expenses else emptyList(),
      notifications = notifs,
      complaints = complaints,
      staffPermissions = if (isAdmin) perms else emptyList(),
      activityLogs = if (isAdmin) logs else emptyList(),
      settings = settings,
      accounting = accounting,
      bookingDraft = draft,
      selectedRideId = selectedRide,
      statusMessage = statusMsg,
      errorMessage = errMsg,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = NagarPathauUiState(),
  )

  val favorites: StateFlow<List<FavoriteLocationEntity>> = repo.loggedInUserId
    .flatMapLatest { uid ->
      if (uid == null) flowOf(emptyList()) else repo.observeFavorites(uid)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private fun computeAccounting(
    payments: List<PaymentEntity>,
    expenses: List<ExpenseEntity>,
    profiles: List<DriverProfileEntity>,
  ): AccountingSummary {
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L
    val paid = payments.filter { it.status == PaymentStatus.PAID.name }
    val refunded = payments.filter { it.status == PaymentStatus.REFUNDED.name }

    val totalRev = paid.sumOf { it.grossAmount }
    val commission = paid.sumOf { it.companyCommission }
    val drvEarn = paid.sumOf { it.driverEarning }
    val cash = paid.filter { it.method == PaymentMethod.CASH.name }.sumOf { it.grossAmount }
    val digital = paid.filter { it.method != PaymentMethod.CASH.name }.sumOf { it.grossAmount }

    val daily = paid.filter { now - it.timestamp <= dayMs }.sumOf { it.grossAmount }
    val weekly = paid.filter { now - it.timestamp <= 7 * dayMs }.sumOf { it.grossAmount }
    val monthly = paid.filter { now - it.timestamp <= 30 * dayMs }.sumOf { it.grossAmount }
    val yearly = paid.filter { now - it.timestamp <= 365 * dayMs }.sumOf { it.grossAmount }

    val totalExp = expenses.sumOf { it.amount }
    val staffExp = expenses.filter { it.category == "STAFF" }.sumOf { it.amount }
    val opExp = expenses.filter { it.category == "OPERATIONAL" }.sumOf { it.amount }
    val refTotal = refunded.sumOf { it.grossAmount }
    val outstanding = profiles.sumOf { it.commissionDue }
    val netProfit = commission - totalExp

    return AccountingSummary(
      totalRevenue = totalRev,
      companyCommission = commission,
      driverEarnings = drvEarn,
      cashTotal = cash,
      digitalTotal = digital,
      dailyIncome = daily,
      weeklyIncome = weekly,
      monthlyIncome = monthly,
      yearlyIncome = yearly,
      totalExpenses = totalExp,
      staffExpenses = staffExp,
      operationalExpenses = opExp,
      refundTotal = refTotal,
      outstandingDriverCommission = outstanding,
      netProfit = netProfit,
    )
  }

  fun clearMessages() {
    _statusMessage.value = null
    _errorMessage.value = null
  }

  fun setLanguage(lang: AppLanguage) = viewModelScope.launch { repo.setLanguage(lang) }
  fun toggleDarkMode(enabled: Boolean) = viewModelScope.launch { repo.setDarkMode(enabled) }

  fun login(identifier: String, password: String, allowedRoles: Set<UserRole>, onSuccess: (UserEntity) -> Unit) {
    viewModelScope.launch {
      repo.login(identifier, password, allowedRoles)
        .onSuccess { user ->
          _errorMessage.value = null
          onSuccess(user)
        }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun quickDemoLogin(userId: String, onSuccess: (UserEntity) -> Unit) {
    viewModelScope.launch {
      repo.quickDemoLogin(userId)
        .onSuccess { onSuccess(it) }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun logout(onDone: () -> Unit) {
    viewModelScope.launch {
      repo.logout()
      _selectedRideId.value = null
      onDone()
    }
  }

  fun registerCustomer(
    fullName: String,
    phone: String,
    address: String,
    wardNumber: Int,
    password: String,
    confirmPassword: String,
    photoUri: String,
    onSuccess: () -> Unit,
  ) {
    if (password != confirmPassword) {
      _errorMessage.value = "Passwords do not match"
      return
    }
    viewModelScope.launch {
      repo.registerCustomer(fullName, phone, address, wardNumber, password, photoUri)
        .onSuccess { onSuccess() }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun registerDriver(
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
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      repo.registerDriver(
        fullName, phone, address, wardNumber, password,
        licenseNumber, vehicleCategory, vehicleModel, vehiclePlate,
        photoUri, documentUri, bluebookPhotoUri, vehiclePhotoUri,
      ).onSuccess {
        _statusMessage.value = "Registration submitted! Status: Pending Verification."
        onSuccess()
      }.onFailure { _errorMessage.value = it.message }
    }
  }

  fun resubmitDriverDocuments(
    licenseNumber: String,
    vehicleModel: String,
    vehiclePlate: String,
    photoUri: String,
    documentUri: String,
    bluebookPhotoUri: String,
    vehiclePhotoUri: String,
  ) {
    val uid = uiState.value.currentUser?.id ?: return
    viewModelScope.launch {
      repo.resubmitDriverDocuments(
        uid, licenseNumber, vehicleModel, vehiclePlate,
        photoUri, documentUri, bluebookPhotoUri, vehiclePhotoUri,
      ).onSuccess {
        _statusMessage.value = "Documents resubmitted for Admin review."
      }.onFailure { _errorMessage.value = it.message }
    }
  }

  fun updateDraftVehicle(category: String) {
    val s = uiState.value.settings
    val d = _bookingDraft.value
    val dist = BarbardiyaBoundary.distanceKm(d.pickupLat, d.pickupLng, d.dropLat, d.dropLng)
    val suggested = BarbardiyaBoundary.calculateSuggestedFare(
      dist, category, s.baseBikeFare, s.perKmBikeFare, s.baseAutoFare, s.perKmAutoFare,
    )
    _bookingDraft.value = d.copy(vehicleCategory = category, offeredFareText = suggested.toString())
  }

  fun updateDraftPickup(name: String, ward: Int, lat: Double, lng: Double) {
    val s = uiState.value.settings
    val d = _bookingDraft.value
    val dist = BarbardiyaBoundary.distanceKm(lat, lng, d.dropLat, d.dropLng)
    val suggested = BarbardiyaBoundary.calculateSuggestedFare(
      dist, d.vehicleCategory, s.baseBikeFare, s.perKmBikeFare, s.baseAutoFare, s.perKmAutoFare,
    )
    _bookingDraft.value = d.copy(
      pickupName = name, pickupWard = ward, pickupLat = lat, pickupLng = lng,
      offeredFareText = suggested.toString(),
      locationsConfirmed = false,
    )
  }

  fun updateDraftDrop(name: String, ward: Int, lat: Double, lng: Double) {
    val s = uiState.value.settings
    val d = _bookingDraft.value
    val dist = BarbardiyaBoundary.distanceKm(d.pickupLat, d.pickupLng, lat, lng)
    val suggested = BarbardiyaBoundary.calculateSuggestedFare(
      dist, d.vehicleCategory, s.baseBikeFare, s.perKmBikeFare, s.baseAutoFare, s.perKmAutoFare,
    )
    _bookingDraft.value = d.copy(
      dropName = name, dropWard = ward, dropLat = lat, dropLng = lng,
      offeredFareText = suggested.toString(),
      locationsConfirmed = false,
    )
  }

  fun confirmBothLocations(): Boolean {
    val s = uiState.value.settings
    val d = _bookingDraft.value
    val pOk = BarbardiyaBoundary.isLocationAuthorized(d.pickupLat, d.pickupLng, s.allowedMunicipalitiesCsv)
    val dOk = BarbardiyaBoundary.isLocationAuthorized(d.dropLat, d.dropLng, s.allowedMunicipalitiesCsv)
    if (!pOk || !dOk) {
      _errorMessage.value = "Cannot confirm: Pickup and Drop-off must both be inside Barbardiya Municipality."
      return false
    }
    _bookingDraft.value = d.copy(locationsConfirmed = true)
    _statusMessage.value = "Pickup (1) & Drop-off (2) confirmed inside Barbardiya."
    return true
  }

  fun updateDraftFare(fare: String) {
    _bookingDraft.value = _bookingDraft.value.copy(offeredFareText = fare.filter { it.isDigit() })
  }

  fun useCurrentGpsForPickup() {
    viewModelScope.launch {
      val reading = LocationHelper.fetchCurrentGpsOrFallback(getApplication())
      val label = if (reading.usedDeviceGps) {
        if (reading.isInsideBarbardiya) "Current GPS (Ward ${reading.nearestWard})"
        else "Current GPS (Outside Barbardiya)"
      } else {
        "Barbardiya Municipal Office (Ward 6 GPS)"
      }
      updateDraftPickup(label, reading.nearestWard, reading.lat, reading.lng)
      if (!reading.isInsideBarbardiya) {
        _errorMessage.value = "Your current GPS is outside Barbardiya Municipality. Please pick a ward inside Barbardiya."
      } else {
        _statusMessage.value = "Pickup (1) set to $label"
      }
    }
  }

  fun selectLandmark(landmark: WardLandmark, isPickup: Boolean) {
    if (isPickup) {
      updateDraftPickup(landmark.nameEn, landmark.wardNumber, landmark.lat, landmark.lng)
    } else {
      updateDraftDrop(landmark.nameEn, landmark.wardNumber, landmark.lat, landmark.lng)
    }
  }

  fun sendRideRequest(onCreated: (String) -> Unit) {
    val customer = uiState.value.currentUser ?: return
    val draft = _bookingDraft.value
    val fare = draft.offeredFareText.toIntOrNull() ?: 0
    viewModelScope.launch {
      repo.createRideRequest(
        customer = customer,
        vehicleCategory = draft.vehicleCategory,
        pickupName = draft.pickupName,
        pickupWard = draft.pickupWard,
        pickupLat = draft.pickupLat,
        pickupLng = draft.pickupLng,
        dropName = draft.dropName,
        dropWard = draft.dropWard,
        dropLat = draft.dropLat,
        dropLng = draft.dropLng,
        offeredFare = fare,
      ).onSuccess { ride ->
        _selectedRideId.value = ride.id
        _errorMessage.value = null
        onCreated(ride.id)
      }.onFailure { _errorMessage.value = it.message }
    }
  }

  fun selectRide(rideId: String) {
    _selectedRideId.value = rideId
  }

  fun confirmOffer(rideId: String, offer: FareOfferEntity, onConfirmed: () -> Unit) {
    viewModelScope.launch {
      repo.customerConfirmOffer(rideId, offer)
      _selectedRideId.value = rideId
      _statusMessage.value = "Driver confirmed! Tracking live ride."
      onConfirmed()
    }
  }

  fun driverSendCounterOffer(rideId: String, proposedFare: Int, message: String) {
    val driver = uiState.value.currentUser ?: return
    val prof = uiState.value.currentDriverProfile ?: return
    viewModelScope.launch {
      repo.submitDriverOffer(rideId, driver, prof, proposedFare, message)
        .onSuccess { _statusMessage.value = "Fare offer NPR $proposedFare sent to customer." }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun driverAcceptRide(rideId: String, onAccepted: () -> Unit) {
    val driver = uiState.value.currentUser ?: return
    val prof = uiState.value.currentDriverProfile ?: return
    viewModelScope.launch {
      repo.driverAcceptDirect(rideId, driver, prof)
        .onSuccess {
          _selectedRideId.value = rideId
          onAccepted()
        }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun updateRideStatus(rideId: String, status: RideStatus, cancelReason: String = "") {
    viewModelScope.launch {
      repo.updateRideStatus(rideId, status, cancelReason)
      _statusMessage.value = "Ride status: ${status.name.replace('_', ' ')}"
    }
  }

  fun payRide(rideId: String, method: PaymentMethod, ref: String, onPaid: () -> Unit) {
    viewModelScope.launch {
      repo.processPayment(rideId, method, ref)
        .onSuccess {
          _statusMessage.value = "Payment successful via ${method.name} (${it.transactionRef})"
          onPaid()
        }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun submitRating(rideId: String, isCustomerRatingDriver: Boolean, stars: Int, review: String) {
    viewModelScope.launch {
      repo.submitRating(rideId, isCustomerRatingDriver, stars, review)
      _statusMessage.value = "Thank you for your $stars-star review!"
    }
  }

  fun toggleDriverOnline(online: Boolean) {
    val uid = uiState.value.currentUser?.id ?: return
    viewModelScope.launch {
      repo.toggleDriverOnline(uid, online)
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun updateProfile(fullName: String, address: String, wardNumber: Int, photoUri: String) {
    val current = uiState.value.currentUser ?: return
    viewModelScope.launch {
      repo.updateUserProfile(
        current.copy(
          fullName = fullName.trim().ifBlank { current.fullName },
          address = address.trim().ifBlank { current.address },
          wardNumber = wardNumber,
          photoUri = photoUri,
        )
      )
      _statusMessage.value = "Profile updated"
    }
  }

  fun addFavorite(label: String, landmark: WardLandmark) {
    val uid = uiState.value.currentUser?.id ?: return
    viewModelScope.launch {
      repo.addFavoriteLocation(uid, label, landmark.nameEn, landmark.wardNumber, landmark.lat, landmark.lng)
      _statusMessage.value = "Saved to favorites"
    }
  }

  fun deleteFavorite(id: String) = viewModelScope.launch { repo.removeFavorite(id) }

  fun submitComplaint(targetName: String, category: String, description: String) {
    val user = uiState.value.currentUser ?: return
    if (description.isBlank()) {
      _errorMessage.value = "Please enter complaint details"
      return
    }
    viewModelScope.launch {
      repo.submitComplaint(user, targetName, category, description)
      _statusMessage.value = "Support ticket submitted"
    }
  }

  fun markNotificationRead(id: String) = viewModelScope.launch { repo.markNotificationRead(id) }

  // Admin & Super Admin operations (backend verified via session & DB)
  fun verifyDriver(driverId: String, status: DriverVerificationStatus, rejectionReason: String = "") {
    viewModelScope.launch {
      repo.updateDriverVerification(driverId, status, rejectionReason)
        .onSuccess { _statusMessage.value = "Driver marked ${status.name}" }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun toggleBlockUser(userId: String, blocked: Boolean) {
    viewModelScope.launch {
      repo.toggleUserBlocked(userId, blocked)
        .onSuccess { _statusMessage.value = if (blocked) "Account blocked" else "Account unblocked" }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun collectCommission(driverId: String, amount: Double, notes: String) {
    viewModelScope.launch {
      repo.collectDriverCommission(driverId, amount, notes)
        .onSuccess { _statusMessage.value = "Commission receipt recorded (NPR $amount)" }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun recordExpense(title: String, category: String, amount: Double, notes: String) {
    if (title.isBlank() || amount <= 0.0) {
      _errorMessage.value = "Enter valid expense title and amount"
      return
    }
    viewModelScope.launch {
      repo.recordExpense(title, category, amount, notes)
        .onSuccess { _statusMessage.value = "Expense recorded" }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun refundPayment(payment: PaymentEntity) {
    viewModelScope.launch {
      repo.refundPayment(payment)
        .onSuccess { _statusMessage.value = "Refund processed for ${payment.transactionRef}" }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun adminCancelRide(rideId: String, reason: String) {
    viewModelScope.launch {
      repo.adminCancelRide(rideId, reason)
        .onSuccess { _statusMessage.value = "Ride cancelled by Admin" }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun createStaffAccount(
    fullName: String,
    phone: String,
    email: String,
    address: String,
    password: String,
    role: UserRole,
    canManageCustomers: Boolean,
    canVerifyDrivers: Boolean,
    canMonitorRides: Boolean,
    canHandleComplaints: Boolean,
    canViewFinance: Boolean,
  ) {
    viewModelScope.launch {
      val perms = if (role == UserRole.STAFF) {
        StaffPermissionEntity(
          userId = "",
          canManageCustomers = canManageCustomers,
          canVerifyDrivers = canVerifyDrivers,
          canMonitorRides = canMonitorRides,
          canHandleComplaints = canHandleComplaints,
          canViewLimitedFinance = canViewFinance,
        )
      } else null
      repo.createStaffOrAdminAccount(fullName, phone, email, address, password, role, perms)
        .onSuccess { _statusMessage.value = "${role.name} account created" }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun updateStaffPermission(perm: StaffPermissionEntity) {
    viewModelScope.launch {
      repo.updateStaffPermission(perm)
        .onSuccess { _statusMessage.value = "Permissions updated" }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun broadcastNotification(titleEn: String, titleNe: String, bodyEn: String, bodyNe: String, roleFilter: String) {
    viewModelScope.launch {
      repo.broadcastNotification(titleEn, titleNe, bodyEn, bodyNe, roleFilter)
        .onSuccess { _statusMessage.value = "Announcement published" }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun respondComplaint(complaint: ComplaintEntity, status: String, response: String) {
    viewModelScope.launch {
      repo.respondComplaint(complaint, status, response)
        .onSuccess { _statusMessage.value = "Complaint updated" }
        .onFailure { _errorMessage.value = it.message }
    }
  }

  fun saveSystemSettings(settings: SystemSettingEntity) {
    viewModelScope.launch {
      repo.updateSystemSettings(settings)
        .onSuccess { _statusMessage.value = "System settings saved" }
        .onFailure { _errorMessage.value = it.message }
    }
  }
}
