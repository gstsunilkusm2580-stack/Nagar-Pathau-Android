package com.example.core.geo

import kotlin.math.*

data class GeoPoint(
  val lat: Double,
  val lng: Double,
)

enum class PlaceCategory {
  WARD_CENTER,
  VILLAGE,
  CHOWK,
  ROAD,
  LANDMARK,
  PUBLIC_PLACE,
  OUTSIDE_BOUNDARY,
}

data class WardLandmark(
  val id: String,
  val wardNumber: Int,
  val nameEn: String,
  val nameNe: String,
  val municipality: String,
  val lat: Double,
  val lng: Double,
  val category: PlaceCategory = PlaceCategory.LANDMARK,
  val minZoomToShow: Float = 1.0f,
  val isInsideBarbardiya: Boolean = true,
)

object BarbardiyaBoundary {
  // Approximate boundary polygon of Barbardiya Municipality (Wards 1..11), Bardiya, Nepal
  val polygon: List<GeoPoint> = listOf(
    GeoPoint(28.3160, 81.2580), // NW Babai / Thakurdwara edge
    GeoPoint(28.3220, 81.3180), // N Forest edge
    GeoPoint(28.3140, 81.3840), // NE Baniyabhar / Baidi
    GeoPoint(28.2780, 81.4120), // E Bansgadhi border
    GeoPoint(28.2340, 81.4040), // SE Belbhar / Highway East
    GeoPoint(28.2160, 81.3520), // S Padnaha / Jabdahawa
    GeoPoint(28.2210, 81.2920), // SW Magaragadhi / Gulariya border
    GeoPoint(28.2540, 81.2540), // W Jayanagar / Babai River
  )

  val center = GeoPoint(28.2680, 81.3320)

  val minLat = 28.2000
  val maxLat = 28.3380
  val minLng = 81.2380
  val maxLng = 81.4280

