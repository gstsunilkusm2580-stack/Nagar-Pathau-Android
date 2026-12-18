package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole {
  CUSTOMER,
  DRIVER,
  STAFF,
  SUPER_ADMIN,
}

enum class VehicleCategory {
  BIKE,
  AUTO,
}

enum class DriverVerificationStatus {
  PENDING,
  APPROVED,
  REJECTED,
}

enum class RideStatus {
  REQUESTED,
  NEGOTIATING,
  CONFIRMED,
  DRIVER_ARRIVED,
  IN_PROGRESS,
  COMPLETED,
  CANCELLED,
}

enum class PaymentMethod {
  CASH,
  ESEWA,
  KHALTI,
}

enum class PaymentStatus {
  PENDING,
  PAID,
  REFUNDED,
}

@Entity(tableName = "users")
data class UserEntity(
  @PrimaryKey val id: String,
  val role: String, // CUSTOMER, DRIVER, STAFF, SUPER_ADMIN
  val fullName: String,
  val phone: String,
  val email: String = "",
  val address: String,
  val wardNumber: Int = 6,
  val passwordHash: String,
  val photoUri: String = "",
  val isBlocked: Boolean = false,
  val isOtpVerified: Boolean = false,
  val ratingAvg: Double = 5.0,
  val ratingCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "driver_profiles")
data class DriverProfileEntity(
  @PrimaryKey val userId: String,
  val vehicleCategory: String, // BIKE, AUTO, or future categories
  val vehicleModel: String,
  val vehiclePlate: String,
  val licenseNumber: String,
  val documentUri: String = "", // Driving Licence Photo
  val bluebookPhotoUri: String = "", // Vehicle Bluebook Photo
  val vehiclePhotoUri: String = "", // Vehicle Photo (front/number plate)
  val verificationStatus: String = DriverVerificationStatus.PENDING.name,
  val rejectionReason: String = "",
  val isOnline: Boolean = false,
  val currentLat: Double = 28.2680,
  val currentLng: Double = 81.3320,
  val totalEarnings: Double = 0.0,
  val commissionDue: Double = 0.0,
  val commissionPaid: Double = 0.0,
  val completedRides: Int = 0,
)

@Entity(tableName = "rides")
data class RideEntity(
  @PrimaryKey val id: String,
  val customerId: String,
  val customerName: String,
  val customerPhone: String,
  val driverId: String? = null,
  val driverName: String? = null,
  val driverPhone: String? = null,
  val vehicleCategory: String,
  val vehiclePlate: String? = null,
  val pickupName: String,
  val pickupWard: Int,
  val pickupLat: Double,
  val pickupLng: Double,
  val dropName: String,
  val dropWard: Int,
  val dropLat: Double,
  val dropLng: Double,
  val distanceKm: Double,
  val etaMinutes: Int,
  val customerOfferFare: Int,
  val finalFare: Int,
  val status: String,
  val cancelReason: String = "",
  val paymentMethod: String = PaymentMethod.CASH.name,
  val paymentStatus: String = PaymentStatus.PENDING.name,
  val paymentRef: String = "",
  val customerRatedDriver: Int? = null,
  val driverRatedCustomer: Int? = null,
  val customerReview: String = "",
  val driverReview: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val completedAt: Long? = null,
)

@Entity(tableName = "fare_offers")
data class FareOfferEntity(
  @PrimaryKey val id: String,
  val rideId: String,
  val driverId: String,
  val driverName: String,
  val driverRating: Double,
  val vehicleModel: String,
  val vehiclePlate: String,
  val proposedFare: Int,
  val message: String,
  val isFromCustomer: Boolean = false,
  val status: String = "PENDING", // PENDING, ACCEPTED, REJECTED
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "payments")
data class PaymentEntity(
  @PrimaryKey val id: String,
  val rideId: String,
  val customerId: String,
  val driverId: String,
  val grossAmount: Double,
  val companyCommission: Double,
  val driverEarning: Double,
  val method: String,
  val transactionRef: String,
  val status: String,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "commission_records")
data class CommissionRecordEntity(
  @PrimaryKey val id: String,
  val driverId: String,
  val driverName: String,
  val amountPaid: Double,
  val receiptNumber: String,
  val verifiedByAdmin: String,
  val notes: String,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
  @PrimaryKey val id: String,
  val title: String,
  val category: String, // STAFF, OPERATIONAL, REFUND, MAINTENANCE
  val amount: Double,
  val recordedBy: String,
  val notes: String,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "notifications")
data class NotificationEntity(
  @PrimaryKey val id: String,
  val targetUserId: String, // "ALL" or specific userId
  val roleFilter: String, // "ALL", "CUSTOMER", "DRIVER", "ADMIN"
  val titleEn: String,
  val titleNe: String,
  val bodyEn: String,
  val bodyNe: String,
  val type: String, // RIDE, PAYMENT, ADMIN, SYSTEM
  val isRead: Boolean = false,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "complaints")
data class ComplaintEntity(
  @PrimaryKey val id: String,
  val reporterId: String,
  val reporterName: String,
  val reporterRole: String,
  val targetName: String,
  val category: String,
  val description: String,
  val status: String = "OPEN", // OPEN, IN_REVIEW, RESOLVED
  val adminResponse: String = "",
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorite_locations")
data class FavoriteLocationEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val label: String,
  val addressName: String,
  val wardNumber: Int,
  val lat: Double,
  val lng: Double,
)

@Entity(tableName = "staff_permissions")
data class StaffPermissionEntity(
  @PrimaryKey val userId: String,
  val canManageCustomers: Boolean = true,
  val canVerifyDrivers: Boolean = true,
  val canMonitorRides: Boolean = true,
  val canHandleComplaints: Boolean = true,
  val canViewLimitedFinance: Boolean = false,
  val updatedBy: String = "Super Admin",
)

@Entity(tableName = "admin_activity_logs")
data class AdminActivityLogEntity(
  @PrimaryKey val id: String,
  val actorName: String,
  val actorRole: String,
  val action: String,
  val details: String,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "system_settings")
data class SystemSettingEntity(
  @PrimaryKey val id: Int = 1,
  val commissionPercent: Double = 12.0,
  val fixedCommissionNpr: Int = 5,
  val baseBikeFare: Int = 40,
  val perKmBikeFare: Int = 18,
  val baseAutoFare: Int = 60,
  val perKmAutoFare: Int = 28,
  val otpRequired: Boolean = false,
  val allowedMunicipalitiesCsv: String = "Barbardiya",
  val enabledVehicleCategoriesCsv: String = "BIKE,AUTO",
  val esewaEnabled: Boolean = true,
  val khaltiEnabled: Boolean = true,
  val emergencyHelpline: String = "100 / +977-084-400111",
)
