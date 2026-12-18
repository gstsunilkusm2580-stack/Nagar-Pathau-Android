package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.geo.BarbardiyaBoundary
import com.example.core.geo.GeoPoint
import com.example.data.local.*
import com.example.ui.NagarPathauViewModel
import com.example.ui.navigation.AppRoutes
import com.example.ui.screens.admin.*
import com.example.ui.screens.auth.*
import com.example.ui.screens.customer.*
import com.example.ui.screens.driver.DriverHomeScreen
import com.example.ui.screens.driver.DriverProfileScreen
import com.example.ui.screens.driver.DriverVerificationStatusScreen
import com.example.ui.theme.NagarPathauTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      NagarPathauApp()
    }
  }
}

@Composable
private fun AdminRouteGuard(
  user: UserEntity?,
  navController: NavHostController,
  requireSuperAdmin: Boolean = false,
  content: @Composable () -> Unit,
) {
  val isCompanyAdmin = user != null && user.role in listOf(UserRole.SUPER_ADMIN.name, UserRole.STAFF.name)
  val authorized = isCompanyAdmin && (!requireSuperAdmin || user?.role == UserRole.SUPER_ADMIN.name)
  if (!authorized) {
    val msg = if (!isCompanyAdmin) {
      "Access Denied: Only authorized Company Administrators can open the Company Dashboard or administrative tools. Customers and drivers are strictly blocked."
    } else {
      "Access Denied: This operation requires Super Admin privileges."
    }
    AccessDeniedScreen(
      message = msg,
      onBackHome = {
        val target = when (user?.role) {
          UserRole.CUSTOMER.name -> AppRoutes.CUSTOMER_HOME
          UserRole.DRIVER.name -> AppRoutes.DRIVER_HOME
          UserRole.STAFF.name -> AppRoutes.ADMIN_DASHBOARD
          else -> AppRoutes.WELCOME
        }
        navController.navigate(target) { popUpTo(0) { inclusive = true } }
      },
      onGoAdminLogin = { navController.navigate(AppRoutes.ADMIN_LOGIN) },
    )
  } else {
    content()
  }
}

