package com.example.ui.screens.customer

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.geo.BarbardiyaBoundary
import com.example.core.geo.GeoPoint
import com.example.core.localization.AppLanguage
import com.example.core.localization.AppStrings
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandSaffron
import kotlinx.coroutines.delay

@Composable
fun DriverSearchAndNegotiationScreen(
  isSearchMode: Boolean,
  language: AppLanguage,
  ride: RideEntity?,
  offers: List<FareOfferEntity>,
  settings: SystemSettingEntity,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onOpenNegotiation: () -> Unit,
  onConfirmOffer: (FareOfferEntity) -> Unit,
  onCancelRide: (String) -> Unit,
) {
  var cancelReason by remember { mutableStateOf("") }
  var showCancelDialog by remember { mutableStateOf(false) }

  if (showCancelDialog && ride != null) {
    AlertDialog(
      onDismissRequest = { showCancelDialog = false },
      title = { Text("Cancel Ride Request") },
      text = {
        OutlinedTextField(
          value = cancelReason,
          onValueChange = { cancelReason = it },
          label = { Text("Reason (optional)") },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showCancelDialog = false
            onCancelRide(cancelReason.ifBlank { "Cancelled by customer" })
          },
          colors = ButtonDefaults.buttonColors(containerColor = BrandCrimson),
        ) { Text("Confirm Cancel") }
      },
      dismissButton = { TextButton(onClick = { showCancelDialog = false }) { Text("Keep Searching") } },
    )
  }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (isSearchMode) AppStrings.searchingDrivers.get(language) else AppStrings.fareNegotiation.get(language),
        subtitle = ride?.let { "${it.vehicleCategory} • Offered NPR ${it.customerOfferFare}" },
        onBack = onBack,
        language = language,
        onLanguageChange = onLanguageChange,
      )
    },
  ) { pad ->
    if (ride == null) {
      Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
        Text("No active ride selected.")
      }
      return@Scaffold
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(pad),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        BarbardiyaInteractiveMap(
          pickup = GeoPoint(ride.pickupLat, ride.pickupLng),
          drop = GeoPoint(ride.dropLat, ride.dropLng),
          allowedMunicipalitiesCsv = settings.allowedMunicipalitiesCsv,
          modifier = Modifier.fillMaxWidth().height(190.dp),
        )
      }

      item {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${ride.vehicleCategory} • ${ride.distanceKm} km", fontWeight = FontWeight.Bold, color = BrandEmerald)
              Text("Your Offer: NPR ${ride.customerOfferFare}", fontWeight = FontWeight.Bold)
            }
            Text("From: ${ride.pickupName}", style = MaterialTheme.typography.bodyMedium)
            Text("To: ${ride.dropName}", style = MaterialTheme.typography.bodyMedium)
            if (isSearchMode && offers.isNotEmpty()) {
              Button(
                onClick = onOpenNegotiation,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("view_offers_button"),
              ) {
                Text("View ${offers.size} Driver Fare Offers")
              }
            }
          }
        }
      }

      if (offers.isEmpty()) {
        item {
          Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.padding(24.dp).fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(color = BrandEmerald)
              Text("Broadcasting to verified ${ride.vehicleCategory} drivers in Barbardiya...", style = MaterialTheme.typography.bodyLarge)
              Text("Nearby drivers can accept or send a counter-offer.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      } else {
        item {
          Text("Driver Offers (${offers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(offers, key = { it.id }) { offer ->
          Card(
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                  Text(offer.driverName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text("${offer.vehicleModel} • ${offer.vehiclePlate} • ★ ${offer.driverRating}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
                  Text(
                    "NPR ${offer.proposedFare}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }
              Text(offer.message, style = MaterialTheme.typography.bodyMedium)
              Button(
                onClick = { onConfirmOffer(offer) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("confirm_offer_${offer.id}"),
              ) {
                Text("Confirm Driver at NPR ${offer.proposedFare}", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      item {
        OutlinedButton(
          onClick = { showCancelDialog = true },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandCrimson),
          modifier = Modifier.fillMaxWidth().testTag("cancel_search_button"),
        ) {
          Text("Cancel Ride Request")
        }
      }
    }
  }
}

@Composable
fun LiveTrackingAndDetailsScreen(
  isDetailsOnly: Boolean,
  language: AppLanguage,
  ride: RideEntity?,
  driver: UserEntity?,
  driverProfile: DriverProfileEntity?,
  settings: SystemSettingEntity,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onOpenPayment: () -> Unit,
  onOpenDetails: () -> Unit,
  onCancelRide: (String) -> Unit,
  onSimulateProgress: (RideStatus) -> Unit,
  onRateDriver: (Int, String) -> Unit,
) {
  val context = LocalContext.current
  var showSos by remember { mutableStateOf(false) }
  var progress by remember { mutableFloatStateOf(0.25f) }
  var stars by remember { mutableIntStateOf(5) }
  var reviewText by remember { mutableStateOf("") }

  LaunchedEffect(ride?.status) {
    if (ride?.status == RideStatus.CONFIRMED.name || ride?.status == RideStatus.IN_PROGRESS.name) {
      while (progress < 0.95f) {
        delay(2200)
        progress = (progress + 0.15f).coerceAtMost(0.95f)
      }
    }
  }

  if (showSos) {
    SosEmergencyDialog(helpline = settings.emergencyHelpline, onDismiss = { showSos = false })
  }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (isDetailsOnly) "Ride Details" else AppStrings.liveTracking.get(language),
        subtitle = ride?.let { "Ride #${it.id.takeLast(4)} • ${it.status}" },
        onBack = onBack,
        language = language,
        onLanguageChange = onLanguageChange,
        actions = {
          IconButton(onClick = { showSos = true }) {
            Icon(Icons.Filled.Sos, contentDescription = "SOS", tint = BrandCrimson)
          }
        },
      )
    },
  ) { pad ->
    if (ride == null) {
      Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) { Text("Ride not found") }
      return@Scaffold
    }

    val driverLat = ride.pickupLat + (ride.dropLat - ride.pickupLat) * if (ride.status == RideStatus.IN_PROGRESS.name) progress else 0.15f
    val driverLng = ride.pickupLng + (ride.dropLng - ride.pickupLng) * if (ride.status == RideStatus.IN_PROGRESS.name) progress else 0.15f

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(pad)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      BarbardiyaInteractiveMap(
        pickup = GeoPoint(ride.pickupLat, ride.pickupLng),
        drop = GeoPoint(ride.dropLat, ride.dropLng),
        driverPos = GeoPoint(driverLat, driverLng),
        allowedMunicipalitiesCsv = settings.allowedMunicipalitiesCsv,
        modifier = Modifier.fillMaxWidth().height(230.dp),
      )

      // Status Stepper Banner
      Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column {
            Text("Status: ${ride.status.replace('_', ' ')}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BrandEmerald)
            Text("Fare: NPR ${ride.finalFare} • ${ride.distanceKm} km (~${ride.etaMinutes} min)", style = MaterialTheme.typography.bodyMedium)
          }
          if (!isDetailsOnly) {
            TextButton(onClick = onOpenDetails) { Text("Details") }
          }
        }
      }

      // Driver Info Card
      if (ride.driverName != null) {
        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            UserAvatar(name = ride.driverName, photoUri = driver?.photoUri ?: "", sizeDp = 50)
            Column(Modifier.weight(1f)) {
              Text(ride.driverName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("${driverProfile?.vehicleModel ?: ride.vehicleCategory} • ${ride.vehiclePlate ?: ""}", style = MaterialTheme.typography.bodyMedium)
              Text("★ ${driver?.ratingAvg ?: 5.0} • ${ride.driverPhone ?: ""}", style = MaterialTheme.typography.labelMedium, color = BrandEmerald)
            }
            if (!ride.driverPhone.isNullOrBlank()) {
              FilledIconButton(onClick = {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${ride.driverPhone}")).apply {
                  addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try { context.startActivity(intent) } catch (_: Exception) {}
              }) {
                Icon(Icons.Filled.Call, contentDescription = "Call Driver")
              }
            }
          }
        }
      }

      // Route summary
      Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Pickup (Ward ${ride.pickupWard}): ${ride.pickupName}", style = MaterialTheme.typography.bodyLarge)
          Text("Drop-off (Ward ${ride.dropWard}): ${ride.dropName}", style = MaterialTheme.typography.bodyLarge)
          Text("Payment: ${ride.paymentMethod} (${ride.paymentStatus})", style = MaterialTheme.typography.labelLarge, color = BrandEmerald)
        }
      }

      // Ride Actions
      if (ride.status in listOf(RideStatus.CONFIRMED.name, RideStatus.DRIVER_ARRIVED.name, RideStatus.IN_PROGRESS.name)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          if (ride.status == RideStatus.CONFIRMED.name) {
            OutlinedButton(onClick = { onSimulateProgress(RideStatus.DRIVER_ARRIVED) }, modifier = Modifier.weight(1f)) {
              Text("Driver Arrived")
            }
          }
          if (ride.status == RideStatus.DRIVER_ARRIVED.name) {
            Button(onClick = { onSimulateProgress(RideStatus.IN_PROGRESS) }, modifier = Modifier.weight(1f)) {
              Text("Start Ride")
            }
          }
          if (ride.status == RideStatus.IN_PROGRESS.name) {
            Button(onClick = { onSimulateProgress(RideStatus.COMPLETED) }, modifier = Modifier.weight(1f)) {
              Text("Complete Ride")
            }
          }
        }
      }

      if (ride.paymentStatus != PaymentStatus.PAID.name && ride.status != RideStatus.CANCELLED.name) {
        Button(
          onClick = onOpenPayment,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("proceed_to_payment_button"),
        ) {
          Icon(Icons.Filled.Payment, null)
          Spacer(Modifier.width(8.dp))
          Text("Pay NPR ${ride.finalFare}", fontWeight = FontWeight.Bold)
        }
      }

      if (ride.status in listOf(RideStatus.REQUESTED.name, RideStatus.NEGOTIATING.name, RideStatus.CONFIRMED.name)) {
        OutlinedButton(
          onClick = { onCancelRide("Cancelled by customer") },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandCrimson),
          modifier = Modifier.fillMaxWidth(),
        ) { Text("Cancel Ride") }
      }

      // Rating card after completion/payment
      if (ride.status == RideStatus.COMPLETED.name && ride.customerRatedDriver == null) {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Rate Your Driver", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            StarRatingBar(rating = stars, onRatingSelected = { stars = it })
            OutlinedTextField(
              value = reviewText,
              onValueChange = { reviewText = it },
              label = { Text("Write a short review") },
              modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { onRateDriver(stars, reviewText) }, modifier = Modifier.fillMaxWidth()) {
              Text("Submit $stars-Star Rating")
            }
          }
        }
      }
    }
  }
}

