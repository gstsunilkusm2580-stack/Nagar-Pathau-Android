package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.core.security.SecurityUtils

@Database(
  entities = [
    UserEntity::class,
    DriverProfileEntity::class,
    RideEntity::class,
    FareOfferEntity::class,
    PaymentEntity::class,
    CommissionRecordEntity::class,
    ExpenseEntity::class,
    NotificationEntity::class,
    ComplaintEntity::class,
    FavoriteLocationEntity::class,
    StaffPermissionEntity::class,
    AdminActivityLogEntity::class,
    SystemSettingEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class NagarPathauDatabase : RoomDatabase() {
  abstract fun dao(): NagarPathauDao

  companion object {
    @Volatile private var INSTANCE: NagarPathauDatabase? = null

    fun getInstance(context: Context): NagarPathauDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          NagarPathauDatabase::class.java,
          "nagar_pathau.db",
        )
          .fallbackToDestructiveMigration(true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}

object SeedDatabase {
  suspend fun seedIfEmpty(dao: NagarPathauDao) {
    if (dao.getSystemSettings() != null) return

    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L

    dao.upsertSystemSettings(SystemSettingEntity())

    // Demo accounts (passwords hashed with salted SHA-256)
    val superAdmin = UserEntity(
      id = "admin_super",
      role = UserRole.SUPER_ADMIN.name,
      fullName = "Ramesh Tharu (Super Admin)",
      phone = "9848000001",
      email = "superadmin@nagarpathau.np",
      address = "Barbardiya-6, Jayanagar",
      wardNumber = 6,
      passwordHash = SecurityUtils.createPasswordRecord("admin123"),
      isOtpVerified = true,
      ratingAvg = 5.0,
      ratingCount = 1,
      createdAt = now - 30 * dayMs,
    )

    val staffUser = UserEntity(
      id = "staff_1",
      role = UserRole.STAFF.name,
      fullName = "Sita Chaudhary (Staff)",
      phone = "9848000002",
      email = "staff@nagarpathau.np",
      address = "Barbardiya-3, Magaragadhi",
      wardNumber = 3,
      passwordHash = SecurityUtils.createPasswordRecord("staff123"),
      isOtpVerified = true,
      createdAt = now - 25 * dayMs,
    )

    val customer1 = UserEntity(
      id = "cust_1",
      role = UserRole.CUSTOMER.name,
      fullName = "Aashish Pun",
      phone = "9848112233",
      email = "aashish@gmail.com",
      address = "Barbardiya-6, Municipal Chowk",
      wardNumber = 6,
      passwordHash = SecurityUtils.createPasswordRecord("123456"),
      isOtpVerified = true,
      ratingAvg = 4.9,
      ratingCount = 14,
      createdAt = now - 20 * dayMs,
    )

    val customer2 = UserEntity(
      id = "cust_2",
      role = UserRole.CUSTOMER.name,
      fullName = "Mina Oli",
      phone = "9812556677",
      address = "Barbardiya-4, Padnaha",
      wardNumber = 4,
      passwordHash = SecurityUtils.createPasswordRecord("123456"),
      isOtpVerified = true,
      ratingAvg = 4.8,
      ratingCount = 9,
      createdAt = now - 15 * dayMs,
    )

    val bikeDriver = UserEntity(
      id = "drv_bike_1",
      role = UserRole.DRIVER.name,
      fullName = "Bikram Rana",
      phone = "9858044556",
      address = "Barbardiya-2, Jayanagar",
      wardNumber = 2,
      passwordHash = SecurityUtils.createPasswordRecord("driver123"),
      isOtpVerified = true,
      ratingAvg = 4.85,
      ratingCount = 32,
      createdAt = now - 18 * dayMs,
    )

    val autoDriver = UserEntity(
      id = "drv_auto_1",
      role = UserRole.DRIVER.name,
      fullName = "Dipendra Tharu",
      phone = "9848223344",
      address = "Barbardiya-7, Dhadhawar",
      wardNumber = 7,
      passwordHash = SecurityUtils.createPasswordRecord("driver123"),
      isOtpVerified = true,
      ratingAvg = 4.92,
      ratingCount = 41,
      createdAt = now - 22 * dayMs,
    )

    val pendingDriver = UserEntity(
      id = "drv_pending_1",
      role = UserRole.DRIVER.name,
      fullName = "Kamal B.K.",
      phone = "9868991100",
      address = "Barbardiya-9, Baniyabhar",
      wardNumber = 9,
      passwordHash = SecurityUtils.createPasswordRecord("driver123"),
      isOtpVerified = false,
      ratingAvg = 5.0,
      ratingCount = 0,
      createdAt = now - 2 * dayMs,
    )

    listOf(superAdmin, staffUser, customer1, customer2, bikeDriver, autoDriver, pendingDriver)
      .forEach { dao.upsertUser(it) }

    dao.upsertStaffPermission(
      StaffPermissionEntity(
        userId = staffUser.id,
        canManageCustomers = true,
        canVerifyDrivers = true,
        canMonitorRides = true,
        canHandleComplaints = true,
        canViewLimitedFinance = true,
        updatedBy = superAdmin.fullName,
      )
    )

    dao.upsertDriverProfile(
      DriverProfileEntity(
        userId = bikeDriver.id,
        vehicleCategory = VehicleCategory.BIKE.name,
        vehicleModel = "Bajaj Pulsar 150",
        vehiclePlate = "Lu 42 Pa 1842",
        licenseNumber = "04-06-882190",
        verificationStatus = DriverVerificationStatus.APPROVED.name,
        isOnline = true,
        currentLat = 28.2710,
        currentLng = 81.3210,
        totalEarnings = 4850.0,
        commissionDue = 185.0,
        commissionPaid = 540.0,
        completedRides = 32,
      )
    )

    dao.upsertDriverProfile(
      DriverProfileEntity(
        userId = autoDriver.id,
        vehicleCategory = VehicleCategory.AUTO.name,
        vehicleModel = "Bajaj RE Compact Green Auto",
        vehiclePlate = "Bhe 1 Ha 2094",
        licenseNumber = "04-06-559031",
        verificationStatus = DriverVerificationStatus.APPROVED.name,
        isOnline = true,
        currentLat = 28.2610,
        currentLng = 81.3410,
        totalEarnings = 7620.0,
        commissionDue = 310.0,
        commissionPaid = 890.0,
        completedRides = 41,
      )
    )

    dao.upsertDriverProfile(
      DriverProfileEntity(
        userId = pendingDriver.id,
        vehicleCategory = VehicleCategory.AUTO.name,
        vehicleModel = "Piaggio Ape City",
        vehiclePlate = "Bhe 1 Ha 3318",
        licenseNumber = "04-06-991042",
        verificationStatus = DriverVerificationStatus.PENDING.name,
        isOnline = false,
        currentLat = 28.2940,
        currentLng = 81.3660,
      )
    )

    // Seed Favorites for Customer 1
    dao.upsertFavorite(FavoriteLocationEntity("fav_1", customer1.id, "Home", "Barbardiya-6, Municipal Chowk", 6, 28.2690, 81.3310))
    dao.upsertFavorite(FavoriteLocationEntity("fav_2", customer1.id, "Market", "Jayanagar Bazaar (Ward 2)", 2, 28.2790, 81.2860))

    // Seed Completed & Cancelled Rides for rich history + accounting
    val ride1 = RideEntity(
      id = "ride_1001",
      customerId = customer1.id,
      customerName = customer1.fullName,
      customerPhone = customer1.phone,
      driverId = bikeDriver.id,
      driverName = bikeDriver.fullName,
      driverPhone = bikeDriver.phone,
      vehicleCategory = VehicleCategory.BIKE.name,
      vehiclePlate = "Lu 42 Pa 1842",
      pickupName = "Barbardiya Municipal Office (Ward 6)",
      pickupWard = 6,
      pickupLat = 28.2690,
      pickupLng = 81.3310,
      dropName = "Jayanagar Bazaar (Ward 2)",
      dropWard = 2,
      dropLat = 28.2790,
      dropLng = 81.2860,
      distanceKm = 4.55,
      etaMinutes = 10,
      customerOfferFare = 120,
      finalFare = 130,
      status = RideStatus.COMPLETED.name,
      paymentMethod = PaymentMethod.ESEWA.name,
      paymentStatus = PaymentStatus.PAID.name,
      paymentRef = "ESW-994201",
      customerRatedDriver = 5,
      driverRatedCustomer = 5,
      customerReview = "Punctual and safe riding across Babai bridge.",
      createdAt = now - 2 * dayMs,
      completedAt = now - 2 * dayMs + 720_000L,
    )

    val ride2 = RideEntity(
      id = "ride_1002",
      customerId = customer2.id,
      customerName = customer2.fullName,
      customerPhone = customer2.phone,
      driverId = autoDriver.id,
      driverName = autoDriver.fullName,
      driverPhone = autoDriver.phone,
      vehicleCategory = VehicleCategory.AUTO.name,
      vehiclePlate = "Bhe 1 Ha 2094",
      pickupName = "Padnaha Chowk (Ward 4)",
      pickupWard = 4,
      pickupLat = 28.2350,
      pickupLng = 81.3220,
      dropName = "Dhadhawar Bazaar (Ward 7)",
      dropWard = 7,
      dropLat = 28.2880,
      dropLng = 81.3390,
      distanceKm = 6.12,
      etaMinutes = 17,
      customerOfferFare = 220,
      finalFare = 240,
      status = RideStatus.COMPLETED.name,
      paymentMethod = PaymentMethod.CASH.name,
      paymentStatus = PaymentStatus.PAID.name,
      paymentRef = "CASH-1002",
      customerRatedDriver = 5,
      driverRatedCustomer = 5,
      customerReview = "Very clean auto-rickshaw and polite driver.",
      createdAt = now - dayMs,
      completedAt = now - dayMs + 1_100_000L,
    )

    val ride3 = RideEntity(
      id = "ride_1003",
      customerId = customer1.id,
      customerName = customer1.fullName,
      customerPhone = customer1.phone,
      driverId = autoDriver.id,
      driverName = autoDriver.fullName,
      driverPhone = autoDriver.phone,
      vehicleCategory = VehicleCategory.AUTO.name,
      vehiclePlate = "Bhe 1 Ha 2094",
      pickupName = "Baniyabhar Health Post (Ward 9)",
      pickupWard = 9,
      pickupLat = 28.2960,
      pickupLng = 81.3680,
      dropName = "Belbhar Highway Gate (Ward 11)",
      dropWard = 11,
      dropLat = 28.2440,
      dropLng = 81.3880,
      distanceKm = 6.10,
      etaMinutes = 16,
      customerOfferFare = 210,
      finalFare = 230,
      status = RideStatus.COMPLETED.name,
      paymentMethod = PaymentMethod.KHALTI.name,
      paymentStatus = PaymentStatus.PAID.name,
      paymentRef = "KHL-772190",
      customerRatedDriver = 4,
      driverRatedCustomer = 5,
      createdAt = now - 3_600_000L * 5,
      completedAt = now - 3_600_000L * 4,
    )

    val rideCancelled = RideEntity(
      id = "ride_1004",
      customerId = customer2.id,
      customerName = customer2.fullName,
      customerPhone = customer2.phone,
      vehicleCategory = VehicleCategory.BIKE.name,
      pickupName = "Magaragadhi Center (Ward 3)",
      pickupWard = 3,
      pickupLat = 28.2520,
      pickupLng = 81.3040,
      dropName = "Baidi Campus Road (Ward 10)",
      dropWard = 10,
      dropLat = 28.2710,
      dropLng = 81.3850,
      distanceKm = 8.21,
      etaMinutes = 16,
      customerOfferFare = 170,
      finalFare = 170,
      status = RideStatus.CANCELLED.name,
      cancelReason = "Customer rescheduled trip",
      createdAt = now - 3 * dayMs,
    )

    listOf(ride1, ride2, ride3, rideCancelled).forEach { dao.upsertRide(it) }

    // Seed Payments
    dao.upsertPayment(PaymentEntity("pay_1", ride1.id, customer1.id, bikeDriver.id, 130.0, 20.6, 109.4, PaymentMethod.ESEWA.name, "ESW-994201", PaymentStatus.PAID.name, ride1.completedAt ?: now))
    dao.upsertPayment(PaymentEntity("pay_2", ride2.id, customer2.id, autoDriver.id, 240.0, 33.8, 206.2, PaymentMethod.CASH.name, "CASH-1002", PaymentStatus.PAID.name, ride2.completedAt ?: now))
    dao.upsertPayment(PaymentEntity("pay_3", ride3.id, customer1.id, autoDriver.id, 230.0, 32.6, 197.4, PaymentMethod.KHALTI.name, "KHL-772190", PaymentStatus.PAID.name, ride3.completedAt ?: now))

    // Commission Collection Records
    dao.insertCommissionRecord(CommissionRecordEntity("com_1", bikeDriver.id, bikeDriver.fullName, 540.0, "NP-REC-2026-011", superAdmin.fullName, "Cleared via eSewa at Jayanagar hub", now - 4 * dayMs))
    dao.insertCommissionRecord(CommissionRecordEntity("com_2", autoDriver.id, autoDriver.fullName, 890.0, "NP-REC-2026-014", staffUser.fullName, "Cash deposit verified at Ward 6 office", now - 2 * dayMs))

    // Expenses
    dao.insertExpense(ExpenseEntity("exp_1", "Ward 6 Dispatch Office Rent", "OPERATIONAL", 4500.0, superAdmin.fullName, "Monthly municipal office desk", now - 10 * dayMs))
    dao.insertExpense(ExpenseEntity("exp_2", "Staff Dispatch Allowance", "STAFF", 3000.0, superAdmin.fullName, "Support & verification shift", now - 5 * dayMs))
    dao.insertExpense(ExpenseEntity("exp_3", "Driver Safety Helmet Jackets", "OPERATIONAL", 2200.0, staffUser.fullName, "Reflective vests for 10 drivers", now - 3 * dayMs))

    // Notifications
    dao.insertNotification(
      NotificationEntity(
        id = "notif_1",
        targetUserId = "ALL",
        roleFilter = "ALL",
        titleEn = "Welcome to Nagar Pathau Barbardiya!",
        titleNe = "नगर पठाउ बार्बर्दियामा स्वागत छ!",
        bodyEn = "Bike and Auto services are now active across all 11 wards of Barbardiya Municipality.",
        bodyNe = "बार्बर्दिया नगरपालिकाका सबै ११ वडामा बाइक र अटो सेवा सुरु भएको छ।",
        type = "ADMIN",
        timestamp = now - dayMs,
      )
    )
    dao.insertNotification(
      NotificationEntity(
        id = "notif_2",
        targetUserId = "ALL",
        roleFilter = "DRIVER",
        titleEn = "New Driver Onboarding Verification",
        titleNe = "नयाँ चालक कागजात प्रमाणीकरण",
        bodyEn = "1 auto driver application from Ward 9 is awaiting admin verification.",
        bodyNe = "वडा नं. ९ बाट १ अटो चालकको आवेदन प्रमाणीकरणको पर्खाइमा छ।",
        type = "SYSTEM",
        timestamp = now - 3_600_000L * 6,
      )
    )

    // Complaints
    dao.upsertComplaint(
      ComplaintEntity(
        id = "cmp_1",
        reporterId = customer2.id,
        reporterName = customer2.fullName,
        reporterRole = UserRole.CUSTOMER.name,
        targetName = "Fare Quote Inquiry",
        category = "Fare & Billing",
        description = "Clarification requested on evening auto fare between Ward 4 and Ward 7.",
        status = "RESOLVED",
        adminResponse = "Reviewed fare distance (6.1 km). Within standard municipal tariff.",
        timestamp = now - 2 * dayMs,
      )
    )

    // Admin Logs
    dao.insertActivityLog(
      AdminActivityLogEntity(
        id = "log_1",
        actorName = superAdmin.fullName,
        actorRole = UserRole.SUPER_ADMIN.name,
        action = "SYSTEM_INITIALIZED",
        details = "Barbardiya Municipality 11-ward polygon geofence & 12% + Rs 5 commission policy activated.",
        timestamp = now - 10 * dayMs,
      )
    )
  }
}
