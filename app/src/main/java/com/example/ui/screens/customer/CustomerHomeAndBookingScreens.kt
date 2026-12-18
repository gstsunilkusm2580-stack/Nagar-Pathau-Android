package com.example.ui.screens.customer

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.geo.BarbardiyaBoundary
import com.example.core.geo.GeoPoint
import com.example.core.geo.WardLandmark
import com.example.core.localization.AppLanguage
import com.example.core.localization.AppStrings
import com.example.data.local.*
import com.example.ui.BookingDraft
import com.example.ui.components.*
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandSaffron

@Composable
fun CustomerHomeScreen(
  language: AppLanguage,
  user: UserEntity,
  draft: BookingDraft,
  settings: SystemSettingEntity,
  activeRide: RideEntity?,
  favorites: List<FavoriteLocationEntity>,
  unreadNotifications: Int,
  onLanguageChange: (AppLanguage) -> Unit,
  onSelectBike: () -> Unit,
  onSelectAuto: () -> Unit,
  onPickFavorite: (FavoriteLocationEntity) -> Unit,
  onOpenActiveRide: (RideEntity) -> Unit,
  onOpenHistory: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenSupport: () -> Unit,
  onOpenProfile: () -> Unit,
  onLogout: () -> Unit,
) {
  var showSos by remember { mutableStateOf(false) }

  if (showSos) {
    SosEmergencyDialog(helpline = settings.emergencyHelpline, onDismiss = { showSos = false })
  }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = AppStrings.brandTitle.get(language),
        subtitle = "Ward ${user.wardNumber}, Barbardiya",
        language = language,
        onLanguageChange = onLanguageChange,
        actions = {
          IconButton(onClick = { showSos = true }, modifier = Modifier.testTag("sos_top_button")) {
            Icon(Icons.Filled.Sos, contentDescription = "SOS", tint = BrandCrimson)
          }
          IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("notifications_button")) {
            BadgedBox(badge = {
              if (unreadNotifications > 0) Badge { Text("$unreadNotifications") }
            }) {
              Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
            }
          }
        },
      )
    },
    bottomBar = {
      NavigationBar {
        NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Filled.Home, null) }, label = { Text("Home") })
        NavigationBarItem(selected = false, onClick = onOpenHistory, icon = { Icon(Icons.Filled.History, null) }, label = { Text("Rides") })
        NavigationBarItem(selected = false, onClick = onOpenSupport, icon = { Icon(Icons.Filled.SupportAgent, null) }, label = { Text("Support") })
        NavigationBarItem(selected = false, onClick = onOpenProfile, icon = { Icon(Icons.Filled.Person, null) }, label = { Text("Profile") })
      }
    },
  ) { pad ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(pad)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          UserAvatar(name = user.fullName, photoUri = user.photoUri, sizeDp = 46)
          Column {
            Text(
              text = if (language == AppLanguage.NE) "नमस्ते, ${user.fullName}" else "Namaste, ${user.fullName}",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "★ ${user.ratingAvg} • ${AppStrings.serviceRegion.get(language)}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        IconButton(onClick = onLogout, modifier = Modifier.testTag("customer_logout_button")) {
          Icon(Icons.Filled.Logout, contentDescription = "Sign Out")
        }
      }

      if (activeRide != null) {
        Card(
          onClick = { onOpenActiveRide(activeRide) },
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = BrandEmerald),
          modifier = Modifier.fillMaxWidth().testTag("active_ride_banner"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Active ${activeRide.vehicleCategory} Ride • ${activeRide.status}", color = BrandSaffron, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              Text("${activeRide.pickupName} → ${activeRide.dropName}", color = Color.White, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = "View Ride", tint = Color.White)
          }
        }
      }

      BarbardiyaInteractiveMap(
        pickup = GeoPoint(draft.pickupLat, draft.pickupLng),
        drop = GeoPoint(draft.dropLat, draft.dropLng),
        allowedMunicipalitiesCsv = settings.allowedMunicipalitiesCsv,
        language = language,
        modifier = Modifier.fillMaxWidth().height(230.dp),
      )

      Text(
        text = if (language == AppLanguage.NE) "सेवा छान्नुहोस् (बाइक / अटो)" else "Choose Your Ride Service",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        VehicleServiceCard(
          title = AppStrings.bookBike.get(language),
          subtitle = AppStrings.bikeDesc.get(language),
          fareEstimate = "From NPR ${settings.baseBikeFare}",
          imageRes = R.drawable.img_bike_service,
          selected = draft.vehicleCategory == VehicleCategory.BIKE.name,
          onClick = onSelectBike,
          testTag = "book_bike_card",
          modifier = Modifier.weight(1f),
        )
        VehicleServiceCard(
          title = AppStrings.bookAuto.get(language),
          subtitle = AppStrings.autoDesc.get(language),
          fareEstimate = "From NPR ${settings.baseAutoFare}",
          imageRes = R.drawable.img_auto_service,
          selected = draft.vehicleCategory == VehicleCategory.AUTO.name,
          onClick = onSelectAuto,
          testTag = "book_auto_card",
          modifier = Modifier.weight(1f),
        )
      }

      if (favorites.isNotEmpty()) {
        Text("Favorite Barbardiya Places", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          favorites.take(3).forEach { fav ->
            AssistChip(
              onClick = { onPickFavorite(fav) },
              label = { Text("${fav.label} (W${fav.wardNumber})") },
              leadingIcon = { Icon(Icons.Filled.Bookmark, null, modifier = Modifier.size(16.dp), tint = BrandEmerald) },
            )
          }
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(Icons.Filled.Verified, contentDescription = null, tint = BrandEmerald)
          Text(
            text = "Service strictly authorized within Barbardiya Municipality (Wards 1–11). Active areas: ${settings.allowedMunicipalitiesCsv}.",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }
  }
}

