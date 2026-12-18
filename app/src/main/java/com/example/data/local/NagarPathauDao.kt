package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NagarPathauDao {
  // Users
  @Query("SELECT * FROM users ORDER BY createdAt DESC")
  fun observeAllUsers(): Flow<List<UserEntity>>

  @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
  fun observeUser(id: String): Flow<UserEntity?>

  @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
  suspend fun getUserById(id: String): UserEntity?

  @Query("SELECT * FROM users WHERE (phone = :identifier OR email = :identifier) LIMIT 1")
  suspend fun findUserByIdentifier(identifier: String): UserEntity?

  @Query("SELECT * FROM users WHERE role = :role ORDER BY createdAt DESC")
  fun observeUsersByRole(role: String): Flow<List<UserEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertUser(user: UserEntity)

  // Driver Profiles
  @Query("SELECT * FROM driver_profiles")
  fun observeAllDriverProfiles(): Flow<List<DriverProfileEntity>>

  @Query("SELECT * FROM driver_profiles WHERE userId = :userId LIMIT 1")
  fun observeDriverProfile(userId: String): Flow<DriverProfileEntity?>

  @Query("SELECT * FROM driver_profiles WHERE userId = :userId LIMIT 1")
  suspend fun getDriverProfile(userId: String): DriverProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDriverProfile(profile: DriverProfileEntity)

  // Rides
  @Query("SELECT * FROM rides ORDER BY createdAt DESC")
  fun observeAllRides(): Flow<List<RideEntity>>

  @Query("SELECT * FROM rides WHERE id = :rideId LIMIT 1")
  fun observeRide(rideId: String): Flow<RideEntity?>

  @Query("SELECT * FROM rides WHERE id = :rideId LIMIT 1")
  suspend fun getRideById(rideId: String): RideEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRide(ride: RideEntity)

  // Fare Offers
  @Query("SELECT * FROM fare_offers WHERE rideId = :rideId ORDER BY createdAt DESC")
  fun observeOffersForRide(rideId: String): Flow<List<FareOfferEntity>>

  @Query("SELECT * FROM fare_offers ORDER BY createdAt DESC")
  fun observeAllOffers(): Flow<List<FareOfferEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOffer(offer: FareOfferEntity)

  @Query("UPDATE fare_offers SET status = :status WHERE rideId = :rideId AND id != :acceptedOfferId")
  suspend fun rejectOtherOffers(rideId: String, acceptedOfferId: String, status: String = "REJECTED")

  // Payments
  @Query("SELECT * FROM payments ORDER BY timestamp DESC")
  fun observeAllPayments(): Flow<List<PaymentEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPayment(payment: PaymentEntity)

  // Commission Records
  @Query("SELECT * FROM commission_records ORDER BY timestamp DESC")
  fun observeCommissionRecords(): Flow<List<CommissionRecordEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCommissionRecord(record: CommissionRecordEntity)

  // Expenses
  @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
  fun observeExpenses(): Flow<List<ExpenseEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertExpense(expense: ExpenseEntity)

  // Notifications
  @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
  fun observeNotifications(): Flow<List<NotificationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotification(notification: NotificationEntity)

  @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
  suspend fun markNotificationRead(id: String)

  // Complaints
  @Query("SELECT * FROM complaints ORDER BY timestamp DESC")
  fun observeComplaints(): Flow<List<ComplaintEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertComplaint(complaint: ComplaintEntity)

  // Favorites
  @Query("SELECT * FROM favorite_locations WHERE userId = :userId")
  fun observeFavorites(userId: String): Flow<List<FavoriteLocationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFavorite(favorite: FavoriteLocationEntity)

  @Query("DELETE FROM favorite_locations WHERE id = :id")
  suspend fun deleteFavorite(id: String)

  // Staff Permissions
  @Query("SELECT * FROM staff_permissions")
  fun observeStaffPermissions(): Flow<List<StaffPermissionEntity>>

  @Query("SELECT * FROM staff_permissions WHERE userId = :userId LIMIT 1")
  fun observeStaffPermissionForUser(userId: String): Flow<StaffPermissionEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStaffPermission(permission: StaffPermissionEntity)

  // Activity Logs
  @Query("SELECT * FROM admin_activity_logs ORDER BY timestamp DESC LIMIT 100")
  fun observeActivityLogs(): Flow<List<AdminActivityLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertActivityLog(log: AdminActivityLogEntity)

  // System Settings
  @Query("SELECT * FROM system_settings WHERE id = 1 LIMIT 1")
  fun observeSystemSettings(): Flow<SystemSettingEntity?>

  @Query("SELECT * FROM system_settings WHERE id = 1 LIMIT 1")
  suspend fun getSystemSettings(): SystemSettingEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSystemSettings(settings: SystemSettingEntity)
}
