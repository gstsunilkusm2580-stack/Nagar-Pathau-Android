package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.geo.BarbardiyaBoundary
import com.example.core.geo.GeoPoint
import com.example.core.geo.LocationHelper
import com.example.core.geo.PlaceCategory
import com.example.core.localization.AppLanguage
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandSaffron
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.*

enum class MapViewMode { NORMAL, SATELLITE }
enum class ActivePinTarget { PICKUP_1, DROP_2 }

data class DriverMapMarker(
  val id: String,
  val name: String,
  val vehicleCategory: String,
  val isOnline: Boolean,
  val point: GeoPoint,
)

private object MapTileCache {
  private val cache = object : LruCache<String, Bitmap>(96) {}

  suspend fun fetchTile(mode: MapViewMode, z: Int, x: Int, y: Int): Bitmap? {
    val maxTile = (1 shl z)
    if (x < 0 || y < 0 || x >= maxTile || y >= maxTile) return null
    val key = "${mode.name}_$z/$x/$y"
    cache.get(key)?.let { return it }
    return withContext(Dispatchers.IO) {
      try {
        val urlStr = if (mode == MapViewMode.SATELLITE) {
          "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
        } else {
          "https://tile.openstreetmap.org/$z/$x/$y.png"
        }
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
          connectTimeout = 4500
          readTimeout = 4500
          setRequestProperty("User-Agent", "NagarPathauBarbardiya/1.0 (Android)")
        }
        if (conn.responseCode == 200) {
          conn.inputStream.use { stream ->
            val bmp = BitmapFactory.decodeStream(stream)
            if (bmp != null) cache.put(key, bmp)
            bmp
          }
        } else {
          null
        }
      } catch (_: Exception) {
        null
      }
    }
  }
}