@Composable
fun VehicleBookingScreen(
  vehicleCategory: String,
  language: AppLanguage,
  draft: BookingDraft,
  settings: SystemSettingEntity,
  errorMessage: String?,
  statusMessage: String?,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onSelectPickupScreen: () -> Unit,
  onSelectDropScreen: () -> Unit,
  onUseCurrentGps: () -> Unit,
  onSetPickupPoint: (GeoPoint) -> Unit,
  onSetDropPoint: (GeoPoint) -> Unit,
  onConfirmBothLocations: () -> Boolean,
  onFareChange: (String) -> Unit,
  onSendRideRequest: () -> Unit,
) {
  val isBike = vehicleCategory == VehicleCategory.BIKE.name
  var activePin by remember { mutableStateOf(ActivePinTarget.PICKUP_1) }

  val dist = BarbardiyaBoundary.distanceKm(draft.pickupLat, draft.pickupLng, draft.dropLat, draft.dropLng)
  val eta = BarbardiyaBoundary.estimateMinutes(dist, vehicleCategory)
  val suggested = BarbardiyaBoundary.calculateSuggestedFare(
    dist, vehicleCategory,
    settings.baseBikeFare, settings.perKmBikeFare,
    settings.baseAutoFare, settings.perKmAutoFare,
  )
  val pickupValid = BarbardiyaBoundary.isLocationAuthorized(draft.pickupLat, draft.pickupLng, settings.allowedMunicipalitiesCsv)
  val dropValid = BarbardiyaBoundary.isLocationAuthorized(draft.dropLat, draft.dropLng, settings.allowedMunicipalitiesCsv)

  val locationPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) {
    onUseCurrentGps()
  }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (isBike) AppStrings.bookBike.get(language) else AppStrings.bookAuto.get(language),
        subtitle = "Tap or drag Pin 1 & Pin 2 on map, or search places",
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
      Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Image(
            painter = painterResource(id = if (isBike) R.drawable.img_bike_service else R.drawable.img_auto_service),
            contentDescription = vehicleCategory,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(82.dp).clip(RoundedCornerShape(12.dp)),
          )
          Column {
            Text(if (isBike) "Nagar Bike Express" else "Nagar Green Auto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Distance: $dist km • ETA: ~$eta mins", style = MaterialTheme.typography.bodyMedium, color = BrandEmerald)
            Text("Suggested Fare: NPR $suggested", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }

      // Interactive Dual-Pin Map (Method A: tap or drag Marker 1 & Marker 2 directly)
      BarbardiyaInteractiveMap(
        pickup = GeoPoint(draft.pickupLat, draft.pickupLng),
        drop = GeoPoint(draft.dropLat, draft.dropLng),
        allowedMunicipalitiesCsv = settings.allowedMunicipalitiesCsv,
        language = language,
        interactiveSelectionEnabled = true,
        activePinTarget = activePin,
        onActivePinTargetChange = { activePin = it },
        onPickupChanged = onSetPickupPoint,
        onDropChanged = onSetDropPoint,
        modifier = Modifier.fillMaxWidth().height(250.dp),
      )

      Text(
        text = "Method A: Select '1 Pickup' or '2 Drop' above and tap/drag directly on the map. Method B: Tap either address field below to search Barbardiya wards, villages & chowks.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (!errorMessage.isNullOrBlank()) {
        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(12.dp)) {
          Text(errorMessage, color = BrandCrimson, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
        }
      }
      if (!statusMessage.isNullOrBlank()) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
          Text(statusMessage, color = BrandEmerald, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
        }
      }

      // Marker 1 Pickup Card
      OutlinedCard(
        onClick = onSelectPickupScreen,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, if (pickupValid) BrandEmerald else BrandCrimson),
        modifier = Modifier.fillMaxWidth().testTag("pick_pickup_button"),
      ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Box(Modifier.size(28.dp).background(if (pickupValid) BrandEmerald else BrandCrimson, CircleShape), contentAlignment = Alignment.Center) {
            Text("1", color = Color.White, fontWeight = FontWeight.Bold)
          }
          Column(Modifier.weight(1f)) {
            Text(AppStrings.pickupLocation.get(language), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(draft.pickupName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
              text = if (pickupValid) AppStrings.boundaryValid.get(language) else AppStrings.boundaryBlocked.get(language),
              style = MaterialTheme.typography.labelSmall,
              color = if (pickupValid) BrandEmerald else BrandCrimson,
            )
          }
          IconButton(onClick = {
            locationPermissionLauncher.launch(
              arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
          }) {
            Icon(Icons.Filled.GpsFixed, contentDescription = "Use GPS", tint = BrandEmerald)
          }
        }
      }

      // Marker 2 Drop-off Card
      OutlinedCard(
        onClick = onSelectDropScreen,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, if (dropValid) BrandSaffron else BrandCrimson),
        modifier = Modifier.fillMaxWidth().testTag("pick_drop_button"),
      ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Box(Modifier.size(28.dp).background(if (dropValid) BrandSaffron else BrandCrimson, CircleShape), contentAlignment = Alignment.Center) {
            Text("2", color = if (dropValid) Color(0xFF102218) else Color.White, fontWeight = FontWeight.Bold)
          }
          Column(Modifier.weight(1f)) {
            Text(AppStrings.dropLocation.get(language), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(draft.dropName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
              text = if (dropValid) AppStrings.boundaryValid.get(language) else AppStrings.boundaryBlocked.get(language),
              style = MaterialTheme.typography.labelSmall,
              color = if (dropValid) BrandEmerald else BrandCrimson,
            )
          }
          Icon(Icons.Filled.Search, contentDescription = "Search Drop", tint = BrandSaffron)
        }
      }

      // Explicit Confirm Both Locations Button
      OutlinedButton(
        onClick = { onConfirmBothLocations() },
        enabled = pickupValid && dropValid,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("confirm_locations_button"),
      ) {
        Icon(
          imageVector = if (draft.locationsConfirmed) Icons.Filled.CheckCircle else Icons.Filled.PinDrop,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          if (draft.locationsConfirmed) "Locations 1 & 2 Confirmed" else "Confirm Pickup (1) & Drop-off (2)",
          fontWeight = FontWeight.SemiBold,
        )
      }

      OutlinedTextField(
        value = draft.offeredFareText,
        onValueChange = onFareChange,
        label = { Text(AppStrings.offeredFare.get(language)) },
        leadingIcon = { Icon(Icons.Filled.Payments, null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("offered_fare_input"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val baseFare = draft.offeredFareText.toIntOrNull() ?: suggested
        listOf(-20, -10, +10, +25).forEach { delta ->
          AssistChip(
            onClick = { onFareChange((baseFare + delta).coerceAtLeast(30).toString()) },
            label = { Text(if (delta > 0) "+$delta" else "$delta") },
          )
        }
      }

      Button(
        onClick = onSendRideRequest,
        enabled = pickupValid && dropValid,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("send_ride_request_button"),
      ) {
        Icon(Icons.Filled.Send, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(AppStrings.requestRide.get(language), fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun LocationPickerScreen(
  isPickup: Boolean,
  language: AppLanguage,
  draft: BookingDraft,
  settings: SystemSettingEntity,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onUseCurrentGps: () -> Unit,
  onSelectLandmark: (WardLandmark, Boolean) -> Unit,
  onSetPickupPoint: (GeoPoint) -> Unit,
  onSetDropPoint: (GeoPoint) -> Unit,
  onConfirmBothLocations: () -> Boolean,
) {
  var activePin by remember(isPickup) {
    mutableStateOf(if (isPickup) ActivePinTarget.PICKUP_1 else ActivePinTarget.DROP_2)
  }
  var searchQuery by remember { mutableStateOf("") }

  val pickupValid = BarbardiyaBoundary.isLocationAuthorized(draft.pickupLat, draft.pickupLng, settings.allowedMunicipalitiesCsv)
  val dropValid = BarbardiyaBoundary.isLocationAuthorized(draft.dropLat, draft.dropLng, settings.allowedMunicipalitiesCsv)

  val filteredLandmarks = remember(searchQuery) {
    BarbardiyaBoundary.searchLocations(searchQuery)
  }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (activePin == ActivePinTarget.PICKUP_1) "Set Pickup (1) & Drop (2)" else "Set Drop-off (2) & Pickup (1)",
        subtitle = "Tap/Drag map pins or search Barbardiya places",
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
      item {
        BarbardiyaInteractiveMap(
          pickup = GeoPoint(draft.pickupLat, draft.pickupLng),
          drop = GeoPoint(draft.dropLat, draft.dropLng),
          allowedMunicipalitiesCsv = settings.allowedMunicipalitiesCsv,
          language = language,
          interactiveSelectionEnabled = true,
          activePinTarget = activePin,
          onActivePinTargetChange = { activePin = it },
          onPickupChanged = onSetPickupPoint,
          onDropChanged = onSetDropPoint,
          modifier = Modifier.fillMaxWidth().height(250.dp),
        )
      }

      // Synchronized selected place names for both 1 & 2
      item {
        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
          Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Box(Modifier.size(22.dp).background(if (pickupValid) BrandEmerald else BrandCrimson, CircleShape), contentAlignment = Alignment.Center) {
                Text("1", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
              }
              Text(draft.pickupName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Box(Modifier.size(22.dp).background(if (dropValid) BrandSaffron else BrandCrimson, CircleShape), contentAlignment = Alignment.Center) {
                Text("2", color = Color(0xFF102218), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
              }
              Text(draft.dropName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            if (!pickupValid || !dropValid) {
              Text(
                AppStrings.boundaryBlocked.get(language),
                color = BrandCrimson,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            Button(
              onClick = { if (onConfirmBothLocations()) onBack() },
              enabled = pickupValid && dropValid,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("picker_confirm_both_btn"),
            ) {
              Text("Confirm Locations 1 & 2", fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = { onUseCurrentGps() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Filled.MyLocation, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("GPS for Pin 1", style = MaterialTheme.typography.labelMedium)
          }
        }
      }

      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          label = { Text("Search village, ward (1–11), road, chowk or landmark...") },
          placeholder = { Text("e.g. Jayanagar, Padnaha, Dhadhawar, Ward 6") },
          leadingIcon = { Icon(Icons.Filled.Search, null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("location_search_input"),
        )
      }

      if (filteredLandmarks.isEmpty()) {
        item {
          Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("No verified location named \"$searchQuery\" in Barbardiya dataset", fontWeight = FontWeight.Bold)
              Text(
                "We only show verified Barbardiya Municipality wards, villages, roads, and chowks. You can tap or drag Pin 1 / Pin 2 directly on the map above, or configure a Google Places API key for extended place search.",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }
      } else {
        items(filteredLandmarks, key = { it.id }) { lm ->
          val allowed = BarbardiyaBoundary.isLocationAuthorized(lm.lat, lm.lng, settings.allowedMunicipalitiesCsv)
          Card(
            onClick = {
              onSelectLandmark(lm, activePin == ActivePinTarget.PICKUP_1)
            },
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (allowed) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
            ),
            border = BorderStroke(1.dp, if (allowed) MaterialTheme.colorScheme.outline else BrandCrimson),
            modifier = Modifier.fillMaxWidth().testTag("landmark_${lm.id}"),
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(
                imageVector = if (allowed) Icons.Filled.LocationOn else Icons.Filled.GppBad,
                contentDescription = null,
                tint = if (allowed) BrandEmerald else BrandCrimson,
              )
              Column(Modifier.weight(1f)) {
                Text(if (language == AppLanguage.NE) lm.nameNe else lm.nameEn, fontWeight = FontWeight.SemiBold)
                Text(
                  text = if (allowed) {
                    "Ward ${lm.wardNumber} • ${lm.category.name.replace('_', ' ')} • Tap to set Pin ${if (activePin == ActivePinTarget.PICKUP_1) "1" else "2"}"
                  } else {
                    "${lm.municipality} • Outside Service Area (Blocked for rides)"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = if (allowed) BrandEmerald else BrandCrimson,
                )
              }
            }
          }
        }
      }
    }
  }
}