  // Curated verified geographical entries for Barbardiya Municipality (former VDCs Jayanagar, Magaragadhi, Padnaha, Dhadhawar)
  val landmarks: List<WardLandmark> = listOf(
    // Core Ward Centers & Major Settlements (Visible at default zoom)
    WardLandmark("w1_center", 1, "Jayanagar West (Ward 1)", "जयनगर पश्चिम (वडा १)", "Barbardiya", 28.2660, 81.2740, PlaceCategory.WARD_CENTER, 0.7f),
    WardLandmark("w2_center", 2, "Jayanagar Bazaar (Ward 2)", "जयनगर बजार (वडा २)", "Barbardiya", 28.2790, 81.2860, PlaceCategory.WARD_CENTER, 0.7f),
    WardLandmark("w3_center", 3, "Magaragadhi Center (Ward 3)", "मगरागढी केन्द्र (वडा ३)", "Barbardiya", 28.2520, 81.3040, PlaceCategory.WARD_CENTER, 0.7f),
    WardLandmark("w4_center", 4, "Padnaha Village (Ward 4)", "पद्नाहा गाउँ (वडा ४)", "Barbardiya", 28.2350, 81.3220, PlaceCategory.WARD_CENTER, 0.7f),
    WardLandmark("w5_center", 5, "Jabdahawa Ghat (Ward 5)", "जबदहवा घाट (वडा ५)", "Barbardiya", 28.2480, 81.3450, PlaceCategory.WARD_CENTER, 0.7f),
    WardLandmark("w6_center", 6, "Barbardiya Municipal Office (Ward 6)", "बार्बर्दिया नगरपालिका कार्यालय (वडा ६)", "Barbardiya", 28.2690, 81.3310, PlaceCategory.PUBLIC_PLACE, 0.7f),
    WardLandmark("w7_center", 7, "Dhadhawar Bazaar (Ward 7)", "धधवार बजार (वडा ७)", "Barbardiya", 28.2880, 81.3390, PlaceCategory.WARD_CENTER, 0.7f),
    WardLandmark("w8_center", 8, "Kataniya Village (Ward 8)", "कटनिया गाउँ (वडा ८)", "Barbardiya", 28.2990, 81.3180, PlaceCategory.WARD_CENTER, 0.7f),
    WardLandmark("w9_center", 9, "Baniyabhar (Ward 9)", "बनियाभार (वडा ९)", "Barbardiya", 28.2960, 81.3680, PlaceCategory.WARD_CENTER, 0.7f),
    WardLandmark("w10_center", 10, "Baidi Settlement (Ward 10)", "बैदी बस्ती (वडा १०)", "Barbardiya", 28.2710, 81.3850, PlaceCategory.WARD_CENTER, 0.7f),
    WardLandmark("w11_center", 11, "Belbhar Highway Gate (Ward 11)", "बेलभार राजमार्ग गेट (वडा ११)", "Barbardiya", 28.2440, 81.3880, PlaceCategory.WARD_CENTER, 0.7f),

    // Villages & Main Roads (Visible at medium zoom >= 1.25f)
    WardLandmark("v_belwa", 1, "Belwa Village", "बेलवा गाउँ", "Barbardiya", 28.2605, 81.2665, PlaceCategory.VILLAGE, 1.25f),
    WardLandmark("r_jayanagar_gulariya", 3, "Jayanagar–Gulariya Road Junction", "जयनगर–गुलरिया सडक चोक", "Barbardiya", 28.2345, 81.2980, PlaceCategory.ROAD, 1.25f),
    WardLandmark("r_east_west_hw", 6, "Mahendra Highway Corridor (Barbardiya)", "महेन्द्र राजमार्ग क्षेत्र (बार्बर्दिया)", "Barbardiya", 28.2740, 81.3200, PlaceCategory.ROAD, 1.25f),
    WardLandmark("l_babai_bridge", 5, "Babai River Bridge (Jabdahawa)", "बबई नदी पुल (जबदहवा)", "Barbardiya", 28.2420, 81.3365, PlaceCategory.LANDMARK, 1.25f),
    WardLandmark("v_rambapur", 7, "Rambapur Settlement", "रम्बापुर बस्ती", "Barbardiya", 28.2820, 81.3490, PlaceCategory.VILLAGE, 1.25f),
    WardLandmark("v_sainawar", 8, "Sainawar Village", "सैनावार गाउँ", "Barbardiya", 28.3040, 81.3300, PlaceCategory.VILLAGE, 1.25f),

    // Chowks & Public Places (Visible when zooming in >= 1.55f)
    WardLandmark("c_jayanagar_chowk", 1, "Jayanagar Chowk", "जयनगर चोक", "Barbardiya", 28.2675, 81.2785, PlaceCategory.CHOWK, 1.55f),
    WardLandmark("c_magaragadhi_chowk", 3, "Magaragadhi Chowk", "मगरागढी चोक", "Barbardiya", 28.2545, 81.3070, PlaceCategory.CHOWK, 1.55f),
    WardLandmark("c_padnaha_chowk", 4, "Padnaha Chowk", "पद्नाहा चोक", "Barbardiya", 28.2370, 81.3250, PlaceCategory.CHOWK, 1.55f),
    WardLandmark("c_kataniya_chowk", 8, "Kataniya Chowk", "कटनिया चोक", "Barbardiya", 28.2975, 81.3210, PlaceCategory.CHOWK, 1.55f),
    WardLandmark("p_baniyabhar_hp", 9, "Baniyabhar Health Post", "बनियाभार स्वास्थ्य चौकी", "Barbardiya", 28.2945, 81.3665, PlaceCategory.PUBLIC_PLACE, 1.55f),
    WardLandmark("p_baidi_campus", 10, "Baidi Campus Road", "बैदी क्याम्पस रोड", "Barbardiya", 28.2695, 81.3820, PlaceCategory.PUBLIC_PLACE, 1.55f),
    WardLandmark("p_dhadhawar_school", 7, "Dhadhawar Secondary School", "धधवार माध्यमिक विद्यालय", "Barbardiya", 28.2895, 81.3415, PlaceCategory.PUBLIC_PLACE, 1.55f),

    // Adjacent Outside-Boundary Locations (Strictly blocked unless Super Admin expands service area)
    WardLandmark("ext_gulariya", 0, "Gulariya Bus Park (Outside Barbardiya)", "गुलरिया बसपार्क (बार्बर्दिया बाहिर)", "Gulariya", 28.2060, 81.3450, PlaceCategory.OUTSIDE_BOUNDARY, 0.7f, isInsideBarbardiya = false),
    WardLandmark("ext_bansgadhi", 0, "Bansgadhi Bazaar (Outside Barbardiya)", "बाँसगढी बजार (बार्बर्दिया बाहिर)", "Bansgadhi", 28.2600, 81.4450, PlaceCategory.OUTSIDE_BOUNDARY, 0.7f, isInsideBarbardiya = false),
    WardLandmark("ext_thakurdwara", 0, "Thakurdwara Gate (Outside Barbardiya)", "ठाकुरद्वारा गेट (बार्बर्दिया बाहिर)", "Thakurbaba", 28.3420, 81.2500, PlaceCategory.OUTSIDE_BOUNDARY, 0.7f, isInsideBarbardiya = false),
  )