@Composable
fun PaymentScreen(
  language: AppLanguage,
  ride: RideEntity?,
  settings: SystemSettingEntity,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onPay: (PaymentMethod, String) -> Unit,
) {
  var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
  var refInput by remember { mutableStateOf("") }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = AppStrings.paymentTitle.get(language),
        subtitle = ride?.let { "NPR ${it.finalFare}" },
        onBack = onBack,
        language = language,
        onLanguageChange = onLanguageChange,
      )
    },
  ) { pad ->
    if (ride == null) {
      Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) { Text("No ride selected") }
      return@Scaffold
    }

    val commission = ((ride.finalFare * (settings.commissionPercent / 100.0)) + settings.fixedCommissionNpr)
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(pad)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Total Ride Fare", style = MaterialTheme.typography.labelLarge)
          Text("NPR ${ride.finalFare}", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold, color = BrandEmerald)
          Text("${ride.pickupName} → ${ride.dropName}", style = MaterialTheme.typography.bodyMedium)
          Text("Includes municipal commission (${settings.commissionPercent}% + NPR ${settings.fixedCommissionNpr} ≈ NPR ${"%.1f".format(commission)})", style = MaterialTheme.typography.labelSmall)
        }
      }

      Text("Select Payment Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

      PaymentOptionCard(
        title = "Cash Payment",
        subtitle = "Pay cash directly to driver after ride completion",
        selected = selectedMethod == PaymentMethod.CASH,
        onClick = { selectedMethod = PaymentMethod.CASH },
        testTag = "pay_cash_option",
      )
      if (settings.esewaEnabled) {
        PaymentOptionCard(
          title = "eSewa Digital Wallet",
          subtitle = "Instant eSewa wallet checkout & verification",
          selected = selectedMethod == PaymentMethod.ESEWA,
          onClick = { selectedMethod = PaymentMethod.ESEWA },
          testTag = "pay_esewa_option",
        )
      }
      if (settings.khaltiEnabled) {
        PaymentOptionCard(
          title = "Khalti Digital Wallet",
          subtitle = "Fast Khalti payment verification",
          selected = selectedMethod == PaymentMethod.KHALTI,
          onClick = { selectedMethod = PaymentMethod.KHALTI },
          testTag = "pay_khalti_option",
        )
      }

      if (selectedMethod != PaymentMethod.CASH) {
        OutlinedTextField(
          value = refInput,
          onValueChange = { refInput = it },
          label = { Text("${selectedMethod.name} Transaction Reference (optional)") },
          placeholder = { Text("Auto-generated if left blank") },
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Button(
        onClick = { onPay(selectedMethod, refInput) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("confirm_payment_button"),
      ) {
        Text("Confirm & Pay NPR ${ride.finalFare}", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun PaymentOptionCard(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    ),
    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BrandEmerald else MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
      RadioButton(selected = selected, onClick = onClick)
      Spacer(Modifier.width(8.dp))
      Column {
        Text(title, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
fun RideHistoryScreen(
  language: AppLanguage,
  rides: List<RideEntity>,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onSelectRide: (RideEntity) -> Unit,
) {
  Scaffold(
    topBar = {
      NagarTopBar(
        title = AppStrings.rideHistory.get(language),
        subtitle = "${rides.size} trips",
        onBack = onBack,
        language = language,
        onLanguageChange = onLanguageChange,
      )
    },
  ) { pad ->
    if (rides.isEmpty()) {
      Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
        Text("No rides recorded yet.")
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(pad),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(rides, key = { it.id }) { ride ->
          Card(
            onClick = { onSelectRide(ride) },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${ride.vehicleCategory} • ${ride.status}", fontWeight = FontWeight.Bold, color = BrandEmerald)
                Text("NPR ${ride.finalFare}", fontWeight = FontWeight.Bold)
              }
              Text("${ride.pickupName} → ${ride.dropName}", style = MaterialTheme.typography.bodyMedium)
              Text("${formatTimestamp(ride.createdAt)} • ${ride.paymentMethod} (${ride.paymentStatus})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

@Composable
fun CustomerProfileScreen(
  language: AppLanguage,
  user: UserEntity,
  favorites: List<FavoriteLocationEntity>,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onSaveProfile: (String, String, Int, String) -> Unit,
  onAddFavorite: (String, com.example.core.geo.WardLandmark) -> Unit,
  onDeleteFavorite: (String) -> Unit,
  onLogout: () -> Unit,
) {
  var fullName by remember(user) { mutableStateOf(user.fullName) }
  var address by remember(user) { mutableStateOf(user.address) }
  var ward by remember(user) { mutableIntStateOf(user.wardNumber) }
  var photoUri by remember(user) { mutableStateOf(user.photoUri) }
  var newFavLabel by remember { mutableStateOf("") }
  var selectedLandmark by remember { mutableStateOf(BarbardiyaBoundary.landmarks.first()) }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = "Customer Profile",
        subtitle = "★ ${user.ratingAvg} (${user.ratingCount} reviews)",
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
      PhotoPickerField(label = "Update Profile Photo", photoUri = photoUri, onPhotoPicked = { photoUri = it })
      OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = user.phone, onValueChange = {}, enabled = false, label = { Text("Mobile Number") }, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
      Button(onClick = { onSaveProfile(fullName, address, ward, photoUri) }, modifier = Modifier.fillMaxWidth()) {
        Text("Save Profile")
      }

      HorizontalDivider()
      Text("Favorite Locations", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      favorites.forEach { fav ->
        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
              Text(fav.label, fontWeight = FontWeight.Bold)
              Text(fav.addressName, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = { onDeleteFavorite(fav.id) }) {
              Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = BrandCrimson)
            }
          }
        }
      }
      OutlinedTextField(value = newFavLabel, onValueChange = { newFavLabel = it }, label = { Text("New Favorite Label (e.g. Office)") }, modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BarbardiyaBoundary.landmarks.filter { it.isInsideBarbardiya }.take(3).forEach { lm ->
          FilterChip(
            selected = selectedLandmark.id == lm.id,
            onClick = { selectedLandmark = lm },
            label = { Text("W${lm.wardNumber}") },
          )
        }
      }
      OutlinedButton(
        onClick = {
          if (newFavLabel.isNotBlank()) {
            onAddFavorite(newFavLabel, selectedLandmark)
            newFavLabel = ""
          }
        },
        modifier = Modifier.fillMaxWidth(),
      ) { Text("Save Favorite Location") }

      OutlinedButton(
        onClick = onLogout,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandCrimson),
        modifier = Modifier.fillMaxWidth(),
      ) { Text("Sign Out") }
    }
  }
}

@Composable
fun NotificationsScreen(
  language: AppLanguage,
  notifications: List<NotificationEntity>,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onMarkRead: (String) -> Unit,
) {
  Scaffold(
    topBar = {
      NagarTopBar(
        title = AppStrings.notifications.get(language),
        onBack = onBack,
        language = language,
        onLanguageChange = onLanguageChange,
      )
    },
  ) { pad ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(pad),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(notifications, key = { it.id }) { n ->
        Card(
          onClick = { onMarkRead(n.id) },
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (n.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(if (language == AppLanguage.NE) n.titleNe else n.titleEn, fontWeight = FontWeight.Bold)
              Text(n.type, style = MaterialTheme.typography.labelSmall, color = BrandEmerald)
            }
            Text(if (language == AppLanguage.NE) n.bodyNe else n.bodyEn, style = MaterialTheme.typography.bodyMedium)
            Text(formatTimestamp(n.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }
  }
}

@Composable
fun SupportAndComplaintsScreen(
  language: AppLanguage,
  user: UserEntity,
  complaints: List<ComplaintEntity>,
  settings: SystemSettingEntity,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onSubmitComplaint: (String, String, String) -> Unit,
) {
  var target by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("Driver / Ride Issue") }
  var description by remember { mutableStateOf("") }
  var showSos by remember { mutableStateOf(false) }

  if (showSos) {
    SosEmergencyDialog(helpline = settings.emergencyHelpline, onDismiss = { showSos = false })
  }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = AppStrings.supportAndSos.get(language),
        onBack = onBack,
        language = language,
        onLanguageChange = onLanguageChange,
      )
    },
  ) { pad ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(pad),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Button(
          onClick = { showSos = true },
          colors = ButtonDefaults.buttonColors(containerColor = BrandCrimson),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
          Icon(Icons.Filled.Sos, null)
          Spacer(Modifier.width(8.dp))
          Text("Emergency SOS (${settings.emergencyHelpline})", fontWeight = FontWeight.Bold)
        }
      }
      item {
        Text("Submit Support Ticket / Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("Driver / Ride Issue", "Fare & Billing", "Safety Report").forEach { cat ->
            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat, style = MaterialTheme.typography.labelSmall) })
          }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Ride / Driver / Customer Name (optional)") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Describe issue") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(
          onClick = {
            onSubmitComplaint(target, category, description)
            target = ""
            description = ""
          },
          modifier = Modifier.fillMaxWidth(),
        ) { Text("Submit Complaint") }
      }
      item {
        Text("Your Tickets (${complaints.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      items(complaints, key = { it.id }) { c ->
        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(c.category, fontWeight = FontWeight.Bold)
              Text(c.status, color = if (c.status == "RESOLVED") BrandEmerald else BrandSaffron, fontWeight = FontWeight.Bold)
            }
            Text(c.description, style = MaterialTheme.typography.bodyMedium)
            if (c.adminResponse.isNotBlank()) {
              Text("Admin: ${c.adminResponse}", style = MaterialTheme.typography.bodyMedium, color = BrandEmerald)
            }
          }
        }
      }
    }
  }
}
