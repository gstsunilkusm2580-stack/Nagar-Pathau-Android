package com.example.core.security

import java.security.MessageDigest
import java.security.SecureRandom

object SecurityUtils {
  private val random = SecureRandom()

  fun generateSalt(): String {
    val bytes = ByteArray(16)
    random.nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun hashPassword(password: String, salt: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun createPasswordRecord(password: String): String {
    val salt = generateSalt()
    val hash = hashPassword(password, salt)
    return "$salt:$hash"
  }

  fun verifyPassword(password: String, storedRecord: String): Boolean {
    val parts = storedRecord.split(":")
    if (parts.size != 2) return false
    val (salt, expectedHash) = parts
    return hashPassword(password, salt) == expectedHash
  }
}
