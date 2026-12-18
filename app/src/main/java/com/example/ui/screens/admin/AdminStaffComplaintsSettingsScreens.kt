package com.example.ui.screens.admin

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppLanguage
import com.example.data.local.*
import com.example.ui.components.NagarTopBar
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandSaffron

@Composable
fun StaffAndComplaintsScreen(
  language: AppLanguage,
  currentUser: UserEntity?,
  users: List<UserEntity>,
  staffPermissions: List<StaffPermissionEntity>,
  complaints: List<ComplaintEntity>,
  activityLogs: List<AdminActivityLogEntity>,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onCreateStaff: (String, String, String, String, String, UserRole, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
  onUpdatePermission: (StaffPermissionEntity) -> Unit,
  onRespondComplaint: (ComplaintEntity, String, String) -> Unit,
  onBroadcastNotice: (String, String, String, String, String) -> Unit,
) {
  val isSuperAdmin = currentUser?.role == UserRole.SUPER_ADMIN.name
  var tab by remember { mutableIntStateOf(0) }
  var showCreateDialog by remember { mutableStateOf(false) }

  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var role by remember { mutableStateOf(UserRole.STAFF) }
  var pCust by remember { mutableStateOf(true) }
  var pDrv by remember { mutableStateOf(true) }
  var pRides by remember { mutableStateOf(true) }
  var pCmp by remember { mutableStateOf(true) }
  var pFin by remember { mutableStateOf(false) }

  var replyTarget by remember { mutableStateOf<ComplaintEntity?>(null) }
  var replyText by remember { mutableStateOf("") }

  var noticeTitle by remember { mutableStateOf("") }
  var noticeBody by remember { mutableStateOf("") }
  var noticeRole by remember { mutableStateOf("ALL") }

  if (showCreateDialog && isSuperAdmin) {
    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text("Create Staff / Admin Account") },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = role == UserRole.STAFF, onClick = { role = UserRole.STAFF }, label = { Text("Staff") })
            FilterChip(selected = role == UserRole.SUPER_ADMIN, onClick = { role = UserRole.SUPER_ADMIN }, label = { Text("Super Admin") })
          }
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
          if (role == UserRole.STAFF) {
            Text("Staff Permissions", fontWeight = FontWeight.Bold)
            PermCheck("Manage Customers", pCust) { pCust = it }
            PermCheck("Verify Drivers", pDrv) { pDrv = it }
            PermCheck("Monitor Rides", pRides) { pRides = it }
            PermCheck("Handle Complaints", pCmp) { pCmp = it }
            PermCheck("Limited Finance Access", pFin) { pFin = it }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          onCreateStaff(name, phone, email, address, password, role, pCust, pDrv, pRides, pCmp, pFin)
          showCreateDialog = false
          name = ""; phone = ""; email = ""; address = ""; password = ""
        }) { Text("Create") }
      },
      dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } },
    )
  }

  if (replyTarget != null) {
    AlertDialog(
      onDismissRequest = { replyTarget = null },
      title = { Text("Respond to Complaint") },
      text = {
        OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Admin Response") }, minLines = 2, modifier = Modifier.fillMaxWidth())
      },
      confirmButton = {
        Button(onClick = {
          onRespondComplaint(replyTarget!!, "RESOLVED", replyText.ifBlank { "Resolved by Nagar Pathau Admin" })
          replyTarget = null
          replyText = ""
        }) { Text("Mark Resolved") }
      },
      dismissButton = { TextButton(onClick = { replyTarget = null }) { Text("Close") } },
    )
  }

  val staffUsers = users.filter { it.role == UserRole.STAFF.name || it.role == UserRole.SUPER_ADMIN.name }
  val permMap = staffPermissions.associateBy { it.userId }

  Scaffold(
    topBar = { NagarTopBar("Staff, Complaints & Logs", "Role Governance", onBack, language, onLanguageChange) },
    floatingActionButton = {
      if (isSuperAdmin && tab == 0) {
        FloatingActionButton(onClick = { showCreateDialog = true }, containerColor = BrandEmerald) {
          Icon(Icons.Filled.PersonAdd, contentDescription = "Add Staff", tint = androidx.compose.ui.graphics.Color.White)
        }
      }
    },
  ) { pad ->
    Column(modifier = Modifier.fillMaxSize().padding(pad)) {
      TabRow(selectedTabIndex = tab) {
        Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Staff (${staffUsers.size})") })
        Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Complaints (${complaints.size})") })
        Tab(selected = tab == 2, onClick = { tab == 2 }, text = { Text("Notices & Logs") })
      }
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        when (tab) {
          0 -> {
            items(staffUsers, key = { it.id }) { s ->
              val perm = permMap[s.id]
              Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text("${s.fullName} (${s.role})", fontWeight = FontWeight.Bold)
                  Text("${s.email} • ${s.phone}", style = MaterialTheme.typography.bodyMedium)
                  if (s.role == UserRole.STAFF.name && perm != null) {
                    Text("Permissions (Super Admin Controlled):", style = MaterialTheme.typography.labelMedium, color = BrandEmerald)
                    PermSwitch("Customers", perm.canManageCustomers, isSuperAdmin) { onUpdatePermission(perm.copy(canManageCustomers = it)) }
                    PermSwitch("Driver Verification", perm.canVerifyDrivers, isSuperAdmin) { onUpdatePermission(perm.copy(canVerifyDrivers = it)) }
                    PermSwitch("Ride Monitoring", perm.canMonitorRides, isSuperAdmin) { onUpdatePermission(perm.copy(canMonitorRides = it)) }
                    PermSwitch("Complaints", perm.canHandleComplaints, isSuperAdmin) { onUpdatePermission(perm.copy(canHandleComplaints = it)) }
                    PermSwitch("Limited Finance", perm.canViewLimitedFinance, isSuperAdmin) { onUpdatePermission(perm.copy(canViewLimitedFinance = it)) }
                  }
                }
              }
            }
          }
          1 -> {
            items(complaints, key = { it.id }) { c ->
              Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${c.reporterName} (${c.reporterRole})", fontWeight = FontWeight.Bold)
                    Text(c.status, color = if (c.status == "RESOLVED") BrandEmerald else BrandCrimson, fontWeight = FontWeight.Bold)
                  }
                  Text("${c.category} • Target: ${c.targetName}", style = MaterialTheme.typography.labelMedium)
                  Text(c.description)
                  if (c.adminResponse.isNotBlank()) {
                    Text("Response: ${c.adminResponse}", color = BrandEmerald)
                  }
                  if (c.status != "RESOLVED") {
                    Button(onClick = { replyTarget = c }) { Text("Respond & Resolve") }
                  }
                }
              }
            }
          }
          else -> {
            item {
              Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text("Publish Announcement", fontWeight = FontWeight.Bold)
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "CUSTOMER", "DRIVER").forEach { r ->
                      FilterChip(selected = noticeRole == r, onClick = { noticeRole = r }, label = { Text(r) })
                    }
                  }
                  OutlinedTextField(value = noticeTitle, onValueChange = { noticeTitle = it }, label = { Text("Announcement Title") }, modifier = Modifier.fillMaxWidth())
                  OutlinedTextField(value = noticeBody, onValueChange = { noticeBody = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                  Button(onClick = {
                    if (noticeTitle.isNotBlank() && noticeBody.isNotBlank()) {
                      onBroadcastNotice(noticeTitle, noticeTitle, noticeBody, noticeBody, noticeRole)
                      noticeTitle = ""; noticeBody = ""
                    }
                  }, modifier = Modifier.fillMaxWidth()) { Text("Send Announcement") }
                }
              }
            }
            item { Text("Admin Activity Logs (${activityLogs.size})", fontWeight = FontWeight.Bold) }
            items(activityLogs, key = { it.id }) { log ->
              Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                  Text("${log.action} • ${log.actorName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                  Text(log.details, style = MaterialTheme.typography.bodyMedium)
                  Text(formatTimestamp(log.timestamp), style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PermCheck(label: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Checkbox(checked = checked, onCheckedChange = onChanged)
    Text(label, style = MaterialTheme.typography.bodyMedium)
  }
}

@Composable
private fun PermSwitch(label: String, checked: Boolean, enabled: Boolean, onChanged: (Boolean) -> Unit) {
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Switch(checked = checked, onCheckedChange = onChanged, enabled = enabled)
  }
}

@Composable
fun SystemSettingsScreen(
  language: AppLanguage,
  settings: SystemSettingEntity,
  isSuperAdmin: Boolean,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onSaveSettings: (SystemSettingEntity) -> Unit,
) {
  var commPct by remember(settings) { mutableStateOf(settings.commissionPercent.toString()) }
  var fixedComm by remember(settings) { mutableStateOf(settings.fixedCommissionNpr.toString()) }
  var baseBike by remember(settings) { mutableStateOf(settings.baseBikeFare.toString()) }
  var kmBike by remember(settings) { mutableStateOf(settings.perKmBikeFare.toString()) }
  var baseAuto by remember(settings) { mutableStateOf(settings.baseAutoFare.toString()) }
  var kmAuto by remember(settings) { mutableStateOf(settings.perKmAutoFare.toString()) }
  var otpReq by remember(settings) { mutableStateOf(settings.otpRequired) }
  var esewa by remember(settings) { mutableStateOf(settings.esewaEnabled) }
  var khalti by remember(settings) { mutableStateOf(settings.khaltiEnabled) }
  var municipalities by remember(settings) { mutableStateOf(settings.allowedMunicipalitiesCsv) }
  var vehicleCats by remember(settings) { mutableStateOf(settings.enabledVehicleCategoriesCsv) }

  Scaffold(
    topBar = { NagarTopBar("Service Area & Settings", "Super Admin Policy Control", onBack, language, onLanguageChange) },
  ) { pad ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(pad)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(14.dp)) {
        Text(
          "Barbardiya Municipality (All 11 Wards) is the primary authorized zone. Expansion to additional municipalities or vehicle categories requires Super Admin authority.",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(12.dp),
        )
      }

      Text("Commission Policy", fontWeight = FontWeight.Bold)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = commPct, onValueChange = { commPct = it }, label = { Text("Commission %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        OutlinedTextField(value = fixedComm, onValueChange = { fixedComm = it }, label = { Text("Fixed Fee (NPR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
      }

      Text("Tariff Settings (NPR)", fontWeight = FontWeight.Bold)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = baseBike, onValueChange = { baseBike = it }, label = { Text("Bike Base") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        OutlinedTextField(value = kmBike, onValueChange = { kmBike = it }, label = { Text("Bike / km") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = baseAuto, onValueChange = { baseAuto = it }, label = { Text("Auto Base") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        OutlinedTextField(value = kmAuto, onValueChange = { kmAuto = it }, label = { Text("Auto / km") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
      }

      Text("Future Expansion (Super Admin Only)", fontWeight = FontWeight.Bold)
      OutlinedTextField(
        value = municipalities,
        onValueChange = { municipalities = it },
        enabled = isSuperAdmin,
        label = { Text("Allowed Municipalities (comma-separated)") },
        supportingText = { Text("Default: Barbardiya. Add Bansgadhi or Gulariya to test expansion.") },
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = vehicleCats,
        onValueChange = { vehicleCats = it },
        enabled = isSuperAdmin,
        label = { Text("Enabled Vehicle Categories") },
        supportingText = { Text("Initial: BIKE,AUTO. Super Admin can add DELIVERY, E_RICKSHAW, etc.") },
        modifier = Modifier.fillMaxWidth(),
      )

      PermSwitch("Require OTP on Registration", otpReq, isSuperAdmin) { otpReq = it }
      PermSwitch("Enable eSewa Payments", esewa, isSuperAdmin) { esewa = it }
      PermSwitch("Enable Khalti Payments", khalti, isSuperAdmin) { khalti = it }

      Button(
        onClick = {
          onSaveSettings(
            settings.copy(
              commissionPercent = commPct.toDoubleOrNull() ?: settings.commissionPercent,
              fixedCommissionNpr = fixedComm.toIntOrNull() ?: settings.fixedCommissionNpr,
              baseBikeFare = baseBike.toIntOrNull() ?: settings.baseBikeFare,
              perKmBikeFare = kmBike.toIntOrNull() ?: settings.perKmBikeFare,
              baseAutoFare = baseAuto.toIntOrNull() ?: settings.baseAutoFare,
              perKmAutoFare = kmAuto.toIntOrNull() ?: settings.perKmAutoFare,
              otpRequired = otpReq,
              esewaEnabled = esewa,
              khaltiEnabled = khalti,
              allowedMunicipalitiesCsv = municipalities.ifBlank { "Barbardiya" },
              enabledVehicleCategoriesCsv = vehicleCats.ifBlank { "BIKE,AUTO" },
            )
          )
        },
        enabled = isSuperAdmin,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp),
      ) {
        Text("Save System Settings", fontWeight = FontWeight.Bold)
      }
    }
  }
}
