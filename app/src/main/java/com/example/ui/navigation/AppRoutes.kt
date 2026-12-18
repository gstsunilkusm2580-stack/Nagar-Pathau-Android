package com.example.ui.navigation

object AppRoutes {
  const val SPLASH = "splash"
  const val WELCOME = "welcome"

  // Auth
  const val CUSTOMER_LOGIN = "customer_login"
  const val CUSTOMER_REGISTER = "customer_register"
  const val DRIVER_LOGIN = "driver_login"
  const val DRIVER_REGISTER = "driver_register"
  const val ADMIN_LOGIN = "admin_login"

  // Customer Portal
  const val CUSTOMER_HOME = "customer_home"
  const val BIKE_BOOKING = "bike_booking"
  const val AUTO_BOOKING = "auto_booking"
  const val PICKUP_LOCATION = "pickup_location"
  const val DROP_LOCATION = "drop_location"
  const val DRIVER_SEARCH = "driver_search"
  const val FARE_NEGOTIATION = "fare_negotiation"
  const val LIVE_TRACKING = "live_tracking"
  const val RIDE_DETAILS = "ride_details"
  const val PAYMENT = "payment"
  const val RIDE_HISTORY = "ride_history"
  const val CUSTOMER_PROFILE = "customer_profile"
  const val NOTIFICATIONS = "notifications"
  const val CUSTOMER_SUPPORT = "customer_support"

  // Driver Portal
  const val DRIVER_HOME = "driver_home"
  const val DRIVER_PROFILE = "driver_profile"

  // Admin & Super Admin Portal
  const val ADMIN_DASHBOARD = "admin_dashboard"
  const val DRIVER_MANAGEMENT = "driver_management"
  const val CUSTOMER_MANAGEMENT = "customer_management"
  const val RIDE_MANAGEMENT = "ride_management"
  const val ACCOUNTING_DASHBOARD = "accounting_dashboard"
  const val REPORTS = "reports"
  const val STAFF_MANAGEMENT = "staff_management"
  const val SYSTEM_SETTINGS = "system_settings"
}
