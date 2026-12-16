package hapsari.ayudyadiah.sdnpojok2app

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM untuk data sensitif dan HMAC-SHA256 untuk pencarian NISN.
 *
 * Panggil dari coroutine (Dispatchers.Default), jangan di main thread atau onBindViewHolder.
 * Format hasil enkripsi: Base64(IV 12 byte + ciphertext + tag).
 * Hash HMAC keluar dalam bentuk hex lowercase.
 *
 * Keterbatasan: kunci berada di dalam APK. Di laporan, tulis bahwa Android Keystore
 * adalah peningkatan yang disarankan.
 */
object CryptoAes {

    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH = 12
    private const val TAG_BITS = 128

    private val aesKey: SecretKeySpec by lazy {
        SecretKeySpec(Base64.decode(BuildConfig.AES_KEY_B64, Base64.NO_WRAP), "AES")
    }

    private val hmacKey: SecretKeySpec by lazy {
        SecretKeySpec(Base64.decode(BuildConfig.HMAC_KEY_B64, Base64.NO_WRAP), "HmacSHA256")
    }

    private val random = SecureRandom()

    fun encrypt(plain: String): String {
        val iv = ByteArray(IV_LENGTH).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, GCMParameterSpec(TAG_BITS, iv))
        val cipherText = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + cipherText, Base64.NO_WRAP)
    }

    fun decrypt(encoded: String): String {
        val data = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = data.copyOfRange(0, IV_LENGTH)
        val cipherText = data.copyOfRange(IV_LENGTH, data.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, aesKey, GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(cipherText), Charsets.UTF_8)
    }

    /** Hash untuk kolom pencarian, misalnya NISN. Hasilnya deterministik. */
    fun hashPencarian(teks: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(hmacKey)
        val digest = mac.doFinal(teks.trim().toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}