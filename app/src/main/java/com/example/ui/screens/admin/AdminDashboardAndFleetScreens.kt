package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.geo.GeoPoint
import com.example.core.localization.AppLanguage
import com.example.data.local.*
import com.example.ui.NagarPathauUiState
import com.example.ui.components.BarbardiyaInteractiveMap
import com.example.ui.components.DriverMapMarker
import com.example.ui.components.MetricStatCard
import com.example.ui.components.NagarTopBar
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatNpr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandSaffron

@Composable
fun AdminDashboardScreen(
  state: NagarPathauUiState,
  onLanguageChange: (AppLanguage) -> Unit,
  onOpenDrivers: () -> Unit,
  onOpenCustomers: () -> Unit,
  onOpenRides: () -> Unit,
  onOpenAccounting: () -> Unit,
  onOpenReports: () -> Unit,
  onOpenStaff: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenNotifications: () -> Unit,
  onLogout: () -> Unit,
) {
  val user = state.currentUser
  val isSuperAdmin = user?.role == UserRole.SUPER_ADMIN.name
  val perm = state.currentStaffPermission

  val customers = state.users.count { it.role == UserRole.CUSTOMER.name }
  val drivers = state.driverProfiles
  val userMap = state.users.associateBy { it.id }
  val onlineDrivers = drivers.count { it.isOnline }
  val offlineDrivers = drivers.count { !it.isOnline }
  val pendingApprovals = drivers.count { it.verificationStatus == DriverVerificationStatus.PENDING.name }
  val completedRides = state.rides.count { it.status == RideStatus.COMPLETED.name }
  val cancelledRides = state.rides.count { it.status == RideStatus.CANCELLED.name }
  val pendingRides = state.rides.count { it.status !in listOf(RideStatus.COMPLETED.name, RideStatus.CANCELLED.name) }

  val fleetMarkers = remember(drivers, userMap) {
    drivers
      .filter { it.verificationStatus == DriverVerificationStatus.APPROVED.name }
      .map { prof ->
        DriverMapMarker(
          id = prof.userId,
          name = userMap[prof.userId]?.fullName ?: "Driver",
          vehicleCategory = prof.vehicleCategory,
          isOnline = prof.isOnline,
          point = GeoPoint(prof.currentLat, prof.currentLng),
        )
      }
  }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (isSuperAdmin) "Super Admin Console" else "Staff Operations Panel",
        subtitle = user?.fullName ?: "",
        language = state.language,
        onLanguageChange = onLanguageChange,
        actions = {
          IconButton(onClick = onOpenNotifications) { Icon(Icons.Filled.Notifications, "Notices") }
          IconButton(onClick = onLogout, modifier = Modifier.testTag("admin_logout_btn")) { Icon(Icons.Filled.Logout, "Sign Out") }
        },
      )
    },
  ) { pad ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(pad),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.AdminPanelSettings, null, tint = BrandEmerald)
            Column {
              Text("Barbardiya Municipality Operations", fontWeight = FontWeight.Bold)
              Text(
                "Role: ${user?.role ?: "STAFF"} • Commission: ${state.settings.commissionPercent}% + NPR ${state.settings.fixedCommissionNpr} • Pending Drivers: $pendingApprovals",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }
      }

      // Live Barbardiya Fleet Monitoring Map (Normal & Satellite)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Live Fleet Location Monitor (Barbardiya Wards 1–11)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          BarbardiyaInteractiveMap(
            pickup = null,
            drop = null,
            fleetDrivers = fleetMarkers,
            allowedMunicipalitiesCsv = state.settings.allowedMunicipalitiesCsv,
            language = state.language,
            showExternalMapsButton = false,
            modifier = Modifier.fillMaxWidth().height(220.dp).testTag("admin_fleet_map"),
          )
        }
      }

      // KPI Grid
      item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricStatCard("Company Income", formatNpr(state.accounting.companyCommission), Icons.Filled.TrendingUp, BrandEmerald, Modifier.weight(1f))
          MetricStatCard("Total Revenue", formatNpr(state.accounting.totalRevenue), Icons.Filled.Payments, BrandSaffron, Modifier.weight(1f))
        }
      }
      item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricStatCard("Customers", "$customers", Icons.Filled.People, BrandEmerald, Modifier.weight(1f))
          MetricStatCard("Drivers (On/Off)", "$onlineDrivers / $offlineDrivers", Icons.Filled.TwoWheeler, Color(0xFF1D4ED8), Modifier.weight(1f))
        }
      }
      item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricStatCard("Done / Pending", "$completedRides / $pendingRides", Icons.Filled.Route, BrandEmerald, Modifier.weight(1f))
          MetricStatCard("Cancelled Rides", "$cancelledRides", Icons.Filled.Cancel, BrandCrimson, Modifier.weight(1f))
        }
      }

      item {
        Text("Management Modules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }

      item {
        AdminMenuRow(
          title = "Driver Verification & Commission ($pendingApprovals pending)",
          subtitle = "Inspect licence/bluebook/vehicle docs, approve/reject, collect commission",
          icon = Icons.Filled.ElectricRickshaw,
          onClick = onOpenDrivers,
          testTag = "admin_menu_drivers",
        )
      }
      if (isSuperAdmin || perm?.canManageCustomers == true) {
        item { AdminMenuRow("Customer Management", "View customer profiles & block/unblock", Icons.Filled.People, onOpenCustomers, "admin_menu_customers") }
      }
      if (isSuperAdmin || perm?.canMonitorRides == true) {
        item { AdminMenuRow("Ride & Fleet Monitoring", "Live requests, active trips, status override", Icons.Filled.LocalTaxi, onOpenRides, "admin_menu_rides") }
      }
      if (isSuperAdmin || perm?.canViewLimitedFinance == true) {
        item { AdminMenuRow("Company Accounting & P&L", "Cash/Digital income, expenses, refunds, net profit", Icons.Filled.AccountBalance, onOpenAccounting, "admin_menu_accounting") }
      }
      item { AdminMenuRow("Reports & Analytics", "Daily/Weekly/Monthly/Yearly & driver reports", Icons.Filled.Assessment, onOpenReports, "admin_menu_reports") }
      item { AdminMenuRow("Staff, Complaints & Audit Logs", "Role permissions, tickets & activity logs", Icons.Filled.Security, onOpenStaff, "admin_menu_staff") }
      if (isSuperAdmin) {
        item { AdminMenuRow("Service Area & System Settings", "Barbardiya boundary, rates, expansion & OTP", Icons.Filled.Tune, onOpenSettings, "admin_menu_settings") }
      }
    }
  }
}

