package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.AppLanguage
import com.example.core.localization.AppStrings
import com.example.data.local.UserEntity
import com.example.ui.components.BrandMiniLogo
import com.example.ui.components.LanguageToggleChip
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldDark
import com.example.ui.theme.BrandSaffron
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
  isReady: Boolean,
  currentUser: UserEntity?,
  language: AppLanguage,
  onFinished: (UserEntity?) -> Unit,
) {
  val alphaAnim = remember { Animatable(0f) }

  LaunchedEffect(isReady) {
    alphaAnim.animateTo(1f, animationSpec = tween(550))
    if (isReady) {
      delay(1000)
      onFinished(currentUser)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(BrandEmeraldDark, BrandEmerald, Color(0xFF0E8059))))
      .systemBarsPadding()
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
      modifier = Modifier.alpha(alphaAnim.value),
    ) {
      BrandMiniLogo(modifier = Modifier.size(116.dp))
      Text(
        text = "NAGAR PATHAU",
        style = MaterialTheme.typography.displayLarge,
        color = Color.White,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "नगर पठाउ • बार्बर्दिया",
        style = MaterialTheme.typography.headlineMedium,
        color = BrandSaffron,
        fontWeight = FontWeight.Bold,
      )
      Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
      ) {
        Text(
          text = AppStrings.tagline.get(language),
          style = MaterialTheme.typography.bodyLarge,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
      }
      Spacer(Modifier.height(12.dp))
      CircularProgressIndicator(color = BrandSaffron, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
      Text(
        text = AppStrings.serviceRegion.get(language),
        style = MaterialTheme.typography.labelMedium,
        color = Color.White.copy(alpha = 0.85f),
      )
    }
  }
}

@Composable
fun WelcomeScreen(
  language: AppLanguage,
  onLanguageChange: (AppLanguage) -> Unit,
  onCustomerClick: () -> Unit,
  onDriverClick: () -> Unit,
  onAdminClick: () -> Unit,
  onQuickDemoCustomer: () -> Unit,
  onQuickDemoDriver: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .systemBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BrandMiniLogo(modifier = Modifier.size(44.dp))
        Column {
          Text(AppStrings.brandTitle.get(language), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(AppStrings.allWardsBadge.get(language), style = MaterialTheme.typography.labelSmall, color = BrandEmerald)
        }
      }
      LanguageToggleChip(language = language, onToggle = onLanguageChange)
    }

    Card(
      shape = RoundedCornerShape(24.dp),
      elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(modifier = Modifier.height(190.dp).fillMaxWidth()) {
        Image(
          painter = painterResource(id = R.drawable.img_hero_barbardiya),
          contentDescription = "Barbardiya Municipality Bike and Auto Ride",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC063B28)))),
        )
        Column(
          modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
        ) {
          Text(
            text = AppStrings.serviceRegion.get(language),
            style = MaterialTheme.typography.labelMedium,
            color = BrandSaffron,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = AppStrings.tagline.get(language),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    Text(
      text = AppStrings.welcomeTitle.get(language),
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Bold,
    )

    PortalChoiceCard(
      title = AppStrings.customerPortal.get(language),
      subtitle = AppStrings.customerPortalSub.get(language),
      icon = Icons.Filled.TwoWheeler,
      accent = BrandEmerald,
      onClick = onCustomerClick,
      testTag = "portal_customer_card",
    )

    PortalChoiceCard(
      title = AppStrings.driverPortal.get(language),
      subtitle = AppStrings.driverPortalSub.get(language),
      icon = Icons.Filled.ElectricRickshaw,
      accent = BrandSaffron,
      onClick = onDriverClick,
      testTag = "portal_driver_card",
    )

    PortalChoiceCard(
      title = AppStrings.adminPortal.get(language),
      subtitle = AppStrings.adminPortalSub.get(language),
      icon = Icons.Filled.AdminPanelSettings,
      accent = Color(0xFF1E3A8A),
      onClick = onAdminClick,
      testTag = "portal_admin_card",
    )

    // Quick preview ONLY for Customer & Driver (Company Admin strictly requires password login)
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (language == AppLanguage.NE) "छिटो ग्राहक / चालक डेमो प्रवेश" else "Quick Customer / Driver Preview",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = onQuickDemoCustomer,
            modifier = Modifier.weight(1f).testTag("demo_customer_btn"),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
          ) { Text("Customer Demo", style = MaterialTheme.typography.labelMedium) }
          OutlinedButton(
            onClick = onQuickDemoDriver,
            modifier = Modifier.weight(1f).testTag("demo_driver_btn"),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
          ) { Text("Driver Demo", style = MaterialTheme.typography.labelMedium) }
        }
      }
    }
  }
}

@Composable
private fun PortalChoiceCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(50.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(28.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = accent)
    }
  }
}
