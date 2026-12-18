package com.example

import com.example.core.geo.BarbardiyaBoundary
import com.example.core.security.SecurityUtils
import org.junit.Assert.*
import org.junit.Test

class NagarPathauCoreTest {
  @Test
  fun barbardiyaBoundaryEnforcesAll11WardsAndBlocksOutsideLocations() {
    val inside = BarbardiyaBoundary.landmarks.filter { it.isInsideBarbardiya }
    val distinctWards = inside.map { it.wardNumber }.toSet()
    assertEquals((1..11).toSet(), distinctWards)
    inside.forEach { place ->
      assertTrue(
        "Expected ${place.nameEn} to be inside Barbardiya",
        BarbardiyaBoundary.isLocationAuthorized(place.lat, place.lng, "Barbardiya"),
      )
    }

    val outside = BarbardiyaBoundary.landmarks.filter { !it.isInsideBarbardiya }
    assertTrue(outside.isNotEmpty())
    outside.forEach { ext ->
      assertFalse(
        "Expected ${ext.nameEn} to be blocked",
        BarbardiyaBoundary.isLocationAuthorized(ext.lat, ext.lng, "Barbardiya"),
      )
    }

    // Super Admin expansion unlocks Bansgadhi when authorized
    val bansgadhi = outside.first { it.municipality == "Bansgadhi" }
    assertTrue(
      BarbardiyaBoundary.isLocationAuthorized(bansgadhi.lat, bansgadhi.lng, "Barbardiya,Bansgadhi"),
    )
  }

  @Test
  fun verifiedLocationSearchDoesNotFabricateUnverifiedPlaces() {
    val jayanagar = BarbardiyaBoundary.searchLocations("Jayanagar")
    assertTrue(jayanagar.isNotEmpty())

    val padnaha = BarbardiyaBoundary.searchLocations("Padnaha")
    assertTrue(padnaha.any { it.wardNumber == 4 })

    val unverified = BarbardiyaBoundary.searchLocations("Rajdevi")
    assertTrue("Unverified place names must return empty", unverified.isEmpty())
  }

  @Test
  fun fareAndDistanceCalculationProduceValidEstimates() {
    val w6 = BarbardiyaBoundary.landmarks.first { it.wardNumber == 6 }
    val w2 = BarbardiyaBoundary.landmarks.first { it.wardNumber == 2 }
    val dist = BarbardiyaBoundary.distanceKm(w6.lat, w6.lng, w2.lat, w2.lng)
    assertTrue(dist > 2.0)

    val bikeFare = BarbardiyaBoundary.calculateSuggestedFare(dist, "BIKE", 40, 18, 60, 28)
    val autoFare = BarbardiyaBoundary.calculateSuggestedFare(dist, "AUTO", 40, 18, 60, 28)
    assertTrue(autoFare > bikeFare)
  }

  @Test
  fun saltedPasswordHashingVerifiesCorrectly() {
    val record = SecurityUtils.createPasswordRecord("admin123")
    assertTrue(SecurityUtils.verifyPassword("admin123", record))
    assertFalse(SecurityUtils.verifyPassword("wrong", record))
  }
}