@Composable
private fun AdminMenuRow(
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  testTag: String,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Icon(icon, contentDescription = title, tint = BrandEmerald)
      Column(Modifier.weight(1f)) {
        Text(title, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Icon(Icons.Filled.ChevronRight, null)
    }
  }
}

private enum class DriverFilterTab(val label: String) {
  ALL("All"),
  PENDING("Pending"),
  BIKE("Bike"),
  AUTO("Auto"),
  APPROVED("Approved"),
  REJECTED("Rejected"),
}

@Composable
fun DriverManagementScreen(
  language: AppLanguage,
  users: List<UserEntity>,
  profiles: List<DriverProfileEntity>,
  settings: SystemSettingEntity,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onVerifyDriver: (String, DriverVerificationStatus, String) -> Unit,
  onToggleBlock: (String, Boolean) -> Unit,
  onCollectCommission: (String, Double, String) -> Unit,
) {
  val allDrivers = users.filter { it.role == UserRole.DRIVER.name }
  val profileMap = profiles.associateBy { it.userId }
  var selectedFilter by remember { mutableStateOf(DriverFilterTab.ALL) }

  val filteredDrivers = remember(allDrivers, profileMap, selectedFilter) {
    allDrivers.filter { drv ->
      val p = profileMap[drv.id]
      when (selectedFilter) {
        DriverFilterTab.ALL -> true
        DriverFilterTab.PENDING -> p?.verificationStatus == DriverVerificationStatus.PENDING.name
        DriverFilterTab.BIKE -> p?.vehicleCategory == VehicleCategory.BIKE.name
        DriverFilterTab.AUTO -> p?.vehicleCategory == VehicleCategory.AUTO.name
        DriverFilterTab.APPROVED -> p?.verificationStatus == DriverVerificationStatus.APPROVED.name
        DriverFilterTab.REJECTED -> p?.verificationStatus == DriverVerificationStatus.REJECTED.name
      }
    }
  }

  val fleetMarkers = remember(filteredDrivers, profileMap) {
    filteredDrivers.mapNotNull { drv ->
      val p = profileMap[drv.id] ?: return@mapNotNull null
      DriverMapMarker(
        id = drv.id,
        name = drv.fullName,
        vehicleCategory = p.vehicleCategory,
        isOnline = p.isOnline,
        point = GeoPoint(p.currentLat, p.currentLng),
      )
    }
  }

  var collectTarget by remember { mutableStateOf<Pair<UserEntity, DriverProfileEntity>?>(null) }
  var amountText by remember { mutableStateOf("") }
  var notesText by remember { mutableStateOf("") }

  var inspectTarget by remember { mutableStateOf<Pair<UserEntity, DriverProfileEntity>?>(null) }
  var rejectTarget by remember { mutableStateOf<UserEntity?>(null) }
  var rejectReasonText by remember { mutableStateOf("") }

  if (collectTarget != null) {
    val (u, p) = collectTarget!!
    AlertDialog(
      onDismissRequest = { collectTarget = null },
      title = { Text("Collect Commission — ${u.fullName}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Outstanding Balance: ${formatNpr(p.commissionDue)}")
          OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = { Text("Amount Collected (NPR)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = notesText,
            onValueChange = { notesText = it },
            label = { Text("Receipt Notes") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          onCollectCommission(u.id, amountText.toDoubleOrNull() ?: 0.0, notesText)
          collectTarget = null
        }) { Text("Issue Receipt") }
      },
      dismissButton = { TextButton(onClick = { collectTarget = null }) { Text("Cancel") } },
    )
  }

  if (rejectTarget != null) {
    val targetUser = rejectTarget!!
    AlertDialog(
      onDismissRequest = { rejectTarget = null },
      title = { Text("Reject Driver — ${targetUser.fullName}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Provide a clear reason so the driver can correct and resubmit their documents.")
          OutlinedTextField(
            value = rejectReasonText,
            onValueChange = { rejectReasonText = it },
            label = { Text("Rejection Reason *") },
            placeholder = { Text("e.g. Bluebook photo blurry or plate number mismatch") },
            modifier = Modifier.fillMaxWidth().testTag("reject_reason_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onVerifyDriver(targetUser.id, DriverVerificationStatus.REJECTED, rejectReasonText)
            rejectTarget = null
            rejectReasonText = ""
          },
          enabled = rejectReasonText.trim().length >= 4,
          colors = ButtonDefaults.buttonColors(containerColor = BrandCrimson),
          modifier = Modifier.testTag("confirm_reject_driver_btn"),
        ) { Text("Confirm Reject") }
      },
      dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("Cancel") } },
    )
  }

  if (inspectTarget != null) {
    val (u, p) = inspectTarget!!
    AlertDialog(
      onDismissRequest = { inspectTarget = null },
      title = { Text("Driver Verification Documents") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text("${u.fullName} • ${u.phone}", fontWeight = FontWeight.Bold)
          Text("Category: ${p.vehicleCategory} • Model: ${p.vehicleModel}")
          Text("Number Plate: ${p.vehiclePlate}", fontWeight = FontWeight.SemiBold, color = BrandEmerald)
          Text("Driving Licence No: ${p.licenseNumber}", fontWeight = FontWeight.SemiBold)
          Text("Status: ${p.verificationStatus}")
          if (p.rejectionReason.isNotBlank()) {
            Text("Last Rejection Note: ${p.rejectionReason}", color = BrandCrimson)
          }
          HorizontalDivider()
          AdminDocPreviewCard("1. Driver Profile Photo", u.photoUri)
          AdminDocPreviewCard("2. Driving Licence Photo", p.documentUri)
          AdminDocPreviewCard("3. Vehicle Bluebook Photo", p.bluebookPhotoUri)
          AdminDocPreviewCard("4. Vehicle Photo", p.vehiclePhotoUri)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onVerifyDriver(u.id, DriverVerificationStatus.APPROVED, "")
            inspectTarget = null
          },
        ) { Text("Approve") }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              inspectTarget = null
              rejectTarget = u
              rejectReasonText = p.rejectionReason
            },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandCrimson),
          ) { Text("Reject") }
          TextButton(onClick = { inspectTarget = null }) { Text("Close") }
        }
      },
    )
  }

  Scaffold(
    topBar = { NagarTopBar("Driver Management", "${allDrivers.size} registered drivers", onBack, language, onLanguageChange) },
  ) { pad ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(pad),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        BarbardiyaInteractiveMap(
          pickup = null,
          drop = null,
          fleetDrivers = fleetMarkers,
          allowedMunicipalitiesCsv = settings.allowedMunicipalitiesCsv,
          language = language,
          showExternalMapsButton = false,
          modifier = Modifier.fillMaxWidth().height(190.dp),
        )
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(DriverFilterTab.entries) { tab ->
            FilterChip(
              selected = selectedFilter == tab,
              onClick = { selectedFilter = tab },
              label = { Text(tab.label) },
              modifier = Modifier.testTag("driver_filter_${tab.name.lowercase()}"),
            )
          }
        }
      }

      items(filteredDrivers, key = { it.id }) { drv ->
        val p = profileMap[drv.id]
        val statusColor = when (p?.verificationStatus) {
          DriverVerificationStatus.APPROVED.name -> BrandEmerald
          DriverVerificationStatus.REJECTED.name -> BrandCrimson
          else -> BrandSaffron
        }
        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              UserAvatar(drv.fullName, drv.photoUri, 42)
              Column(Modifier.weight(1f)) {
                Text(drv.fullName, fontWeight = FontWeight.Bold)
                Text("${p?.vehicleCategory ?: ""} • ${p?.vehicleModel ?: ""} (${p?.vehiclePlate ?: ""})", style = MaterialTheme.typography.bodyMedium)
                Text("License: ${p?.licenseNumber ?: ""} • Status: ${p?.verificationStatus ?: ""}", style = MaterialTheme.typography.labelSmall, color = statusColor, fontWeight = FontWeight.Bold)
              }
            }
            if (p != null) {
              Text("Earnings: ${formatNpr(p.totalEarnings)} • Due: ${formatNpr(p.commissionDue)} • Paid: ${formatNpr(p.commissionPaid)}", style = MaterialTheme.typography.bodyMedium)
              if (p.rejectionReason.isNotBlank()) {
                Text("Rejection Reason: ${p.rejectionReason}", style = MaterialTheme.typography.labelMedium, color = BrandCrimson)
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
              if (p != null) {
                OutlinedButton(
                  onClick = { inspectTarget = drv to p },
                  modifier = Modifier.weight(1f).testTag("inspect_docs_${drv.id}"),
                ) {
                  Icon(Icons.Filled.Description, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("View Docs")
                }
              }
              if (p?.verificationStatus != DriverVerificationStatus.APPROVED.name) {
                Button(
                  onClick = { onVerifyDriver(drv.id, DriverVerificationStatus.APPROVED, "") },
                  modifier = Modifier.weight(1f).testTag("approve_drv_${drv.id}"),
                ) { Text("Approve") }
              }
              if (p?.verificationStatus != DriverVerificationStatus.REJECTED.name) {
                OutlinedButton(
                  onClick = {
                    rejectTarget = drv
                    rejectReasonText = p?.rejectionReason ?: ""
                  },
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandCrimson),
                  modifier = Modifier.weight(1f).testTag("reject_drv_${drv.id}"),
                ) { Text("Reject") }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
              if (p != null && p.commissionDue > 0.0) {
                OutlinedButton(
                  onClick = {
                    collectTarget = drv to p
                    amountText = p.commissionDue.toInt().toString()
                    notesText = "Cash / eSewa verified"
                  },
                  modifier = Modifier.weight(1f),
                ) { Text("Collect Due") }
              }
              OutlinedButton(
                onClick = { onToggleBlock(drv.id, !drv.isBlocked) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (drv.isBlocked) BrandEmerald else BrandCrimson),
                modifier = Modifier.weight(1f),
              ) { Text(if (drv.isBlocked) "Unblock" else "Block") }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminDocPreviewCard(title: String, uri: String) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    if (uri.isNotBlank()) {
      AsyncImage(
        model = uri,
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(10.dp)),
      )
    } else {
      Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().height(56.dp)) {
        Box(contentAlignment = Alignment.Center) {
          Text("No image attached for seeded demo profile", style = MaterialTheme.typography.labelSmall)
        }
      }
    }
  }
}

