package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.localization.AppLanguage
import com.example.data.local.VehicleCategory
import com.example.ui.components.NagarTopBar
import com.example.ui.components.PhotoPickerField
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald

@Composable
fun CustomerLoginScreen(
  language: AppLanguage,
  errorMessage: String?,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onLogin: (String, String) -> Unit,
  onGoRegister: () -> Unit,
  onQuickDemo: () -> Unit,
) {
  var phone by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (language == AppLanguage.NE) "ग्राहक लग-इन" else "Customer Sign In",
        subtitle = "Barbardiya Ride Service",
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
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (language == AppLanguage.NE) "आफ्नो मोबाइल नम्बर र पासवर्ड राख्नुहोस्" else "Sign in with your mobile number & password",
        style = MaterialTheme.typography.titleMedium,
      )
      if (!errorMessage.isNullOrBlank()) {
        Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
      }
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("Mobile Number (e.g. 9848112233)") },
        leadingIcon = { Icon(Icons.Filled.Phone, null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("customer_login_phone"),
      )
      OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("Password") },
        leadingIcon = { Icon(Icons.Filled.Lock, null) },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("customer_login_password"),
      )
      Button(
        onClick = { onLogin(phone, password) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("customer_login_submit"),
      ) {
        Text("Sign In as Customer", fontWeight = FontWeight.Bold)
      }
      OutlinedButton(
        onClick = onQuickDemo,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Text("Demo Login: Aashish Pun (9848112233 / 123456)")
      }
      TextButton(onClick = onGoRegister, modifier = Modifier.align(Alignment.CenterHorizontally).testTag("customer_go_register")) {
        Text("New to Nagar Pathau? Register here")
      }
    }
  }
}

