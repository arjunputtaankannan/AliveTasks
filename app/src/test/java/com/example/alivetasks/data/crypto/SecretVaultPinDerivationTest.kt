package com.example.alivetasks.data.crypto

import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class SecretVaultPinDerivationTest {
    @Test
    fun matchesExistingVaultDerivation() {
        val salt = ByteArray(16) { (it * 17).toByte() }
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        for ((pin, rounds) in listOf("001234" to 1, "1234567890123456" to 2, "835264" to 600_000)) {
            val spec = PBEKeySpec(pin.toCharArray(), salt, rounds, 256)
            val expected = factory.generateSecret(spec).encoded
            assertArrayEquals(expected, deriveVaultPinSha256(pin, salt, rounds))
        }
    }
}