@Composable
fun CustomerManagementScreen(
  language: AppLanguage,
  users: List<UserEntity>,
  rides: List<RideEntity>,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onToggleBlock: (String, Boolean) -> Unit,
) {
  val customers = users.filter { it.role == UserRole.CUSTOMER.name }
  Scaffold(
    topBar = { NagarTopBar("Customer Management", "${customers.size} customers", onBack, language, onLanguageChange) },
  ) { pad ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(pad),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(customers, key = { it.id }) { c ->
        val rideCount = rides.count { it.customerId == c.id }
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            UserAvatar(c.fullName, c.photoUri, 42)
            Column(Modifier.weight(1f)) {
              Text(c.fullName, fontWeight = FontWeight.Bold)
              Text("${c.phone} • Ward ${c.wardNumber}", style = MaterialTheme.typography.bodyMedium)
              Text("Rides: $rideCount • ★ ${c.ratingAvg} • ${if (c.isBlocked) "BLOCKED" else "ACTIVE"}", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
              onClick = { onToggleBlock(c.id, !c.isBlocked) },
              colors = ButtonDefaults.outlinedButtonColors(contentColor = if (c.isBlocked) BrandEmerald else BrandCrimson),
            ) { Text(if (c.isBlocked) "Unblock" else "Block") }
          }
        }
      }
    }
  }
}

