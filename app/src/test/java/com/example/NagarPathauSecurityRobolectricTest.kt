package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.*
import com.example.data.repository.NagarPathauRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NagarPathauSecurityRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: NagarPathauDatabase
  private lateinit var sessionStore: SessionDataStore
  private lateinit var repo: NagarPathauRepository

  @Before
  fun setup() = runBlocking {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, NagarPathauDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    sessionStore = SessionDataStore(context)
    sessionStore.setLoggedInUserId(null)
    repo = NagarPathauRepository(context, db.dao(), sessionStore)
    repo.ensureSeeded()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun companyAdminQuickDemoBypassIsBlockedAndNonAdminsCannotCallAdminOps() = runBlocking {
    val quickAdmin = repo.quickDemoLogin("admin_super")
    assertTrue(quickAdmin.isFailure)
    assertTrue(quickAdmin.exceptionOrNull() is SecurityException)

    val quickStaff = repo.quickDemoLogin("staff_1")
    assertTrue(quickStaff.isFailure)
    assertTrue(quickStaff.exceptionOrNull() is SecurityException)

    // Customer signs in and attempts admin operation -> must fail with Access Denied
    val custLogin = repo.login("9848112233", "123456", setOf(UserRole.CUSTOMER))
    assertTrue(custLogin.isSuccess)
    val deniedVerify = repo.updateDriverVerification("drv_pending_1", DriverVerificationStatus.APPROVED, "")
    assertTrue(deniedVerify.isFailure)
    assertTrue(deniedVerify.exceptionOrNull() is SecurityException)

    // Customer cannot sign in via Admin portal
    val customerOnAdminPortal = repo.login("9848112233", "123456", setOf(UserRole.SUPER_ADMIN, UserRole.STAFF))
    assertTrue(customerOnAdminPortal.isFailure)
    assertTrue(customerOnAdminPortal.exceptionOrNull() is SecurityException)
  }

  @Test
  fun driverRegistrationMandatesAllDocumentsAndSupportsRejectResubmitApproveFlow() = runBlocking {
    // Missing bluebookPhotoUri must fail
    val missingDoc = repo.registerDriver(
      fullName = "Hari Tharu",
      phone = "9800112299",
      address = "Barbardiya-6",
      wardNumber = 6,
      password = "pass123",
      licenseNumber = "04-06-112233",
      vehicleCategory = VehicleCategory.BIKE.name,
      vehicleModel = "Honda Shine",
      vehiclePlate = "Lu 12 Pa 4567",
      photoUri = "file:///dummy_profile.jpg",
      documentUri = "file:///dummy_lic.jpg",
      bluebookPhotoUri = "",
      vehiclePhotoUri = "file:///dummy_veh.jpg",
    )
    assertTrue(missingDoc.isFailure)

    // Complete 4-photo registration succeeds with PENDING verification
    val completeReg = repo.registerDriver(
      fullName = "Hari Tharu",
      phone = "9800112299",
      address = "Barbardiya-6",
      wardNumber = 6,
      password = "pass123",
      licenseNumber = "04-06-112233",
      vehicleCategory = VehicleCategory.BIKE.name,
      vehicleModel = "Honda Shine",
      vehiclePlate = "Lu 12 Pa 4567",
      photoUri = "file:///dummy_profile.jpg",
      documentUri = "file:///dummy_lic.jpg",
      bluebookPhotoUri = "file:///dummy_bluebook.jpg",
      vehiclePhotoUri = "file:///dummy_veh.jpg",
    )
    assertTrue(completeReg.isSuccess)
    val newDriver = completeReg.getOrThrow()
    val pendingProfile = db.dao().getDriverProfile(newDriver.id)!!
    assertEquals(DriverVerificationStatus.PENDING.name, pendingProfile.verificationStatus)

    // Pending driver cannot go online
    val onlineBlocked = repo.toggleDriverOnline(newDriver.id, true)
    assertTrue(onlineBlocked.isFailure)

    // Admin signs in and rejects with reason
    val adminLogin = repo.login("superadmin@nagarpathau.np", "admin123", setOf(UserRole.SUPER_ADMIN, UserRole.STAFF))
    assertTrue(adminLogin.isSuccess)
    val rejectResult = repo.updateDriverVerification(
      newDriver.id,
      DriverVerificationStatus.REJECTED,
      "Bluebook number unreadable",
    )
    assertTrue(rejectResult.isSuccess)
    val rejectedProfile = db.dao().getDriverProfile(newDriver.id)!!
    assertEquals(DriverVerificationStatus.REJECTED.name, rejectedProfile.verificationStatus)
    assertEquals("Bluebook number unreadable", rejectedProfile.rejectionReason)

    // Driver resubmits corrected documents -> returns to PENDING
    val resubmit = repo.resubmitDriverDocuments(
      driverId = newDriver.id,
      licenseNumber = "04-06-112233",
      vehicleModel = "Honda Shine SP",
      vehiclePlate = "Lu 12 Pa 4567",
      photoUri = "file:///dummy_profile2.jpg",
      documentUri = "file:///dummy_lic2.jpg",
      bluebookPhotoUri = "file:///dummy_bluebook2.jpg",
      vehiclePhotoUri = "file:///dummy_veh2.jpg",
    )
    assertTrue(resubmit.isSuccess)
    assertEquals(DriverVerificationStatus.PENDING.name, db.dao().getDriverProfile(newDriver.id)!!.verificationStatus)

    // Admin approves
    assertTrue(repo.updateDriverVerification(newDriver.id, DriverVerificationStatus.APPROVED, "").isSuccess)
    assertEquals(DriverVerificationStatus.APPROVED.name, db.dao().getDriverProfile(newDriver.id)!!.verificationStatus)
  }

  @Test
  fun rideCreationBlocksOutsideBarbardiyaAndMatchesInsideOnly() = runBlocking {
    val customer = repo.quickDemoLogin("cust_1").getOrThrow()

    // Outside Barbardiya drop (Gulariya Bus Park) must be rejected
    val blockedRide = repo.createRideRequest(
      customer = customer,
      vehicleCategory = VehicleCategory.BIKE.name,
      pickupName = "Barbardiya Municipal Office (Ward 6)",
      pickupWard = 6,
      pickupLat = 28.2690,
      pickupLng = 81.3310,
      dropName = "Gulariya Bus Park",
      dropWard = 0,
      dropLat = 28.2060,
      dropLng = 81.3450,
      offeredFare = 150,
    )
    assertTrue(blockedRide.isFailure)

    // Valid ride inside Barbardiya succeeds
    val validRide = repo.createRideRequest(
      customer = customer,
      vehicleCategory = VehicleCategory.BIKE.name,
      pickupName = "Barbardiya Municipal Office (Ward 6)",
      pickupWard = 6,
      pickupLat = 28.2690,
      pickupLng = 81.3310,
      dropName = "Jayanagar Bazaar (Ward 2)",
      dropWard = 2,
      dropLat = 28.2790,
      dropLng = 81.2860,
      offeredFare = 130,
    )
    assertTrue(validRide.isSuccess)
    assertTrue(repo.allRides.first().any { it.id == validRide.getOrThrow().id })
  }
}