  fun isInsideBarbardiya(lat: Double, lng: Double): Boolean {
    var inside = false
    var j = polygon.size - 1
    for (i in polygon.indices) {
      val xi = polygon[i].lat
      val yi = polygon[i].lng
      val xj = polygon[j].lat
      val yj = polygon[j].lng
      val intersect = ((yi > lng) != (yj > lng)) &&
        (lat < (xj - xi) * (lng - yi) / (yj - yi + 1e-12) + xi)
      if (intersect) inside = !inside
      j = i
    }
    return inside
  }

  fun isLocationAuthorized(
    lat: Double,
    lng: Double,
    allowedMunicipalitiesCsv: String,
  ): Boolean {
    if (isInsideBarbardiya(lat, lng)) return true
    val allowed = allowedMunicipalitiesCsv.split(",").map { it.trim().lowercase() }
    val nearestExternal = landmarks.firstOrNull {
      !it.isInsideBarbardiya && distanceKm(lat, lng, it.lat, it.lng) < 3.5
    }
    return nearestExternal != null && allowed.contains(nearestExternal.municipality.lowercase())
  }

  fun findNearestWardNumber(lat: Double, lng: Double): Int {
    val wards = landmarks.filter { it.isInsideBarbardiya }
    return wards.minByOrNull { distanceKm(lat, lng, it.lat, it.lng) }?.wardNumber ?: 6
  }

  fun describeCoordinate(lat: Double, lng: Double, allowedMunicipalitiesCsv: String): String {
    if (!isLocationAuthorized(lat, lng, allowedMunicipalitiesCsv)) {
      val nearestExt = landmarks.filter { !it.isInsideBarbardiya }
        .minByOrNull { distanceKm(lat, lng, it.lat, it.lng) }
      return if (nearestExt != null && distanceKm(lat, lng, nearestExt.lat, nearestExt.lng) < 4.5) {
        "${nearestExt.nameEn} — Outside Service Area"
      } else {
        "Outside Barbardiya Boundary (${"%.4f".format(lat)}, ${"%.4f".format(lng)})"
      }
    }
    val nearest = landmarks.filter { it.isInsideBarbardiya }
      .minByOrNull { distanceKm(lat, lng, it.lat, it.lng) }
    return if (nearest != null) {
      val d = distanceKm(lat, lng, nearest.lat, nearest.lng)
      if (d < 0.4) nearest.nameEn else "Near ${nearest.nameEn} (Ward ${nearest.wardNumber})"
    } else {
      "Barbardiya Ward ${findNearestWardNumber(lat, lng)}"
    }
  }

  fun searchLocations(query: String): List<WardLandmark> {
    val q = query.trim()
    if (q.isBlank()) return landmarks
    return landmarks.filter { lm ->
      lm.nameEn.contains(q, ignoreCase = true) ||
        lm.nameNe.contains(q, ignoreCase = true) ||
        lm.municipality.contains(q, ignoreCase = true) ||
        (lm.wardNumber > 0 && ("ward ${lm.wardNumber}".contains(q, ignoreCase = true) || "w${lm.wardNumber}".equals(q, ignoreCase = true)))
    }
  }

  fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return (earthRadiusKm * c * 100.0).roundToInt() / 100.0
  }

  fun estimateMinutes(distanceKm: Double, vehicleCategory: String): Int {
    val avgSpeedKmh = if (vehicleCategory == "BIKE") 34.0 else 25.0
    return max(3, ((distanceKm / avgSpeedKmh) * 60.0).roundToInt() + 2)
  }

  fun calculateSuggestedFare(
    distanceKm: Double,
    vehicleCategory: String,
    baseBike: Int,
    perKmBike: Int,
    baseAuto: Int,
    perKmAuto: Int,
  ): Int {
    val raw = if (vehicleCategory == "BIKE") {
      baseBike + (distanceKm * perKmBike).roundToInt()
    } else {
      baseAuto + (distanceKm * perKmAuto).roundToInt()
    }
    return ((raw + 4) / 5) * 5
  }
}