@Composable
fun CustomerRegisterScreen(
  language: AppLanguage,
  errorMessage: String?,
  otpRequired: Boolean,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onRegister: (fullName: String, phone: String, address: String, ward: Int, password: String, confirm: String, photoUri: String) -> Unit,
) {
  var fullName by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var ward by remember { mutableIntStateOf(6) }
  var password by remember { mutableStateOf("") }
  var confirm by remember { mutableStateOf("") }
  var photoUri by remember { mutableStateOf("") }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (language == AppLanguage.NE) "ग्राहक दर्ता" else "Customer Registration",
        subtitle = "Barbardiya Municipality",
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
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (!errorMessage.isNullOrBlank()) {
        Text(errorMessage, color = MaterialTheme.colorScheme.error)
      }
      PhotoPickerField(label = "Profile Photo (Optional)", photoUri = photoUri, onPhotoPicked = { photoUri = it })
      OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, leadingIcon = { Icon(Icons.Filled.Person, null) }, modifier = Modifier.fillMaxWidth().testTag("cust_reg_name"))
      OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") }, leadingIcon = { Icon(Icons.Filled.Phone, null) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth().testTag("cust_reg_phone"))
      OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Local Address (Tole / Chowk)") }, leadingIcon = { Icon(Icons.Filled.Home, null) }, modifier = Modifier.fillMaxWidth().testTag("cust_reg_address"))
      Text("Municipal Ward (1–11)", style = MaterialTheme.typography.labelLarge)
      WardSelectorRow(selectedWard = ward, onWardSelected = { ward = it })
      OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth().testTag("cust_reg_pass"))
      OutlinedTextField(value = confirm, onValueChange = { confirm = it }, label = { Text("Confirm Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth().testTag("cust_reg_confirm"))
      if (otpRequired) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
          Text("OTP policy is enabled by Admin.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
        }
      }
      Button(
        onClick = { onRegister(fullName, phone, address, ward, password, confirm, photoUri) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("cust_reg_submit"),
      ) {
        Text("Create Customer Account", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun DriverLoginScreen(
  language: AppLanguage,
  errorMessage: String?,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onLogin: (String, String) -> Unit,
  onGoRegister: () -> Unit,
  onQuickBikeDemo: () -> Unit,
  onQuickAutoDemo: () -> Unit,
) {
  var phone by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (language == AppLanguage.NE) "चालक लग-इन" else "Driver Partner Sign In",
        subtitle = "Bike & Auto Partners",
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
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (!errorMessage.isNullOrBlank()) {
        Text(errorMessage, color = MaterialTheme.colorScheme.error)
      }
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("Driver Mobile Number") },
        leadingIcon = { Icon(Icons.Filled.Phone, null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("driver_login_phone"),
      )
      OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("Password") },
        leadingIcon = { Icon(Icons.Filled.Lock, null) },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("driver_login_password"),
      )
      Button(
        onClick = { onLogin(phone, password) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("driver_login_submit"),
      ) {
        Text("Sign In to Driver Portal", fontWeight = FontWeight.Bold)
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onQuickBikeDemo, modifier = Modifier.weight(1f)) {
          Text("Demo Bike Driver")
        }
        OutlinedButton(onClick = onQuickAutoDemo, modifier = Modifier.weight(1f)) {
          Text("Demo Auto Driver")
        }
      }
      TextButton(onClick = onGoRegister, modifier = Modifier.align(Alignment.CenterHorizontally).testTag("driver_go_register")) {
        Text("Become a Nagar Pathau Driver? Register")
      }
    }
  }
}

@Composable
fun DriverRegisterScreen(
  language: AppLanguage,
  errorMessage: String?,
  enabledCategoriesCsv: String,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onRegister: (
    fullName: String,
    phone: String,
    address: String,
    ward: Int,
    password: String,
    licenseNumber: String,
    vehicleCategory: String,
    vehicleModel: String,
    vehiclePlate: String,
    photoUri: String,
    documentUri: String,
    bluebookPhotoUri: String,
    vehiclePhotoUri: String,
  ) -> Unit,
) {
  var fullName by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var ward by remember { mutableIntStateOf(6) }
  var password by remember { mutableStateOf("") }
  var licenseNumber by remember { mutableStateOf("") }
  var vehicleCategory by remember { mutableStateOf(VehicleCategory.BIKE.name) }
  var vehicleModel by remember { mutableStateOf("") }
  var vehiclePlate by remember { mutableStateOf("") }
  var photoUri by remember { mutableStateOf("") }
  var documentUri by remember { mutableStateOf("") }
  var bluebookUri by remember { mutableStateOf("") }
  var vehicleUri by remember { mutableStateOf("") }

  val categories = remember(enabledCategoriesCsv) {
    enabledCategoriesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
  }

  val allFieldsCompleted = fullName.isNotBlank() &&
    phone.isNotBlank() &&
    address.isNotBlank() &&
    password.length >= 4 &&
    licenseNumber.isNotBlank() &&
    vehicleModel.isNotBlank() &&
    vehiclePlate.isNotBlank() &&
    photoUri.isNotBlank() &&
    documentUri.isNotBlank() &&
    bluebookUri.isNotBlank() &&
    vehicleUri.isNotBlank()

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (language == AppLanguage.NE) "चालक दर्ता" else "Driver Registration",
        subtitle = "Mandatory Document Verification",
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
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
          "Both Bike & Auto drivers must upload: (1) Profile Photo, (2) Driving Licence, (3) Vehicle Bluebook, and (4) Vehicle Photo before submission.",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(12.dp),
        )
      }

      if (!errorMessage.isNullOrBlank()) {
        Text(errorMessage, color = BrandCrimson, fontWeight = FontWeight.SemiBold)
      }

      Text("Vehicle Category *", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.forEach { cat ->
          FilterChip(
            selected = vehicleCategory == cat,
            onClick = { vehicleCategory = cat },
            label = { Text(if (cat == "BIKE") "Bike Driver" else if (cat == "AUTO") "Auto Driver" else cat) },
            leadingIcon = {
              Icon(
                if (cat == "BIKE") Icons.Filled.TwoWheeler else Icons.Filled.ElectricRickshaw,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            },
          )
        }
      }

      OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth().testTag("drv_reg_name"))
      OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth().testTag("drv_reg_phone"))
      OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Barbardiya Address *") }, modifier = Modifier.fillMaxWidth().testTag("drv_reg_address"))
      Text("Municipal Ward (1–11)", style = MaterialTheme.typography.labelLarge)
      WardSelectorRow(selectedWard = ward, onWardSelected = { ward = it })
      OutlinedTextField(value = licenseNumber, onValueChange = { licenseNumber = it }, label = { Text("Driving Licence Number *") }, modifier = Modifier.fillMaxWidth().testTag("drv_reg_license"))
      OutlinedTextField(value = vehicleModel, onValueChange = { vehicleModel = it }, label = { Text("Vehicle Model (e.g. Bajaj Pulsar / RE Auto) *") }, modifier = Modifier.fillMaxWidth().testTag("drv_reg_model"))
      OutlinedTextField(value = vehiclePlate, onValueChange = { vehiclePlate = it }, label = { Text("Vehicle Registration / Number Plate *") }, modifier = Modifier.fillMaxWidth().testTag("drv_reg_plate"))
      OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("Password (min 4 chars) *") },
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth().testTag("drv_reg_pass"),
      )

      Text("Mandatory Document Uploads *", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      PhotoPickerField(label = "1. Driver Profile Photo *", photoUri = photoUri, onPhotoPicked = { photoUri = it }, modifier = Modifier.testTag("drv_pick_profile"))
      PhotoPickerField(label = "2. Driving Licence Photo *", photoUri = documentUri, onPhotoPicked = { documentUri = it }, modifier = Modifier.testTag("drv_pick_licence"))
      PhotoPickerField(label = "3. Vehicle Bluebook Photo *", photoUri = bluebookUri, onPhotoPicked = { bluebookUri = it }, modifier = Modifier.testTag("drv_pick_bluebook"))
      PhotoPickerField(label = "4. Vehicle Photo (Front & Plate) *", photoUri = vehicleUri, onPhotoPicked = { vehicleUri = it }, modifier = Modifier.testTag("drv_pick_vehicle"))

      // Upload Preview Grid before submission
      if (photoUri.isNotBlank() || documentUri.isNotBlank() || bluebookUri.isNotBlank() || vehicleUri.isNotBlank()) {
        Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
          Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Document Upload Preview", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              DocPreviewTile("Profile", photoUri, Modifier.weight(1f))
              DocPreviewTile("Licence", documentUri, Modifier.weight(1f))
              DocPreviewTile("Bluebook", bluebookUri, Modifier.weight(1f))
              DocPreviewTile("Vehicle", vehicleUri, Modifier.weight(1f))
            }
          }
        }
      }

      if (!allFieldsCompleted) {
        Text(
          "Complete all mandatory fields and upload all 4 required photos to submit registration.",
          style = MaterialTheme.typography.labelMedium,
          color = BrandCrimson,
        )
      }

      Button(
        onClick = {
          onRegister(
            fullName, phone, address, ward, password,
            licenseNumber, vehicleCategory, vehicleModel, vehiclePlate,
            photoUri, documentUri, bluebookUri, vehicleUri,
          )
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("driver_reg_submit"),
      ) {
        Text("Submit Registration", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun DocPreviewTile(label: String, uri: String, modifier: Modifier = Modifier) {
  Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
    if (uri.isNotBlank()) {
      AsyncImage(
        model = uri,
        contentDescription = label,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
      )
    } else {
      Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(64.dp)) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Filled.ImageNotSupported, contentDescription = null, modifier = Modifier.size(20.dp))
        }
      }
    }
    Spacer(Modifier.height(4.dp))
    Text(label, style = MaterialTheme.typography.labelSmall)
  }
}

