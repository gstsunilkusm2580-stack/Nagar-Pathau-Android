package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.localization.AppLanguage
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandSaffron
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LanguageToggleChip(
  language: AppLanguage,
  onToggle: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = { onToggle(if (language == AppLanguage.EN) AppLanguage.NE else AppLanguage.EN) },
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.primaryContainer,
    modifier = modifier.testTag("language_toggle_chip"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(Icons.Filled.Translate, contentDescription = "Language", tint = BrandEmerald, modifier = Modifier.size(16.dp))
      Text(
        text = if (language == AppLanguage.NE) "नेपाली / EN" else "EN / नेपाली",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NagarTopBar(
  title: String,
  subtitle: String? = null,
  onBack: (() -> Unit)? = null,
  language: AppLanguage,
  onLanguageChange: (AppLanguage) -> Unit,
  actions: @Composable RowScope.() -> Unit = {},
) {
  TopAppBar(
    title = {
      Column {
        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!subtitle.isNullOrBlank()) {
          Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    },
    navigationIcon = {
      if (onBack != null) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
      }
    },
    actions = {
      actions()
      LanguageToggleChip(language = language, onToggle = onLanguageChange, modifier = Modifier.padding(end = 8.dp))
    },
  )
}

@Composable
fun VehicleServiceCard(
  title: String,
  subtitle: String,
  fareEstimate: String,
  imageRes: Int,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    ),
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) BrandEmerald else MaterialTheme.colorScheme.outline,
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 4.dp else 1.dp),
    modifier = modifier.testTag(testTag),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Image(
        painter = painterResource(id = imageRes),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxWidth()
          .height(92.dp)
          .clip(RoundedCornerShape(14.dp)),
      )
      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Surface(
          color = if (selected) BrandEmerald else MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = fareEstimate,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }
      }
      Spacer(Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun PhotoPickerField(
  label: String,
  photoUri: String,
  onPhotoPicked: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    uri?.let { onPhotoPicked(it.toString()) }
  }
  OutlinedCard(
    onClick = { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
    shape = RoundedCornerShape(14.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (photoUri.isNotBlank()) {
        AsyncImage(
          model = photoUri,
          contentDescription = label,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(46.dp).clip(CircleShape),
        )
      } else {
        Box(
          modifier = Modifier.size(46.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.AddAPhoto, contentDescription = label, tint = BrandEmerald)
        }
      }
      Column(Modifier.weight(1f)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(
          text = if (photoUri.isNotBlank()) "Photo attached" else "Tap to choose photo (Photo Picker)",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(Icons.Filled.Upload, contentDescription = null, tint = BrandEmerald)
    }
  }
}

@Composable
fun SosEmergencyDialog(
  helpline: String,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Filled.Warning, contentDescription = "SOS", tint = BrandCrimson, modifier = Modifier.size(34.dp)) },
    title = { Text("Emergency SOS — Barbardiya", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("If you feel unsafe during a ride, contact Nepal Police (100) or Barbardiya Municipal Dispatch immediately.")
        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(12.dp)) {
          Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text("Helpline: $helpline", fontWeight = FontWeight.Bold, color = BrandCrimson)
            Text("Area: Barbardiya Municipality, Bardiya", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:100")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          try { context.startActivity(intent) } catch (_: Exception) {}
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = BrandCrimson),
      ) {
        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Call 100")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
fun StarRatingBar(
  rating: Int,
  onRatingSelected: (Int) -> Unit,
) {
  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    (1..5).forEach { star ->
      IconButton(
        onClick = { onRatingSelected(star) },
        modifier = Modifier.size(44.dp),
      ) {
        Icon(
          imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarBorder,
          contentDescription = "$star stars",
          tint = if (star <= rating) BrandSaffron else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(32.dp),
        )
      }
    }
  }
}

@Composable
fun MetricStatCard(
  title: String,
  value: String,
  icon: ImageVector,
  accent: Color = BrandEmerald,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Box(
        modifier = Modifier.size(34.dp).background(accent.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
      }
      Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
fun UserAvatar(
  name: String,
  photoUri: String,
  sizeDp: Int = 44,
) {
  if (photoUri.isNotBlank()) {
    AsyncImage(
      model = photoUri,
      contentDescription = name,
      contentScale = ContentScale.Crop,
      modifier = Modifier.size(sizeDp.dp).clip(CircleShape),
    )
  } else {
    val initials = name.trim().split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
    Box(
      modifier = Modifier.size(sizeDp.dp).background(BrandEmerald, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Text(initials.ifBlank { "NP" }, color = Color.White, fontWeight = FontWeight.Bold)
    }
  }
}

fun formatNpr(amount: Double): String = "NPR ${"%,.0f".format(amount)}"
fun formatNprInt(amount: Int): String = "NPR $amount"

fun formatTimestamp(ms: Long): String {
  val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
  return fmt.format(Date(ms))
}

@Composable
fun BrandMiniLogo(modifier: Modifier = Modifier) {
  Image(
    painter = painterResource(id = R.drawable.img_app_icon_fg),
    contentDescription = "Nagar Pathau Logo",
    contentScale = ContentScale.Crop,
    modifier = modifier.clip(RoundedCornerShape(14.dp)),
  )
}
