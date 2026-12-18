package com.example.ui.screens.driver

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.geo.GeoPoint
import com.example.core.geo.LocationHelper
import com.example.core.localization.AppLanguage
import com.example.core.localization.AppStrings
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.screens.auth.DocPreviewTile
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandSaffron

@Composable
fun DriverVerificationStatusScreen(
  language: AppLanguage,
  user: UserEntity,
  profile: DriverProfileEntity,
  errorMessage: String?,
  statusMessage: String?,
  onLanguageChange: (AppLanguage) -> Unit,
  onResubmit: (
    licenseNumber: String,
    vehicleModel: String,
    vehiclePlate: String,
    photoUri: String,
    documentUri: String,
    bluebookPhotoUri: String,
    vehiclePhotoUri: String,
  ) -> Unit,
  onLogout: () -> Unit,
) {
  val isRejected = profile.verificationStatus == DriverVerificationStatus.REJECTED.name

  var licenseNumber by remember(profile) { mutableStateOf(profile.licenseNumber) }
  var vehicleModel by remember(profile) { mutableStateOf(profile.vehicleModel) }
  var vehiclePlate by remember(profile) { mutableStateOf(profile.vehiclePlate) }
  var photoUri by remember(user) { mutableStateOf(user.photoUri) }
  var documentUri by remember(profile) { mutableStateOf(profile.documentUri) }
  var bluebookUri by remember(profile) { mutableStateOf(profile.bluebookPhotoUri) }
  var vehicleUri by remember(profile) { mutableStateOf(profile.vehiclePhotoUri) }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (isRejected) "Application Rejected" else "Pending Verification",
        subtitle = "${profile.vehicleCategory} Partner • ${user.fullName}",
        language = language,
        onLanguageChange = onLanguageChange,
        actions = {
          IconButton(onClick = onLogout, modifier = Modifier.testTag("driver_pending_logout")) {
            Icon(Icons.Filled.Logout, contentDescription = "Sign Out")
          }
        },
      )
    },
  ) { pad ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(pad)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
          containerColor = if (isRejected) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        ),
        modifier = Modifier.fillMaxWidth().testTag("driver_verification_banner"),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              imageVector = if (isRejected) Icons.Filled.ErrorOutline else Icons.Filled.HourglassTop,
              contentDescription = null,
              tint = if (isRejected) BrandCrimson else BrandSaffron,
            )
            Text(
              text = if (isRejected) "Verification Rejected — Resubmission Required" else "Account Status: Pending Verification",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = if (isRejected) BrandCrimson else MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
          Text(
            text = if (isRejected) {
              "Reason from Company Admin: ${profile.rejectionReason.ifBlank { "Please provide clearer vehicle & licence documents." }}"
            } else {
              "Your ${profile.vehicleCategory} registration (${profile.vehiclePlate}) is waiting for Company Administrator verification. You will be able to access the active Driver Dashboard once approved."
            },
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }

      if (!errorMessage.isNullOrBlank()) {
        Text(errorMessage, color = BrandCrimson, fontWeight = FontWeight.SemiBold)
      }
      if (!statusMessage.isNullOrBlank()) {
        Text(statusMessage, color = BrandEmerald, fontWeight = FontWeight.SemiBold)
      }

      Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Submitted Document Previews", fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            DocPreviewTile("Profile", photoUri, Modifier.weight(1f))
            DocPreviewTile("Licence", documentUri, Modifier.weight(1f))
            DocPreviewTile("Bluebook", bluebookUri, Modifier.weight(1f))
            DocPreviewTile("Vehicle", vehicleUri, Modifier.weight(1f))
          }
        }
      }

      if (isRejected) {
        Text("Correct & Resubmit Documents", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = licenseNumber, onValueChange = { licenseNumber = it }, label = { Text("Driving Licence Number *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = vehicleModel, onValueChange = { vehicleModel = it }, label = { Text("Vehicle Model *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = vehiclePlate, onValueChange = { vehiclePlate = it }, label = { Text("Vehicle Number Plate *") }, modifier = Modifier.fillMaxWidth())
        PhotoPickerField(label = "1. Driver Profile Photo *", photoUri = photoUri, onPhotoPicked = { photoUri = it })
        PhotoPickerField(label = "2. Driving Licence Photo *", photoUri = documentUri, onPhotoPicked = { documentUri = it })
        PhotoPickerField(label = "3. Vehicle Bluebook Photo *", photoUri = bluebookUri, onPhotoPicked = { bluebookUri = it })
        PhotoPickerField(label = "4. Vehicle Photo *", photoUri = vehicleUri, onPhotoPicked = { vehicleUri = it })

        Button(
          onClick = {
            onResubmit(licenseNumber, vehicleModel, vehiclePlate, photoUri, documentUri, bluebookUri, vehicleUri)
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("driver_resubmit_btn"),
        ) {
          Text("Resubmit Documents for Approval", fontWeight = FontWeight.Bold)
        }
      }

      OutlinedButton(
        onClick = onLogout,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandCrimson),
        modifier = Modifier.fillMaxWidth(),
      ) { Text("Sign Out") }
    }
  }
}