@Composable
fun AdminLoginScreen(
  language: AppLanguage,
  errorMessage: String?,
  onLanguageChange: (AppLanguage) -> Unit,
  onBack: () -> Unit,
  onLogin: (String, String) -> Unit,
) {
  var emailOrPhone by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }

  Scaffold(
    topBar = {
      NagarTopBar(
        title = if (language == AppLanguage.NE) "कम्पनी प्रशासन लग-इन" else "Company Admin Login",
        subtitle = "Authorized Administrators Only",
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
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(Icons.Filled.VerifiedUser, null, tint = BrandEmerald)
          Column {
            Text("Restricted Company Access", fontWeight = FontWeight.Bold)
            Text(
              "Public registration is disabled for company accounts. Only accounts created by the Company Owner / Super Admin can sign in.",
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }
      if (!errorMessage.isNullOrBlank()) {
        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Text(errorMessage, color = BrandCrimson, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold)
        }
      }
      OutlinedTextField(
        value = emailOrPhone,
        onValueChange = { emailOrPhone = it },
        label = { Text("Authorized Admin Email or Mobile") },
        leadingIcon = { Icon(Icons.Filled.Email, null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("admin_login_email"),
      )
      OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("Admin Password") },
        leadingIcon = { Icon(Icons.Filled.Lock, null) },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("admin_login_password"),
      )
      Button(
        onClick = { onLogin(emailOrPhone, password) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_login_submit"),
      ) {
        Text("Authenticate & Open Dashboard", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun AccessDeniedScreen(
  message: String,
  onBackHome: () -> Unit,
  onGoAdminLogin: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
    Card(
      shape = RoundedCornerShape(22.dp),
      border = BorderStroke(1.5.dp, BrandCrimson),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(Icons.Filled.GppMaybe, contentDescription = "Access Denied", tint = BrandCrimson, modifier = Modifier.size(52.dp))
        Text("Access Denied", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = BrandCrimson)
        Text(message, style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onBackHome, modifier = Modifier.fillMaxWidth()) { Text("Return to Home") }
        OutlinedButton(onClick = onGoAdminLogin, modifier = Modifier.fillMaxWidth()) { Text("Company Admin Sign In") }
      }
    }
  }
}

@Composable
fun WardSelectorRow(
  selectedWard: Int,
  onWardSelected: (Int) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      (1..6).forEach { w ->
        FilterChip(
          selected = selectedWard == w,
          onClick = { onWardSelected(w) },
          label = { Text("W$w", style = MaterialTheme.typography.labelSmall) },
        )
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      (7..11).forEach { w ->
        FilterChip(
          selected = selectedWard == w,
          onClick = { onWardSelected(w) },
          label = { Text("W$w", style = MaterialTheme.typography.labelSmall) },
        )
      }
    }
  }
}
