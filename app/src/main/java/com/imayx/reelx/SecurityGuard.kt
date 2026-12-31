package com.imayx.reelx

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import java.io.BufferedReader
import java.io.FileReader
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

/**
 * Runtime URL decoding & anti-remod/anti-tamper guard.
 * Note: client-side obfuscation and integrity checks raise the bar against
 * static inspection, casual remodding, and repackaging; they are defense-in-depth.
 */
object SecurityGuard {
    private val ENC_PKG = intArrayOf(201,176,175,204,253,196,171,82,81,250,23,86,93,12,163)
    private const val KEY_PKG = 0x5A
    private val ENC_TAMPER = intArrayOf(147,17,8,133,54,5,204,75,98,193,0,231,246,55,52,99,50,9,80,5,207,254,165,132,243,242,187,194,62,214,133,172,3,186,139,200,15,238,205,108,59,50,75,224,127,30,47,92,43,34,65,24,176,255,142,231,77,251,226,161,121,181,190,13,212,243,170,243)
    private const val KEY_TAMPER = 0x33

    fun decode(data: IntArray, seed: Int): String {
        val out = ByteArray(data.size)
        for (i in data.indices) {
            val r = data[i] and 0xFF
            val x = ((r ushr 3) or (r shl 5)) and 0xFF
            val k = (seed + i * 31) and 0xFF
            out[i] = (x xor k).toByte()
        }
        return String(out, StandardCharsets.UTF_8)
    }

    fun tamperMessage(): String = decode(ENC_TAMPER, KEY_TAMPER)

    fun verifyIntegrity(context: Context): Boolean {
        val expectedPkg = decode(ENC_PKG, KEY_PKG)
        if (context.packageName != expectedPkg) return false
        if (BuildConfig.DEBUG) return true

        if ((context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) return false
        if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) return false
        if (detectInstrumentationHooks()) return false

        val expectedCert = BuildConfig.EXPECTED_CERT_SHA256.trim().lowercase(Locale.ROOT)
        if (expectedCert.isNotEmpty()) {
            val actualCert = getSigningCertSha256(context)
            if (actualCert != expectedCert) return false
        }
        return true
    }

    @Suppress("DEPRECATION")
    private fun getSigningCertSha256(context: Context): String = try {
        val pm = context.packageManager
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return ""
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
            else signingInfo.signingCertificateHistory
        } else {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            info.signatures
        }
        if (sigs.isNullOrEmpty()) "" else {
            val digest = MessageDigest.getInstance("SHA-256").digest(sigs[0].toByteArray())
            digest.joinToString("") { String.format(Locale.ROOT, "%02x", it.toInt() and 0xFF) }
        }
    } catch (_: Throwable) {
        ""
    }

    private fun detectInstrumentationHooks(): Boolean {
        val markers = arrayOf("frida", "xposed", "lsposed", "substrate", "gadget")
        return try {
            BufferedReader(FileReader("/proc/self/maps")).useLines { lines ->
                lines.any { line ->
                    val lower = line.lowercase(Locale.ROOT)
                    markers.any { lower.contains(it) }
                }
            }
        } catch (_: Throwable) {
            false
        }
    }
}