@Composable
fun NagarPathauApp(
  vm: NagarPathauViewModel = viewModel(),
) {
  val state by vm.uiState.collectAsStateWithLifecycle()
  val favorites by vm.favorites.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(state.statusMessage, state.errorMessage) {
    val msg = state.errorMessage ?: state.statusMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      vm.clearMessages()
    }
  }

  fun homeRouteFor(user: UserEntity?): String = when (user?.role) {
    UserRole.CUSTOMER.name -> AppRoutes.CUSTOMER_HOME
    UserRole.DRIVER.name -> AppRoutes.DRIVER_HOME
    UserRole.STAFF.name, UserRole.SUPER_ADMIN.name -> AppRoutes.ADMIN_DASHBOARD
    else -> AppRoutes.WELCOME
  }

  fun applyMapPoint(pt: GeoPoint, isPickup: Boolean) {
    val label = BarbardiyaBoundary.describeCoordinate(pt.lat, pt.lng, state.settings.allowedMunicipalitiesCsv)
    val ward = BarbardiyaBoundary.findNearestWardNumber(pt.lat, pt.lng)
    if (isPickup) {
      vm.updateDraftPickup(label, ward, pt.lat, pt.lng)
    } else {
      vm.updateDraftDrop(label, ward, pt.lat, pt.lng)
    }
  }

  NagarPathauTheme(darkTheme = state.darkMode) {
    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
      modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        NavHost(navController = navController, startDestination = AppRoutes.SPLASH) {
          // 1. Splash Screen
          composable(AppRoutes.SPLASH) {
            SplashScreen(
              isReady = state.isReady,
              currentUser = state.currentUser,
              language = state.language,
              onFinished = { user ->
                val target = homeRouteFor(user)
                navController.navigate(target) {
                  popUpTo(AppRoutes.SPLASH) { inclusive = true }
                }
              },
            )
          }

          // 2. Welcome Screen (No Admin demo shortcut; Company Admin requires authentication)
          composable(AppRoutes.WELCOME) {
            WelcomeScreen(
              language = state.language,
              onLanguageChange = vm::setLanguage,
              onCustomerClick = { navController.navigate(AppRoutes.CUSTOMER_LOGIN) },
              onDriverClick = { navController.navigate(AppRoutes.DRIVER_LOGIN) },
              onAdminClick = { navController.navigate(AppRoutes.ADMIN_LOGIN) },
              onQuickDemoCustomer = {
                vm.quickDemoLogin("cust_1") {
                  navController.navigate(AppRoutes.CUSTOMER_HOME) {
                    popUpTo(AppRoutes.WELCOME) { inclusive = true }
                  }
                }
              },
              onQuickDemoDriver = {
                vm.quickDemoLogin("drv_bike_1") {
                  navController.navigate(AppRoutes.DRIVER_HOME) {
                    popUpTo(AppRoutes.WELCOME) { inclusive = true }
                  }
                }
              },
            )
          }

          // 3. Customer Login
          composable(AppRoutes.CUSTOMER_LOGIN) {
            CustomerLoginScreen(
              language = state.language,
              errorMessage = state.errorMessage,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onLogin = { phone, pass ->
                vm.login(phone, pass, setOf(UserRole.CUSTOMER)) {
                  navController.navigate(AppRoutes.CUSTOMER_HOME) {
                    popUpTo(AppRoutes.WELCOME) { inclusive = true }
                  }
                }
              },
              onGoRegister = { navController.navigate(AppRoutes.CUSTOMER_REGISTER) },
              onQuickDemo = {
                vm.quickDemoLogin("cust_1") {
                  navController.navigate(AppRoutes.CUSTOMER_HOME) {
                    popUpTo(AppRoutes.WELCOME) { inclusive = true }
                  }
                }
              },
            )
          }

          // 4. Customer Registration
          composable(AppRoutes.CUSTOMER_REGISTER) {
            CustomerRegisterScreen(
              language = state.language,
              errorMessage = state.errorMessage,
              otpRequired = state.settings.otpRequired,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onRegister = { name, phone, addr, ward, pass, conf, photo ->
                vm.registerCustomer(name, phone, addr, ward, pass, conf, photo) {
                  navController.navigate(AppRoutes.CUSTOMER_HOME) {
                    popUpTo(AppRoutes.WELCOME) { inclusive = true }
                  }
                }
              },
            )
          }

          // 5. Driver Login
          composable(AppRoutes.DRIVER_LOGIN) {
            DriverLoginScreen(
              language = state.language,
              errorMessage = state.errorMessage,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onLogin = { phone, pass ->
                vm.login(phone, pass, setOf(UserRole.DRIVER)) {
                  navController.navigate(AppRoutes.DRIVER_HOME) {
                    popUpTo(AppRoutes.WELCOME) { inclusive = true }
                  }
                }
              },
              onGoRegister = { navController.navigate(AppRoutes.DRIVER_REGISTER) },
              onQuickBikeDemo = {
                vm.quickDemoLogin("drv_bike_1") {
                  navController.navigate(AppRoutes.DRIVER_HOME) {
                    popUpTo(AppRoutes.WELCOME) { inclusive = true }
                  }
                }
              },
              onQuickAutoDemo = {
                vm.quickDemoLogin("drv_auto_1") {
                  navController.navigate(AppRoutes.DRIVER_HOME) {
                    popUpTo(AppRoutes.WELCOME) { inclusive = true }
                  }
                }
              },
            )
          }

          // 6. Driver Registration (Mandatory 4 photos + vehicle verification)
          composable(AppRoutes.DRIVER_REGISTER) {
            DriverRegisterScreen(
              language = state.language,
              errorMessage = state.errorMessage,
              enabledCategoriesCsv = state.settings.enabledVehicleCategoriesCsv,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onRegister = { name, phone, addr, ward, pass, lic, cat, model, plate, photo, doc, bluebook, vehicle ->
                vm.registerDriver(
                  fullName = name,
                  phone = phone,
                  address = addr,
                  wardNumber = ward,
                  password = pass,
                  licenseNumber = lic,
                  vehicleCategory = cat,
                  vehicleModel = model,
                  vehiclePlate = plate,
                  photoUri = photo,
                  documentUri = doc,
                  bluebookPhotoUri = bluebook,
                  vehiclePhotoUri = vehicle,
                ) {
                  navController.navigate(AppRoutes.DRIVER_HOME) {
                    popUpTo(AppRoutes.WELCOME) { inclusive = true }
                  }
                }
              },
            )
          }

          // 23. Company Admin Login (Password required; no public signup or quick bypass)
          composable(AppRoutes.ADMIN_LOGIN) {
            AdminLoginScreen(
              language = state.language,
              errorMessage = state.errorMessage,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onLogin = { emailOrPhone, pass ->
                vm.login(emailOrPhone, pass, setOf(UserRole.SUPER_ADMIN, UserRole.STAFF)) {
                  navController.navigate(AppRoutes.ADMIN_DASHBOARD) {
                    popUpTo(AppRoutes.WELCOME) { inclusive = true }
                  }
                }
              },
            )
          }

          // 7. Customer Home Screen
          composable(AppRoutes.CUSTOMER_HOME) {
            val user = state.currentUser
            if (user == null || user.role != UserRole.CUSTOMER.name) {
              LaunchedEffect(Unit) { navController.navigate(AppRoutes.WELCOME) }
            } else {
              val myActive = state.rides.firstOrNull {
                it.customerId == user.id && it.status !in listOf(RideStatus.COMPLETED.name, RideStatus.CANCELLED.name)
              }
              val unread = state.notifications.count {
                !it.isRead && (it.targetUserId == "ALL" || it.targetUserId == user.id)
              }
              CustomerHomeScreen(
                language = state.language,
                user = user,
                draft = state.bookingDraft,
                settings = state.settings,
                activeRide = myActive,
                favorites = favorites,
                unreadNotifications = unread,
                onLanguageChange = vm::setLanguage,
                onSelectBike = {
                  vm.updateDraftVehicle(VehicleCategory.BIKE.name)
                  navController.navigate(AppRoutes.BIKE_BOOKING)
                },
                onSelectAuto = {
                  vm.updateDraftVehicle(VehicleCategory.AUTO.name)
                  navController.navigate(AppRoutes.AUTO_BOOKING)
                },
                onPickFavorite = { fav ->
                  vm.updateDraftDrop(fav.addressName, fav.wardNumber, fav.lat, fav.lng)
                  navController.navigate(AppRoutes.BIKE_BOOKING)
                },
                onOpenActiveRide = { r ->
                  vm.selectRide(r.id)
                  if (r.status in listOf(RideStatus.REQUESTED.name, RideStatus.NEGOTIATING.name)) {
                    navController.navigate(AppRoutes.FARE_NEGOTIATION)
                  } else {
                    navController.navigate(AppRoutes.LIVE_TRACKING)
                  }
                },
                onOpenHistory = { navController.navigate(AppRoutes.RIDE_HISTORY) },
                onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                onOpenSupport = { navController.navigate(AppRoutes.CUSTOMER_SUPPORT) },
                onOpenProfile = { navController.navigate(AppRoutes.CUSTOMER_PROFILE) },
                onLogout = {
                  vm.logout {
                    navController.navigate(AppRoutes.WELCOME) {
                      popUpTo(0) { inclusive = true }
                    }
                  }
                },
              )
            }
          }

          // 9. Bike Booking Screen
          composable(AppRoutes.BIKE_BOOKING) {
            VehicleBookingScreen(
              vehicleCategory = VehicleCategory.BIKE.name,
              language = state.language,
              draft = state.bookingDraft,
              settings = state.settings,
              errorMessage = state.errorMessage,
              statusMessage = state.statusMessage,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onSelectPickupScreen = { navController.navigate(AppRoutes.PICKUP_LOCATION) },
              onSelectDropScreen = { navController.navigate(AppRoutes.DROP_LOCATION) },
              onUseCurrentGps = vm::useCurrentGpsForPickup,
              onSetPickupPoint = { pt -> applyMapPoint(pt, isPickup = true) },
              onSetDropPoint = { pt -> applyMapPoint(pt, isPickup = false) },
              onConfirmBothLocations = vm::confirmBothLocations,
              onFareChange = vm::updateDraftFare,
              onSendRideRequest = {
                vm.sendRideRequest { navController.navigate(AppRoutes.DRIVER_SEARCH) }
              },
            )
          }

          // 10. Auto Booking Screen
          composable(AppRoutes.AUTO_BOOKING) {
            VehicleBookingScreen(
              vehicleCategory = VehicleCategory.AUTO.name,
              language = state.language,
              draft = state.bookingDraft,
              settings = state.settings,
              errorMessage = state.errorMessage,
              statusMessage = state.statusMessage,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onSelectPickupScreen = { navController.navigate(AppRoutes.PICKUP_LOCATION) },
              onSelectDropScreen = { navController.navigate(AppRoutes.DROP_LOCATION) },
              onUseCurrentGps = vm::useCurrentGpsForPickup,
              onSetPickupPoint = { pt -> applyMapPoint(pt, isPickup = true) },
              onSetDropPoint = { pt -> applyMapPoint(pt, isPickup = false) },
              onConfirmBothLocations = vm::confirmBothLocations,
              onFareChange = vm::updateDraftFare,
              onSendRideRequest = {
                vm.sendRideRequest { navController.navigate(AppRoutes.DRIVER_SEARCH) }
              },
            )
          }

          // 11. Pickup Location Screen
          composable(AppRoutes.PICKUP_LOCATION) {
            LocationPickerScreen(
              isPickup = true,
              language = state.language,
              draft = state.bookingDraft,
              settings = state.settings,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onUseCurrentGps = vm::useCurrentGpsForPickup,
              onSelectLandmark = { lm, forPickup -> vm.selectLandmark(lm, isPickup = forPickup) },
              onSetPickupPoint = { pt -> applyMapPoint(pt, isPickup = true) },
              onSetDropPoint = { pt -> applyMapPoint(pt, isPickup = false) },
              onConfirmBothLocations = vm::confirmBothLocations,
            )
          }

          // 12. Drop Location Screen
          composable(AppRoutes.DROP_LOCATION) {
            LocationPickerScreen(
              isPickup = false,
              language = state.language,
              draft = state.bookingDraft,
              settings = state.settings,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onUseCurrentGps = vm::useCurrentGpsForPickup,
              onSelectLandmark = { lm, forPickup -> vm.selectLandmark(lm, isPickup = forPickup) },
              onSetPickupPoint = { pt -> applyMapPoint(pt, isPickup = true) },
              onSetDropPoint = { pt -> applyMapPoint(pt, isPickup = false) },
              onConfirmBothLocations = vm::confirmBothLocations,
            )
          }

          // 14. Driver Search Screen
          composable(AppRoutes.DRIVER_SEARCH) {
            val ride = state.rides.firstOrNull { it.id == state.selectedRideId }
            val offers = state.offers.filter { it.rideId == state.selectedRideId && it.status == "PENDING" }
            DriverSearchAndNegotiationScreen(
              isSearchMode = true,
              language = state.language,
              ride = ride,
              offers = offers,
              settings = state.settings,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onOpenNegotiation = { navController.navigate(AppRoutes.FARE_NEGOTIATION) },
              onConfirmOffer = { off ->
                if (ride != null) {
                  vm.confirmOffer(ride.id, off) {
                    navController.navigate(AppRoutes.LIVE_TRACKING) {
                      popUpTo(AppRoutes.CUSTOMER_HOME)
                    }
                  }
                }
              },
              onCancelRide = { reason ->
                ride?.let { vm.updateRideStatus(it.id, RideStatus.CANCELLED, reason) }
                navController.popBackStack(AppRoutes.CUSTOMER_HOME, inclusive = false)
              },
            )
          }

          // 13. Fare Negotiation Screen
          composable(AppRoutes.FARE_NEGOTIATION) {
            val ride = state.rides.firstOrNull { it.id == state.selectedRideId }
            val offers = state.offers.filter { it.rideId == state.selectedRideId && it.status == "PENDING" }
            DriverSearchAndNegotiationScreen(
              isSearchMode = false,
              language = state.language,
              ride = ride,
              offers = offers,
              settings = state.settings,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onOpenNegotiation = {},
              onConfirmOffer = { off ->
                if (ride != null) {
                  vm.confirmOffer(ride.id, off) {
                    navController.navigate(AppRoutes.LIVE_TRACKING) {
                      popUpTo(AppRoutes.CUSTOMER_HOME)
                    }
                  }
                }
              },
              onCancelRide = { reason ->
                ride?.let { vm.updateRideStatus(it.id, RideStatus.CANCELLED, reason) }
                navController.popBackStack(AppRoutes.CUSTOMER_HOME, inclusive = false)
              },
            )
          }

          // 15. Live Tracking Screen
          composable(AppRoutes.LIVE_TRACKING) {
            val ride = state.rides.firstOrNull { it.id == state.selectedRideId }
            val drv = state.users.firstOrNull { it.id == ride?.driverId }
            val drvProf = state.driverProfiles.firstOrNull { it.userId == ride?.driverId }
            LiveTrackingAndDetailsScreen(
              isDetailsOnly = false,
              language = state.language,
              ride = ride,
              driver = drv,
              driverProfile = drvProf,
              settings = state.settings,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onOpenPayment = { navController.navigate(AppRoutes.PAYMENT) },
              onOpenDetails = { navController.navigate(AppRoutes.RIDE_DETAILS) },
              onCancelRide = { reason ->
                ride?.let { vm.updateRideStatus(it.id, RideStatus.CANCELLED, reason) }
                navController.popBackStack(AppRoutes.CUSTOMER_HOME, inclusive = false)
              },
              onSimulateProgress = { st -> ride?.let { vm.updateRideStatus(it.id, st) } },
              onRateDriver = { stars, rev -> ride?.let { vm.submitRating(it.id, true, stars, rev) } },
            )
          }

          // 16. Ride Details Screen
          composable(AppRoutes.RIDE_DETAILS) {
            val ride = state.rides.firstOrNull { it.id == state.selectedRideId }
            val drv = state.users.firstOrNull { it.id == ride?.driverId }
            val drvProf = state.driverProfiles.firstOrNull { it.userId == ride?.driverId }
            LiveTrackingAndDetailsScreen(
              isDetailsOnly = true,
              language = state.language,
              ride = ride,
              driver = drv,
              driverProfile = drvProf,
              settings = state.settings,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onOpenPayment = { navController.navigate(AppRoutes.PAYMENT) },
              onOpenDetails = {},
              onCancelRide = { reason -> ride?.let { vm.updateRideStatus(it.id, RideStatus.CANCELLED, reason) } },
              onSimulateProgress = { st -> ride?.let { vm.updateRideStatus(it.id, st) } },
              onRateDriver = { stars, rev -> ride?.let { vm.submitRating(it.id, true, stars, rev) } },
            )
          }

          // 17. Payment Screen
          composable(AppRoutes.PAYMENT) {
            val ride = state.rides.firstOrNull { it.id == state.selectedRideId }
            PaymentScreen(
              language = state.language,
              ride = ride,
              settings = state.settings,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onPay = { method, ref ->
                ride?.let {
                  vm.payRide(it.id, method, ref) {
                    navController.popBackStack()
                  }
                }
              },
            )
          }

          // 18. Ride History Screen
          composable(AppRoutes.RIDE_HISTORY) {
            val user = state.currentUser
            val myRides = state.rides.filter {
              user == null || it.customerId == user.id || it.driverId == user.id
            }
            RideHistoryScreen(
              language = state.language,
              rides = myRides,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onSelectRide = { r ->
                vm.selectRide(r.id)
                navController.navigate(AppRoutes.RIDE_DETAILS)
              },
            )
          }

          // 19. Customer Profile
          composable(AppRoutes.CUSTOMER_PROFILE) {
            val user = state.currentUser
            if (user != null) {
              CustomerProfileScreen(
                language = state.language,
                user = user,
                favorites = favorites,
                onLanguageChange = vm::setLanguage,
                onBack = { navController.popBackStack() },
                onSaveProfile = vm::updateProfile,
                onAddFavorite = vm::addFavorite,
                onDeleteFavorite = vm::deleteFavorite,
                onLogout = {
                  vm.logout {
                    navController.navigate(AppRoutes.WELCOME) { popUpTo(0) { inclusive = true } }
                  }
                },
              )
            }
          }

          // 21. Notifications Screen
          composable(AppRoutes.NOTIFICATIONS) {
            val user = state.currentUser
            val list = state.notifications.filter {
              user == null || it.targetUserId == "ALL" || it.targetUserId == user.id || it.roleFilter == user.role
            }
            NotificationsScreen(
              language = state.language,
              notifications = list,
              onLanguageChange = vm::setLanguage,
              onBack = { navController.popBackStack() },
              onMarkRead = vm::markNotificationRead,
            )
          }

          // 22. Customer / Driver Support Screen
          composable(AppRoutes.CUSTOMER_SUPPORT) {
            val user = state.currentUser
            if (user != null) {
              val myComplaints = state.complaints.filter { it.reporterId == user.id }
              SupportAndComplaintsScreen(
                language = state.language,
                user = user,
                complaints = myComplaints,
                settings = state.settings,
                onLanguageChange = vm::setLanguage,
                onBack = { navController.popBackStack() },
                onSubmitComplaint = vm::submitComplaint,
              )
            }
          }

          // 8. Driver Home Screen (Blocked to Pending/Rejected drivers -> routes to Verification Status / Resubmission)
          composable(AppRoutes.DRIVER_HOME) {
            val user = state.currentUser
            val prof = state.currentDriverProfile
            if (user == null || user.role != UserRole.DRIVER.name) {
              LaunchedEffect(Unit) { navController.navigate(AppRoutes.WELCOME) }
            } else if (prof == null || prof.verificationStatus != DriverVerificationStatus.APPROVED.name) {
              if (prof != null) {
                DriverVerificationStatusScreen(
                  language = state.language,
                  user = user,
                  profile = prof,
                  errorMessage = state.errorMessage,
                  statusMessage = state.statusMessage,
                  onLanguageChange = vm::setLanguage,
                  onResubmit = vm::resubmitDriverDocuments,
                  onLogout = {
                    vm.logout {
                      navController.navigate(AppRoutes.WELCOME) { popUpTo(0) { inclusive = true } }
                    }
                  },
                )
              }
            } else {
              val unread = state.notifications.count {
                !it.isRead && (it.targetUserId == user.id || it.roleFilter in listOf("ALL", "DRIVER"))
              }
              DriverHomeScreen(
                language = state.language,
                user = user,
                profile = prof,
                rides = state.rides,
                settings = state.settings,
                unreadNotifications = unread,
                errorMessage = state.errorMessage,
                statusMessage = state.statusMessage,
                onLanguageChange = vm::setLanguage,
                onToggleOnline = vm::toggleDriverOnline,
                onAcceptRide = { r -> vm.driverAcceptRide(r.id) {} },
                onSendCounterOffer = { r, fare, msg -> vm.driverSendCounterOffer(r.id, fare, msg) },
                onUpdateRideStatus = vm::updateRideStatus,
                onRateCustomer = { rideId, stars, rev -> vm.submitRating(rideId, false, stars, rev) },
                onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                onOpenSupport = { navController.navigate(AppRoutes.CUSTOMER_SUPPORT) },
                onOpenHistory = { navController.navigate(AppRoutes.RIDE_HISTORY) },
                onOpenProfile = { navController.navigate(AppRoutes.DRIVER_PROFILE) },
                onLogout = {
                  vm.logout {
                    navController.navigate(AppRoutes.WELCOME) { popUpTo(0) { inclusive = true } }
                  }
                },
              )
            }
          }

          // 20. Driver Profile
          composable(AppRoutes.DRIVER_PROFILE) {
            val user = state.currentUser
            if (user != null) {
              val myComms = state.commissionRecords.filter { it.driverId == user.id }
              DriverProfileScreen(
                language = state.language,
                user = user,
                profile = state.currentDriverProfile,
                commissionRecords = myComms,
                settings = state.settings,
                onLanguageChange = vm::setLanguage,
                onBack = { navController.popBackStack() },
                onSaveProfile = vm::updateProfile,
                onLogout = {
                  vm.logout {
                    navController.navigate(AppRoutes.WELCOME) { popUpTo(0) { inclusive = true } }
                  }
                },
              )
            }
          }

          // 24. Admin Dashboard (RBAC Guarded)
          composable(AppRoutes.ADMIN_DASHBOARD) {
            AdminRouteGuard(user = state.currentUser, navController = navController) {
              AdminDashboardScreen(
                state = state,
                onLanguageChange = vm::setLanguage,
                onOpenDrivers = { navController.navigate(AppRoutes.DRIVER_MANAGEMENT) },
                onOpenCustomers = { navController.navigate(AppRoutes.CUSTOMER_MANAGEMENT) },
                onOpenRides = { navController.navigate(AppRoutes.RIDE_MANAGEMENT) },
                onOpenAccounting = { navController.navigate(AppRoutes.ACCOUNTING_DASHBOARD) },
                onOpenReports = { navController.navigate(AppRoutes.REPORTS) },
                onOpenStaff = { navController.navigate(AppRoutes.STAFF_MANAGEMENT) },
                onOpenSettings = { navController.navigate(AppRoutes.SYSTEM_SETTINGS) },
                onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                onLogout = {
                  vm.logout {
                    navController.navigate(AppRoutes.WELCOME) { popUpTo(0) { inclusive = true } }
                  }
                },
              )
            }
          }

          // 25. Driver Management (RBAC Guarded)
          composable(AppRoutes.DRIVER_MANAGEMENT) {
            AdminRouteGuard(user = state.currentUser, navController = navController) {
              DriverManagementScreen(
                language = state.language,
                users = state.users,
                profiles = state.driverProfiles,
                settings = state.settings,
                onLanguageChange = vm::setLanguage,
                onBack = { navController.popBackStack() },
                onVerifyDriver = vm::verifyDriver,
                onToggleBlock = vm::toggleBlockUser,
                onCollectCommission = vm::collectCommission,
              )
            }
          }

          // 26. Customer Management (RBAC Guarded)
          composable(AppRoutes.CUSTOMER_MANAGEMENT) {
            AdminRouteGuard(user = state.currentUser, navController = navController) {
              CustomerManagementScreen(
                language = state.language,
                users = state.users,
                rides = state.rides,
                onLanguageChange = vm::setLanguage,
                onBack = { navController.popBackStack() },
                onToggleBlock = vm::toggleBlockUser,
              )
            }
          }

          // 27. Ride Management (RBAC Guarded)
          composable(AppRoutes.RIDE_MANAGEMENT) {
            AdminRouteGuard(user = state.currentUser, navController = navController) {
              RideManagementScreen(
                language = state.language,
                rides = state.rides,
                onLanguageChange = vm::setLanguage,
                onBack = { navController.popBackStack() },
                onCancelRide = vm::adminCancelRide,
              )
            }
          }

          // 28. Accounting Dashboard (RBAC Guarded)
          composable(AppRoutes.ACCOUNTING_DASHBOARD) {
            AdminRouteGuard(user = state.currentUser, navController = navController) {
              AccountingDashboardScreen(
                language = state.language,
                accounting = state.accounting,
                payments = state.payments,
                expenses = state.expenses,
                commissionRecords = state.commissionRecords,
                isSuperAdmin = state.currentUser?.role == UserRole.SUPER_ADMIN.name,
                onLanguageChange = vm::setLanguage,
                onBack = { navController.popBackStack() },
                onRecordExpense = vm::recordExpense,
                onRefundPayment = vm::refundPayment,
              )
            }
          }

          // 29. Reports Screen (RBAC Guarded)
          composable(AppRoutes.REPORTS) {
            AdminRouteGuard(user = state.currentUser, navController = navController) {
              ReportsScreen(
                language = state.language,
                users = state.users,
                profiles = state.driverProfiles,
                rides = state.rides,
                accounting = state.accounting,
                onLanguageChange = vm::setLanguage,
                onBack = { navController.popBackStack() },
              )
            }
          }

          // 30. Staff Management & Complaints & Logs (RBAC Guarded)
          composable(AppRoutes.STAFF_MANAGEMENT) {
            AdminRouteGuard(user = state.currentUser, navController = navController) {
              StaffAndComplaintsScreen(
                language = state.language,
                currentUser = state.currentUser,
                users = state.users,
                staffPermissions = state.staffPermissions,
                complaints = state.complaints,
                activityLogs = state.activityLogs,
                onLanguageChange = vm::setLanguage,
                onBack = { navController.popBackStack() },
                onCreateStaff = vm::createStaffAccount,
                onUpdatePermission = vm::updateStaffPermission,
                onRespondComplaint = vm::respondComplaint,
                onBroadcastNotice = vm::broadcastNotification,
              )
            }
          }

          // 31. System Settings (RBAC Guarded - Super Admin)
          composable(AppRoutes.SYSTEM_SETTINGS) {
            AdminRouteGuard(user = state.currentUser, navController = navController, requireSuperAdmin = true) {
              SystemSettingsScreen(
                language = state.language,
                settings = state.settings,
                isSuperAdmin = state.currentUser?.role == UserRole.SUPER_ADMIN.name,
                onLanguageChange = vm::setLanguage,
                onBack = { navController.popBackStack() },
                onSaveSettings = vm::saveSystemSettings,
              )
            }
          }
        }
      }
    }
  }
}