@Composable
fun DriverHomeScreen(
  language: AppLanguage,
  user: UserEntity,
  profile: DriverProfileEntity?,
  rides: List<RideEntity>,
  settings: SystemSettingEntity,
  unreadNotifications: Int,
  errorMessage: String?,
  statusMessage: String?,
  onLanguageChange: (AppLanguage) -> Unit,
  onToggleOnline: (Boolean) -> Unit,
  onAcceptRide: (RideEntity) -> Unit,
  onSendCounterOffer: (RideEntity, Int, String) -> Unit,
  onUpdateRideStatus: (String, RideStatus, String) -> Unit,
  onRateCustomer: (String, Int, String) -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenSupport: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenProfile: () -> Unit,
  onLogout: () -> Unit,
) {
  val context = LocalContext.current
  var counterRide by remember { mutableStateOf<RideEntity?>(null) }
  var counterFare by remember { mutableStateOf("") }
  var counterMsg by remember { mutableStateOf("") }
  var cancelRideId by remember { mutableStateOf<String?>(null) }
  var cancelReason by remember { mutableStateOf("") }
  var ratingRideId by remember { mutableStateOf<String?>(null) }
  var ratingStars by remember { mutableIntStateOf(5) }
  var ratingText by remember { mutableStateOf("") }

  if (counterRide != null) {
    AlertDialog(
      onDismissRequest = { counterRide = null },
      title = { Text("Negotiate Fare (${counterRide!!.pickupName})") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Customer offered NPR ${counterRide!!.customerOfferFare} (${counterRide!!.distanceKm} km)")
          OutlinedTextField(
            value = counterFare,
            onValueChange = { counterFare = it.filter { c -> c.isDigit() } },
            label = { Text("Your Counter Fare (NPR)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = counterMsg,
            onValueChange = { counterMsg = it },
            label = { Text("Note to Customer") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          val amt = counterFare.toIntOrNull() ?: counterRide!!.customerOfferFare
          onSendCounterOffer(counterRide!!, amt, counterMsg)
          counterRide = null
        }) { Text("Send Offer") }
      },
      dismissButton = { TextButton(onClick = { counterRide = null }) { Text("Cancel") } },
    )
  }

  if (cancelRideId != null) {
    AlertDialog(
      onDismissRequest = { cancelRideId = null },
      title = { Text("Cancel Ride With Reason") },
      text = {
        OutlinedTextField(
          value = cancelReason,
          onValueChange = { cancelReason = it },
          label = { Text("Reason (required)") },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateRideStatus(cancelRideId!!, RideStatus.CANCELLED, cancelReason.ifBlank { "Driver cancelled" })
            cancelRideId = null
            cancelReason = ""
          },
          colors = ButtonDefaults.buttonColors(containerColor = BrandCrimson),
        ) { Text("Cancel Ride") }
      },
      dismissButton = { TextButton(onClick = { cancelRideId = null }) { Text("Back") } },
    )
  }

  if (ratingRideId != null) {
    AlertDialog(
      onDismissRequest = { ratingRideId = null },
      title = { Text("Rate Customer") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          StarRatingBar(rating = ratingStars, onRatingSelected = { ratingStars = it })
          OutlinedTextField(value = ratingText, onValueChange = { ratingText = it }, label = { Text("Feedback") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          onRateCustomer(ratingRideId!!, ratingStars, ratingText)
          ratingRideId = null
          ratingText = ""
        }) { Text("Submit") }
      },
      dismissButton = { TextButton(onClick = { ratingRideId = null }) { Text("Skip") } },
    )
  }

  val myActiveRide = rides.firstOrNull {
    it.driverId == user.id && it.status in listOf(
      RideStatus.CONFIRMED.name, RideStatus.DRIVER_ARRIVED.name, RideStatus.IN_PROGRESS.name,
    )
  }
  val incomingRequests = rides.filter {
    it.vehicleCategory == (profile?.vehicleCategory ?: VehicleCategory.BIKE.name) &&
      it.status in listOf(RideStatus.REQUESTED.name, RideStatus.NEGOTIATING.name)
  }
  val unratedCompleted = rides.firstOrNull {
    it.driverId == user.id && it.status == RideStatus.COMPLETED.name && it.driverRatedCustomer == null
  }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (language == AppLanguage.NE) "चालक ड्यासबोर्ड" else "Driver Partner",
        subtitle = "${profile?.vehicleCategory ?: "BIKE"} • ${profile?.vehiclePlate ?: ""}",
        language = language,
        onLanguageChange = onLanguageChange,
        actions = {
          IconButton(onClick = onOpenNotifications) {
            BadgedBox(badge = { if (unreadNotifications > 0) Badge { Text("$unreadNotifications") } }) {
              Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
            }
          }
          IconButton(onClick = onLogout) {
            Icon(Icons.Filled.Logout, contentDescription = "Sign Out")
          }
        },
      )
    },
    bottomBar = {
      NavigationBar {
        NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Filled.Home, null) }, label = { Text("Dispatch") })
        NavigationBarItem(selected = false, onClick = onOpenHistory, icon = { Icon(Icons.Filled.History, null) }, label = { Text("Trips") })
        NavigationBarItem(selected = false, onClick = onOpenSupport, icon = { Icon(Icons.Filled.SupportAgent, null) }, label = { Text("Support") })
        NavigationBarItem(selected = false, onClick = onOpenProfile, icon = { Icon(Icons.Filled.AccountCircle, null) }, label = { Text("Profile") })
      }
    },
  ) { pad ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(pad),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (!errorMessage.isNullOrBlank()) {
        item {
          Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(12.dp)) {
            Text(errorMessage, color = BrandCrimson, modifier = Modifier.padding(12.dp))
          }
        }
      }
      if (!statusMessage.isNullOrBlank()) {
        item {
          Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
            Text(statusMessage, color = BrandEmerald, modifier = Modifier.padding(12.dp))
          }
        }
      }

      item {
        val isOnline = profile?.isOnline == true
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (isOnline) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
              Text(
                text = if (isOnline) AppStrings.goOnline.get(language) else AppStrings.goOffline.get(language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Verified Partner • ★ ${user.ratingAvg}",
                style = MaterialTheme.typography.bodyMedium,
                color = BrandEmerald,
              )
            }
            Switch(
              checked = isOnline,
              onCheckedChange = onToggleOnline,
              modifier = Modifier.testTag("driver_online_switch"),
            )
          }
        }
      }

      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricStatCard(
            title = "Net Earnings",
            value = formatNpr(profile?.totalEarnings ?: 0.0),
            icon = Icons.Filled.AccountBalanceWallet,
            accent = BrandEmerald,
            modifier = Modifier.weight(1f),
          )
          MetricStatCard(
            title = "Commission Due",
            value = formatNpr(profile?.commissionDue ?: 0.0),
            icon = Icons.Filled.ReceiptLong,
            accent = BrandSaffron,
            modifier = Modifier.weight(1f),
          )
        }
      }

      if (myActiveRide != null) {
        item {
          Card(
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(2.dp, BrandEmerald),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ACTIVE TRIP • ${myActiveRide.status}", fontWeight = FontWeight.Bold, color = BrandEmerald)
                Text("NPR ${myActiveRide.finalFare}", fontWeight = FontWeight.Bold)
              }
              BarbardiyaInteractiveMap(
                pickup = GeoPoint(myActiveRide.pickupLat, myActiveRide.pickupLng),
                drop = GeoPoint(myActiveRide.dropLat, myActiveRide.dropLng),
                driverPos = GeoPoint(profile?.currentLat ?: 28.268, profile?.currentLng ?: 81.332),
                allowedMunicipalitiesCsv = settings.allowedMunicipalitiesCsv,
                language = language,
                modifier = Modifier.fillMaxWidth().height(190.dp),
              )
              Text("Customer: ${myActiveRide.customerName} (${myActiveRide.customerPhone})", fontWeight = FontWeight.SemiBold)
              Text("Pickup: ${myActiveRide.pickupName}")
              Text("Drop-off: ${myActiveRide.dropName}")

              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                  onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${myActiveRide.customerPhone}")).apply {
                      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try { context.startActivity(intent) } catch (_: Exception) {}
                  },
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Filled.Call, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Call")
                }
                OutlinedButton(
                  onClick = {
                    val target = if (myActiveRide.status == RideStatus.IN_PROGRESS.name) {
                      GeoPoint(myActiveRide.dropLat, myActiveRide.dropLng) to myActiveRide.dropName
                    } else {
                      GeoPoint(myActiveRide.pickupLat, myActiveRide.pickupLng) to myActiveRide.pickupName
                    }
                    LocationHelper.openExternalGoogleMaps(context, target.first.lat, target.first.lng, target.second)
                  },
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Filled.Navigation, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Navigate")
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                when (myActiveRide.status) {
                  RideStatus.CONFIRMED.name -> {
                    Button(
                      onClick = { onUpdateRideStatus(myActiveRide.id, RideStatus.DRIVER_ARRIVED, "") },
                      modifier = Modifier.weight(1f).testTag("driver_arrived_btn"),
                    ) { Text("Reached Pickup") }
                  }
                  RideStatus.DRIVER_ARRIVED.name -> {
                    Button(
                      onClick = { onUpdateRideStatus(myActiveRide.id, RideStatus.IN_PROGRESS, "") },
                      modifier = Modifier.weight(1f).testTag("driver_start_ride_btn"),
                    ) { Text("Start Ride") }
                  }
                  RideStatus.IN_PROGRESS.name -> {
                    Button(
                      onClick = { onUpdateRideStatus(myActiveRide.id, RideStatus.COMPLETED, "") },
                      modifier = Modifier.weight(1f).testTag("driver_complete_ride_btn"),
                    ) { Text("Complete Ride") }
                  }
                }
                OutlinedButton(
                  onClick = { cancelRideId = myActiveRide.id },
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandCrimson),
                ) { Text("Cancel") }
              }
            }
          }
        }
      }

      if (unratedCompleted != null) {
        item {
          Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("Rate customer ${unratedCompleted.customerName}", fontWeight = FontWeight.SemiBold)
              Button(onClick = { ratingRideId = unratedCompleted.id }) { Text("Rate") }
            }
          }
        }
      }

      item {
        Text("Eligible Barbardiya Ride Requests (${incomingRequests.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }

      if (incomingRequests.isEmpty()) {
        item {
          Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
              "No open ${profile?.vehicleCategory ?: "BIKE"} requests right now. Stay online to receive live requests inside Barbardiya.",
              modifier = Modifier.padding(16.dp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(incomingRequests, key = { it.id }) { req ->
          Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${req.customerName} • ${req.distanceKm} km", fontWeight = FontWeight.Bold)
                Text("NPR ${req.customerOfferFare}", fontWeight = FontWeight.Bold, color = BrandEmerald)
              }
              Text("Pickup: ${req.pickupName}", style = MaterialTheme.typography.bodyMedium)
              Text("Drop: ${req.dropName}", style = MaterialTheme.typography.bodyMedium)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                  onClick = { onAcceptRide(req) },
                  modifier = Modifier.weight(1f).testTag("driver_accept_${req.id}"),
                ) { Text("Accept NPR ${req.customerOfferFare}") }
                OutlinedButton(
                  onClick = {
                    counterRide = req
                    counterFare = (req.customerOfferFare + 20).toString()
                    counterMsg = "Fair fare for ${req.distanceKm} km"
                  },
                  modifier = Modifier.weight(1f),
                ) { Text("Negotiate") }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun DriverProfileScreen(
  language: AppLanguage,
  user: UserEntity,
  profile: DriverProfileEntity?,
  commissionRecords: List<CommissionRecordEntity>,
  settings: SystemSettingEntity,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onSaveProfile: (String, String, Int, String) -> Unit,
  onLogout: () -> Unit,
) {
  var fullName by remember(user) { mutableStateOf(user.fullName) }
  var address by remember(user) { mutableStateOf(user.address) }
  var photoUri by remember(user) { mutableStateOf(user.photoUri) }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = "Driver Profile & Commission",
        subtitle = "★ ${user.ratingAvg} (${user.ratingCount} ratings)",
        onBack = onBack,
        language = language,
        onLanguageChange = onLanguageChange,
      )
    },
  ) { pad ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(pad)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      PhotoPickerField(label = "Driver Profile Photo", photoUri = photoUri, onPhotoPicked = { photoUri = it })
      OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
      Button(onClick = { onSaveProfile(fullName, address, user.wardNumber, photoUri) }, modifier = Modifier.fillMaxWidth()) {
        Text("Update Profile")
      }

      if (profile != null) {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Vehicle & License Details", fontWeight = FontWeight.Bold)
            Text("Category: ${profile.vehicleCategory} • Model: ${profile.vehicleModel}")
            Text("Plate: ${profile.vehiclePlate} • License: ${profile.licenseNumber}")
            Text("Verification Status: ${profile.verificationStatus}", color = BrandEmerald, fontWeight = FontWeight.Bold)
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            Text("Total Earnings: ${formatNpr(profile.totalEarnings)}", fontWeight = FontWeight.Bold)
            Text("Commission Paid: ${formatNpr(profile.commissionPaid)}")
            Text("Commission Due: ${formatNpr(profile.commissionDue)}", color = BrandCrimson, fontWeight = FontWeight.Bold)
            Text("Company Rate: ${settings.commissionPercent}% + NPR ${settings.fixedCommissionNpr} per ride", style = MaterialTheme.typography.labelSmall)
          }
        }
      }

      Text("Commission Receipts (${commissionRecords.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      commissionRecords.forEach { rec ->
        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(rec.receiptNumber, fontWeight = FontWeight.Bold, color = BrandEmerald)
              Text(formatNpr(rec.amountPaid), fontWeight = FontWeight.Bold)
            }
            Text("Verified by ${rec.verifiedByAdmin} • ${formatTimestamp(rec.timestamp)}", style = MaterialTheme.typography.labelSmall)
            Text(rec.notes, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }

      OutlinedButton(
        onClick = onLogout,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandCrimson),
        modifier = Modifier.fillMaxWidth(),
      ) { Text("Sign Out") }
    }
  }
}