@Composable
fun RideManagementScreen(
  language: AppLanguage,
  rides: List<RideEntity>,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onCancelRide: (String, String) -> Unit,
) {
  Scaffold(
    topBar = { NagarTopBar("Ride Management", "${rides.size} total rides", onBack, language, onLanguageChange) },
  ) { pad ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(pad),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(rides, key = { it.id }) { r ->
        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${r.vehicleCategory} • ${r.status}", fontWeight = FontWeight.Bold, color = BrandEmerald)
              Text("NPR ${r.finalFare} (${r.paymentStatus})", fontWeight = FontWeight.Bold)
            }
            Text("Customer: ${r.customerName} | Driver: ${r.driverName ?: "Unassigned"}", style = MaterialTheme.typography.bodyMedium)
            Text("${r.pickupName} → ${r.dropName}", style = MaterialTheme.typography.bodyMedium)
            Text(formatTimestamp(r.createdAt), style = MaterialTheme.typography.labelSmall)
            if (r.status !in listOf(RideStatus.COMPLETED.name, RideStatus.CANCELLED.name)) {
              OutlinedButton(
                onClick = { onCancelRide(r.id, "Cancelled by Admin dispatch") },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandCrimson),
              ) { Text("Force Cancel Ride") }
            }
          }
        }
      }
    }
  }
}
