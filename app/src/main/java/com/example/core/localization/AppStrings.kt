package com.example.core.localization

enum class AppLanguage {
  EN,
  NE,
}

data class LocalizedText(
  val en: String,
  val ne: String,
) {
  fun get(lang: AppLanguage): String = if (lang == AppLanguage.NE) ne else en
}

object AppStrings {
  val brandTitle = LocalizedText("NAGAR PATHAU", "नगर पठाउ")
  val tagline = LocalizedText("Smart Ride, Safe Ride, Easy Ride", "स्मार्ट सवारी, सुरक्षित यात्रा, सहज सेवा")
  val serviceRegion = LocalizedText("Barbardiya Municipality, Bardiya, Nepal", "बार्बर्दिया नगरपालिका, बर्दिया, नेपाल")
  val allWardsBadge = LocalizedText("All 11 Municipal Wards Covered", "सबै ११ वडामा सेवा उपलब्ध")

  val welcomeTitle = LocalizedText("Choose Your Portal", "आफ्नो पोर्टल छान्नुहोस्")
  val customerPortal = LocalizedText("Customer", "ग्राहक")
  val customerPortalSub = LocalizedText("Book Bike or Auto rides inside Barbardiya", "बार्बर्दिया भित्र बाइक वा अटो बुक गर्नुहोस्")
  val driverPortal = LocalizedText("Driver Partner", "चालक साझेदार")
  val driverPortalSub = LocalizedText("Accept rides, negotiate fares & track earnings", "राइड स्वीकार गर्नुहोस् र आम्दानी हेर्नुहोस्")
  val adminPortal = LocalizedText("Company Admin", "कम्पनी प्रशासन")
  val adminPortalSub = LocalizedText("Super Admin, Staff, Fleet & Accounting", "सुपर एडमिन, कर्मचारी, सवारी र लेखा व्यवस्थापन")

  val login = LocalizedText("Sign In", "लग-इन")
  val register = LocalizedText("Create Account", "दर्ता गर्नुहोस्")
  val logout = LocalizedText("Sign Out", "लग-आउट")
  val bookBike = LocalizedText("Book Bike", "बाइक बुक गर्नुहोस्")
  val bookAuto = LocalizedText("Book Auto", "अटो बुक गर्नुहोस्")
  val bikeDesc = LocalizedText("Fast & affordable single-rider commute", "छिटो र किफायती एकल यात्रा")
  val autoDesc = LocalizedText("Spacious 3-wheeler for family & market trips", "परिवार र बजार यात्राको लागि सहज अटो")

  val pickupLocation = LocalizedText("Pickup Location", "पिकअप स्थान")
  val dropLocation = LocalizedText("Drop-off Location", "गन्तव्य स्थान")
  val useCurrentGps = LocalizedText("Use Current GPS", "हालको GPS प्रयोग गर्नुहोस्")
  val selectOnMap = LocalizedText("Tap map or pick Barbardiya ward", "नक्सामा थिच्नुहोस् वा वडा छान्नुहोस्")
  val boundaryValid = LocalizedText("Inside Barbardiya Service Area", "बार्बर्दिया सेवा क्षेत्र भित्र छ")
  val boundaryBlocked = LocalizedText(
    "Outside Barbardiya Municipality! Rides are restricted to the 11 municipal wards.",
    "बार्बर्दिया नगरपालिका बाहिर! सेवा ११ वडा भित्र मात्र सीमित छ।"
  )
  val offeredFare = LocalizedText("Your Offered Fare (NPR)", "तपाईंले प्रस्ताव गरेको भाडा (रू)")
  val requestRide = LocalizedText("Send Ride Request", "राइड अनुरोध पठाउनुहोस्")
  val searchingDrivers = LocalizedText("Finding Nearby Drivers", "नजिकका चालक खोजिँदैछ")
  val fareNegotiation = LocalizedText("Fare Negotiation", "भाडा मोलमोलाई")
  val liveTracking = LocalizedText("Live Ride Tracking", "प्रत्यक्ष सवारी ट्र्याकिङ")
  val paymentTitle = LocalizedText("Ride Payment", "भाडा भुक्तानी")
  val rideHistory = LocalizedText("Ride History", "यात्रा इतिहास")
  val notifications = LocalizedText("Notifications", "सूचनाहरू")
  val supportAndSos = LocalizedText("Support & SOS", "सहायता र आपतकालीन SOS")
  val emergencySos = LocalizedText("Emergency SOS", "आपतकालीन SOS")

  val goOnline = LocalizedText("Online for Rides", "राइडको लागि अनलाइन")
  val goOffline = LocalizedText("Offline", "अफलाइन")
  val earningsAndCommission = LocalizedText("Earnings & Commission", "आम्दानी र कमिसन")

  val adminDashboard = LocalizedText("Admin Dashboard", "प्रशासन ड्यासबोर्ड")
  val driverManagement = LocalizedText("Driver Management", "चालक व्यवस्थापन")
  val customerManagement = LocalizedText("Customer Management", "ग्राहक व्यवस्थापन")
  val rideManagement = LocalizedText("Ride Management", "राइड व्यवस्थापन")
  val accounting = LocalizedText("Company Accounting", "कम्पनी लेखा")
  val reports = LocalizedText("Reports & Analytics", "प्रतिवेदन र विश्लेषण")
  val staffManagement = LocalizedText("Staff & Permissions", "कर्मचारी र अधिकार")
  val complaints = LocalizedText("Complaints & Feedback", "गुनासो र प्रतिक्रिया")
  val systemSettings = LocalizedText("Service Area & Settings", "सेवा क्षेत्र र सेटिङ")
}