@Composable
fun BarbardiyaInteractiveMap(
  pickup: GeoPoint?,
  drop: GeoPoint?,
  driverPos: GeoPoint? = null,
  fleetDrivers: List<DriverMapMarker> = emptyList(),
  allowedMunicipalitiesCsv: String = "Barbardiya",
  language: AppLanguage = AppLanguage.EN,
  interactiveSelectionEnabled: Boolean = false,
  activePinTarget: ActivePinTarget = ActivePinTarget.PICKUP_1,
  onActivePinTargetChange: ((ActivePinTarget) -> Unit)? = null,
  onPickupChanged: ((GeoPoint) -> Unit)? = null,
  onDropChanged: ((GeoPoint) -> Unit)? = null,
  onMapTap: ((GeoPoint) -> Unit)? = null,
  modifier: Modifier = Modifier,
  showExternalMapsButton: Boolean = true,
) {
  val context = LocalContext.current
  val textMeasurer = rememberTextMeasurer()

  var viewMode by remember { mutableStateOf(MapViewMode.NORMAL) }
  var zoomLevel by remember { mutableIntStateOf(12) } // Web Mercator Z (11..16)
  var centerGeo by remember { mutableStateOf(BarbardiyaBoundary.center) }
  var canvasSize by remember { mutableStateOf(Size(800f, 500f)) }

  val pulse by rememberInfiniteTransition(label = "driverPulse").animateFloat(
    initialValue = 0.65f,
    targetValue = 1.35f,
    animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
    label = "pulse",
  )

  // Compute visible Web Mercator tiles & asynchronously load them
  val tileGrid = remember(viewMode, zoomLevel, centerGeo, canvasSize) {
    computeVisibleTiles(centerGeo, zoomLevel, canvasSize.width, canvasSize.height)
  }
  val loadedTiles = remember { mutableStateMapOf<String, Bitmap>() }

  LaunchedEffect(viewMode, zoomLevel, tileGrid) {
    tileGrid.forEach { t ->
      val k = "${viewMode.name}_${t.z}/${t.x}/${t.y}"
      if (!loadedTiles.containsKey(k)) {
        val bmp = MapTileCache.fetchTile(viewMode, t.z, t.x, t.y)
        if (bmp != null) {
          loadedTiles[k] = bmp
        }
      }
    }
  }

  val isSatellite = viewMode == MapViewMode.SATELLITE
  val bgFallback = if (isSatellite) Color(0xFF17281F) else Color(0xFFEAF3EC)
  val roadColor = if (isSatellite) Color(0x88E2C078) else Color(0xBBFFFFFF)
  val highwayColor = if (isSatellite) Color(0xCCF59E0B) else Color(0xFFF5B841)
  val riverColor = if (isSatellite) Color(0xAA2B7A9E) else Color(0xAA6BC2EA)
  val boundaryFill = if (isSatellite) Color(0x1E34D399) else Color(0x16096848)
  val boundaryStroke = if (isSatellite) Color(0xFF6EE7B7) else BrandEmerald

  val currentOnPickup by rememberUpdatedState(onPickupChanged)
  val currentOnDrop by rememberUpdatedState(onDropChanged)
  val currentOnTap by rememberUpdatedState(onMapTap)
  val currentPickup by rememberUpdatedState(pickup)
  val currentDrop by rememberUpdatedState(drop)
  val currentPinTarget by rememberUpdatedState(activePinTarget)

  var draggingTarget by remember { mutableStateOf<ActivePinTarget?>(null) }

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(20.dp))
      .background(bgFallback)
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(interactiveSelectionEnabled, zoomLevel, centerGeo) {
          if (interactiveSelectionEnabled) {
            detectTapGestures { tap ->
              val geo = screenOffsetToGeo(tap, centerGeo, zoomLevel, size.width.toFloat(), size.height.toFloat())
              when (currentPinTarget) {
                ActivePinTarget.PICKUP_1 -> currentOnPickup?.invoke(geo)
                ActivePinTarget.DROP_2 -> currentOnDrop?.invoke(geo)
              }
              currentOnTap?.invoke(geo)
            }
          }
        }
        .pointerInput(interactiveSelectionEnabled, zoomLevel) {
          detectDragGestures(
            onDragStart = { start ->
              canvasSize = Size(size.width.toFloat(), size.height.toFloat())
              if (interactiveSelectionEnabled) {
                val pScreen = currentPickup?.let { geoToScreenOffset(it, centerGeo, zoomLevel, size.width.toFloat(), size.height.toFloat()) }
                val dScreen = currentDrop?.let { geoToScreenOffset(it, centerGeo, zoomLevel, size.width.toFloat(), size.height.toFloat()) }
                draggingTarget = when {
                  pScreen != null && (pScreen - start).getDistance() < 56f -> ActivePinTarget.PICKUP_1
                  dScreen != null && (dScreen - start).getDistance() < 56f -> ActivePinTarget.DROP_2
                  else -> null
                }
              }
            },
            onDragEnd = { draggingTarget = null },
            onDragCancel = { draggingTarget = null },
            onDrag = { change, dragAmount ->
              change.consume()
              val w = size.width.toFloat()
              val h = size.height.toFloat()
              if (draggingTarget != null) {
                val geo = screenOffsetToGeo(change.position, centerGeo, zoomLevel, w, h)
                if (draggingTarget == ActivePinTarget.PICKUP_1) currentOnPickup?.invoke(geo)
                else currentOnDrop?.invoke(geo)
              } else {
                // Pan map cleanly within Bardiya region
                val worldPx = 256.0 * (1 shl zoomLevel)
                val cX = lngToWorldX(centerGeo.lng, worldPx) - dragAmount.x
                val cY = latToWorldY(centerGeo.lat, worldPx) - dragAmount.y
                val newLat = worldYToLat(cY, worldPx).coerceIn(28.14, 28.40)
                val newLng = worldXToLng(cX, worldPx).coerceIn(81.18, 81.50)
                centerGeo = GeoPoint(newLat, newLng)
              }
            },
          )
        }
    ) {
      canvasSize = size
      val w = size.width
      val h = size.height

      fun toScreen(pt: GeoPoint): Offset = geoToScreenOffset(pt, centerGeo, zoomLevel, w, h)

      // 1. Draw Live Web Mercator Map Tiles (Normal OSM Roads / Esri Satellite Imagery)
      tileGrid.forEach { t ->
        val k = "${viewMode.name}_${t.z}/${t.x}/${t.y}"
        val bmp = loadedTiles[k]
        if (bmp != null) {
          drawImage(
            image = bmp.asImageBitmap(),
            dstOffset = IntOffset(t.screenX.roundToInt(), t.screenY.roundToInt()),
            dstSize = IntSize(ceil(t.tileSizePx).toInt() + 1, ceil(t.tileSizePx).toInt() + 1),
          )
        }
      }

      // 2. Crisp GIS Underlay / Overlay (ensures roads & boundary always stay legible even offline)
      val anyTileLoaded = tileGrid.any { loadedTiles.containsKey("${viewMode.name}_${it.z}/${it.x}/${it.y}") }
      if (!anyTileLoaded) {
        val gridColor = if (isSatellite) Color(0x1CFFFFFF) else Color(0x14096848)
        var gx = 0f
        while (gx < w) {
          drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
          gx += 42f
        }
        var gy = 0f
        while (gy < h) {
          drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
          gy += 42f
        }

        // Babai River & Highway fallback geometry
        val riverPath = Path().apply {
          val r1 = toScreen(GeoPoint(28.320, 81.268))
          val r2 = toScreen(GeoPoint(28.270, 81.266))
          val r3 = toScreen(GeoPoint(28.232, 81.298))
          val r4 = toScreen(GeoPoint(28.210, 81.340))
          moveTo(r1.x, r1.y); lineTo(r2.x, r2.y); lineTo(r3.x, r3.y); lineTo(r4.x, r4.y)
        }
        drawPath(riverPath, color = riverColor, style = Stroke(width = 11f))

        val hw1 = toScreen(GeoPoint(28.288, 81.250))
        val hw2 = toScreen(GeoPoint(28.269, 81.331))
        val hw3 = toScreen(GeoPoint(28.244, 81.415))
        drawLine(highwayColor, hw1, hw2, strokeWidth = 6f)
        drawLine(highwayColor, hw2, hw3, strokeWidth = 6f)

        val rdN = toScreen(GeoPoint(28.312, 81.326))
        val rdS = toScreen(GeoPoint(28.225, 81.325))
        drawLine(roadColor, rdN, rdS, strokeWidth = 4f)
      }

      // 3. Official Barbardiya 11-Ward Boundary Polygon
      val boundaryPath = Path()
      BarbardiyaBoundary.polygon.forEachIndexed { idx, pt ->
        val p = toScreen(pt)
        if (idx == 0) boundaryPath.moveTo(p.x, p.y) else boundaryPath.lineTo(p.x, p.y)
      }
      boundaryPath.close()
      drawPath(boundaryPath, color = boundaryFill)
      drawPath(
        boundaryPath,
        color = boundaryStroke,
        style = Stroke(
          width = 4f,
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 9f), 0f),
        ),
      )

      // 4. Zoom-Adaptive Barbardiya Ward, Village, Road & Chowk Labels
      val effectiveZoomFactor = when {
        zoomLevel <= 12 -> 1.0f
        zoomLevel == 13 -> 1.3f
        else -> 1.7f
      }
      BarbardiyaBoundary.landmarks
        .filter { it.isInsideBarbardiya && effectiveZoomFactor >= it.minZoomToShow }
        .forEach { lm ->
          val pos = toScreen(GeoPoint(lm.lat, lm.lng))
          if (pos.x in -60f..(w + 60f) && pos.y in -30f..(h + 30f)) {
            val shortTitle = when (lm.category) {
              PlaceCategory.WARD_CENTER -> "W${lm.wardNumber} " + (if (language == AppLanguage.NE) lm.nameNe else lm.nameEn).substringBefore(" (")
              else -> if (language == AppLanguage.NE) lm.nameNe else lm.nameEn
            }
            val dotColor = when (lm.category) {
              PlaceCategory.CHOWK -> BrandSaffron
              PlaceCategory.PUBLIC_PLACE -> Color(0xFF2563EB)
              else -> BrandEmerald
            }
            drawCircle(Color.White, radius = 5f, center = pos)
            drawCircle(dotColor, radius = 3.5f, center = pos)

            val labelStyle = TextStyle(
              color = if (isSatellite) Color.White else Color(0xFF102218),
              fontSize = if (lm.category == PlaceCategory.WARD_CENTER) 10.sp else 9.5.sp,
              fontWeight = if (lm.category == PlaceCategory.WARD_CENTER) FontWeight.Bold else FontWeight.Medium,
            )
            val measured = textMeasurer.measure(shortTitle, style = labelStyle)
            val pillW = measured.size.width + 10f
            val pillH = measured.size.height + 4f
            val pillTopLeft = Offset(pos.x - pillW / 2f, pos.y + 6f)
            drawRoundRect(
              color = if (isSatellite) Color(0xBB0D1F16) else Color(0xDDFFFFFF),
              topLeft = pillTopLeft,
              size = Size(pillW, pillH),
              cornerRadius = CornerRadius(6f, 6f),
            )
            drawText(
              textLayoutResult = measured,
              topLeft = Offset(pillTopLeft.x + 5f, pillTopLeft.y + 2f),
            )
          }
        }

      // 5. Route Polyline between Marker 1 & Marker 2
      if (pickup != null && drop != null) {
        val pScr = toScreen(pickup)
        val dScr = toScreen(drop)
        val mid = Offset((pScr.x + dScr.x) / 2f, (pScr.y + dScr.y) / 2f - 22f)
        val routePath = Path().apply {
          moveTo(pScr.x, pScr.y)
          quadraticTo(mid.x, mid.y, dScr.x, dScr.y)
        }
        drawPath(routePath, color = Color(0x55096848), style = Stroke(width = 12f))
        drawPath(
          routePath,
          color = BrandEmerald,
          style = Stroke(width = 5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 8f), 0f)),
        )
      }

      // 6. Admin Fleet Driver Pins
      fleetDrivers.forEach { drv ->
        val pos = toScreen(drv.point)
        val drvColor = if (drv.isOnline) Color(0xFF1D4ED8) else Color(0xFF6B7280)
        drawCircle(Color.White, radius = 11f, center = pos)
        drawCircle(drvColor, radius = 8f, center = pos)
        val tag = "${if (drv.vehicleCategory == "BIKE") "B" else "A"}:${drv.name.substringBefore(" ")}"
        val measured = textMeasurer.measure(tag, style = TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold))
        drawRoundRect(
          color = drvColor,
          topLeft = Offset(pos.x - measured.size.width / 2f - 4f, pos.y - 24f),
          size = Size(measured.size.width + 8f, measured.size.height + 3f),
          cornerRadius = CornerRadius(5f, 5f),
        )
        drawText(measured, topLeft = Offset(pos.x - measured.size.width / 2f, pos.y - 22f))
      }

      // 7. Numbered Pickup Marker "1"
      pickup?.let {
        val pos = toScreen(it)
        val ok = BarbardiyaBoundary.isLocationAuthorized(it.lat, it.lng, allowedMunicipalitiesCsv)
        val pinColor = if (ok) BrandEmerald else BrandCrimson
        drawCircle(Color(0x33000000), radius = 19f, center = Offset(pos.x, pos.y + 2f))
        drawCircle(Color.White, radius = 17f, center = pos)
        drawCircle(pinColor, radius = 14f, center = pos)
        val num1 = textMeasurer.measure("1", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
        drawText(num1, topLeft = Offset(pos.x - num1.size.width / 2f, pos.y - num1.size.height / 2f))
      }

      // 8. Numbered Drop-off Marker "2"
      drop?.let {
        val pos = toScreen(it)
        val ok = BarbardiyaBoundary.isLocationAuthorized(it.lat, it.lng, allowedMunicipalitiesCsv)
        val pinColor = if (ok) BrandSaffron else BrandCrimson
        drawCircle(Color(0x33000000), radius = 19f, center = Offset(pos.x, pos.y + 2f))
        drawCircle(Color.White, radius = 17f, center = pos)
        drawCircle(pinColor, radius = 14f, center = pos)
        val num2 = textMeasurer.measure("2", style = TextStyle(color = Color(0xFF102218), fontSize = 12.sp, fontWeight = FontWeight.Bold))
        drawText(num2, topLeft = Offset(pos.x - num2.size.width / 2f, pos.y - num2.size.height / 2f))
      }

      // 9. Active Ride Live Driver Marker
      driverPos?.let {
        val pos = toScreen(it)
        drawCircle(color = Color(0x44F59E0B), radius = 19f * pulse, center = pos)
        drawCircle(color = Color.White, radius = 12f, center = pos)
        drawCircle(color = Color(0xFF1D4ED8), radius = 8f, center = pos)
      }
    }

    // Top-left Active Mode / Pin Selector Pills
    Column(
      modifier = Modifier
        .align(Alignment.TopStart)
        .padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 2.dp,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Filled.Shield, contentDescription = null, tint = BrandEmerald, modifier = Modifier.size(15.dp))
          Text("Barbardiya (Z$zoomLevel)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
      }

      if (interactiveSelectionEnabled && onActivePinTargetChange != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = activePinTarget == ActivePinTarget.PICKUP_1,
            onClick = { onActivePinTargetChange(ActivePinTarget.PICKUP_1) },
            label = { Text("1 Pickup", style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = BrandEmerald,
              selectedLabelColor = Color.White,
            ),
            modifier = Modifier.testTag("pin_target_pickup_1"),
          )
          FilterChip(
            selected = activePinTarget == ActivePinTarget.DROP_2,
            onClick = { onActivePinTargetChange(ActivePinTarget.DROP_2) },
            label = { Text("2 Drop", style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = BrandSaffron,
              selectedLabelColor = Color(0xFF102218),
            ),
            modifier = Modifier.testTag("pin_target_drop_2"),
          )
        }
      }
    }

    // Top-right Normal / Satellite Toggle + Center + External Google Maps
    Column(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      horizontalAlignment = Alignment.End,
    ) {
      Surface(
        onClick = { viewMode = if (isSatellite) MapViewMode.NORMAL else MapViewMode.SATELLITE },
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 3.dp,
        modifier = Modifier.testTag("toggle_map_mode"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = if (isSatellite) Icons.Filled.Map else Icons.Filled.SatelliteAlt,
            contentDescription = "Switch map view",
            tint = BrandEmerald,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (isSatellite) "Normal Map" else "Satellite Map",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      if (showExternalMapsButton && (pickup != null || drop != null)) {
        val target = drop ?: pickup!!
        Surface(
          onClick = { LocationHelper.openExternalGoogleMaps(context, target.lat, target.lng, "Barbardiya Ride") },
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
          shape = RoundedCornerShape(12.dp),
          shadowElevation = 2.dp,
          modifier = Modifier.testTag("open_google_maps_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.OpenInNew, contentDescription = "Open Google Maps", tint = BrandEmerald, modifier = Modifier.size(14.dp))
            Text("Google Maps", style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }

    // Bottom-right Zoom & Recenter Controls
    Column(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      SmallFloatingActionButton(
        onClick = { centerGeo = BarbardiyaBoundary.center; zoomLevel = 12 },
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.size(36.dp).testTag("map_recenter"),
      ) {
        Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Center Barbardiya", modifier = Modifier.size(17.dp))
      }
      SmallFloatingActionButton(
        onClick = { zoomLevel = (zoomLevel + 1).coerceAtMost(16) },
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.size(36.dp).testTag("map_zoom_in"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
      }
      SmallFloatingActionButton(
        onClick = { zoomLevel = (zoomLevel - 1).coerceAtLeast(11) },
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.size(36.dp).testTag("map_zoom_out"),
      ) {
        Icon(Icons.Filled.Remove, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
      }
    }

    // Bottom-left Legend & Live Distance HUD
    if (pickup != null && drop != null) {
      val dist = BarbardiyaBoundary.distanceKm(pickup.lat, pickup.lng, drop.lat, drop.lng)
      val eta = BarbardiyaBoundary.estimateMinutes(dist, "BIKE")
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(10.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.size(14.dp).background(BrandEmerald, CircleShape), contentAlignment = Alignment.Center) {
              Text("1", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Text("Pickup", style = MaterialTheme.typography.labelSmall)
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.size(14.dp).background(BrandSaffron, CircleShape), contentAlignment = Alignment.Center) {
              Text("2", color = Color(0xFF102218), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Text("Drop", style = MaterialTheme.typography.labelSmall)
          }
          Text(
            text = "$dist km • ~${eta}m",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = BrandEmerald,
          )
        }
      }
    }
  }
}

private data class VisibleTile(
  val z: Int,
  val x: Int,
  val y: Int,
  val screenX: Float,
  val screenY: Float,
  val tileSizePx: Float,
)

private fun lngToWorldX(lng: Double, worldPx: Double): Double = ((lng + 180.0) / 360.0) * worldPx

private fun latToWorldY(lat: Double, worldPx: Double): Double {
  val siny = sin(Math.toRadians(lat)).coerceIn(-0.9999, 0.9999)
  return (0.5 - ln((1.0 + siny) / (1.0 - siny)) / (4.0 * PI)) * worldPx
}

private fun worldXToLng(x: Double, worldPx: Double): Double = (x / worldPx) * 360.0 - 180.0

private fun worldYToLat(y: Double, worldPx: Double): Double {
  val n = PI - (2.0 * PI * y) / worldPx
  return Math.toDegrees(atan(sinh(n)))
}

private fun geoToScreenOffset(pt: GeoPoint, center: GeoPoint, zoom: Int, w: Float, h: Float): Offset {
  val worldPx = 256.0 * (1 shl zoom)
  val cx = lngToWorldX(center.lng, worldPx)
  val cy = latToWorldY(center.lat, worldPx)
  val px = lngToWorldX(pt.lng, worldPx)
  val py = latToWorldY(pt.lat, worldPx)
  return Offset((w / 2f + (px - cx)).toFloat(), (h / 2f + (py - cy)).toFloat())
}

private fun screenOffsetToGeo(tap: Offset, center: GeoPoint, zoom: Int, w: Float, h: Float): GeoPoint {
  val worldPx = 256.0 * (1 shl zoom)
  val cx = lngToWorldX(center.lng, worldPx)
  val cy = latToWorldY(center.lat, worldPx)
  val px = cx + (tap.x - w / 2f)
  val py = cy + (tap.y - h / 2f)
  val lat = worldYToLat(py, worldPx)
  val lng = worldXToLng(px, worldPx)
  return GeoPoint((lat * 10000.0).roundToInt() / 10000.0, (lng * 10000.0).roundToInt() / 10000.0)
}

private fun computeVisibleTiles(center: GeoPoint, zoom: Int, w: Float, h: Float): List<VisibleTile> {
  if (w <= 0f || h <= 0f) return emptyList()
  val tileSize = 256f
  val worldPx = tileSize.toDouble() * (1 shl zoom)
  val cx = lngToWorldX(center.lng, worldPx)
  val cy = latToWorldY(center.lat, worldPx)
  val leftWorld = cx - w / 2.0
  val topWorld = cy - h / 2.0
  val rightWorld = cx + w / 2.0
  val bottomWorld = cy + h / 2.0

  val minX = floor(leftWorld / tileSize).toInt()
  val maxX = floor(rightWorld / tileSize).toInt()
  val minY = floor(topWorld / tileSize).toInt()
  val maxY = floor(bottomWorld / tileSize).toInt()

  val result = mutableListOf<VisibleTile>()
  for (tx in minX..maxX) {
    for (ty in minY..maxY) {
      val sx = (tx * tileSize - leftWorld).toFloat()
      val sy = (ty * tileSize - topWorld).toFloat()
      result.add(VisibleTile(zoom, tx, ty, sx, sy, tileSize))
    }
  }
  return result
}
