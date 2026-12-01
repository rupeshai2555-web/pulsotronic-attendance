package com.pulsotronic.attendance.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.util.UUID

class KeystoreManager(private val context: Context) {

    private val alias = "PulsotronicDeviceKeyAlias"
    private val prefs = context.getSharedPreferences("pulsotronic_device_prefs", Context.MODE_PRIVATE)

    fun getOrCreateHardwareDeviceId(): String {
        var deviceId = prefs.getString("hardware_device_id", null)
        if (deviceId == null) {
            deviceId = "DEV-" + UUID.randomUUID().toString()
            prefs.edit().putString("hardware_device_id", deviceId).apply()
        }
        return deviceId
    }

    fun getOrCreatePublicKey(): String {
        try {
            val keyStore = KeyStore.getInstance("AndroidKeyStore")
            keyStore.load(null)

            if (!keyStore.containsAlias(alias)) {
                val keyPairGenerator = KeyPairGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_RSA, "AndroidKeyStore"
                )
                val parameterSpec = KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
                )
                    .setDigits(1024)
                    .build()
                keyPairGenerator.initialize(parameterSpec)
                keyPairGenerator.generateKeyPair()
            }

            val entry = keyStore.getEntry(alias, null) as? KeyStore.PrivateKeyEntry
            val publicKey: PublicKey? = entry?.certificate?.publicKey
            return publicKey?.encoded?.let { Base64.encodeToString(it, Base64.NO_WRAP) } ?: getOrCreateHardwareDeviceId()
        } catch (e: Exception) {
            e.printStackTrace()
            return getOrCreateHardwareDeviceId()
        }
    }

    private fun KeyGenParameterSpec.Builder.setDigits(size: Int): KeyGenParameterSpec.Builder {
        return this.setKeySize(2048)
    }

    fun isDeviceRegistered(employeeId: String): Boolean {
        return prefs.getString("registered_emp_$employeeId", null) == getOrCreateHardwareDeviceId()
    }

    fun markDeviceRegistered(employeeId: String) {
        prefs.edit().putString("registered_emp_$employeeId", getOrCreateHardwareDeviceId()).apply()
    }

    fun clearDeviceRegistration(employeeId: String) {
        prefs.edit().remove("registered_emp_$employeeId").apply()
    }
}
