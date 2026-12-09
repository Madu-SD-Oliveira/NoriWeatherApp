package com.thebugbusters.noriweatherapp.ai.gemini

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * Headers que identificam o app para as APIs do Google. Com eles, a chave do Gemini pode
 * ser restrita no Google Cloud a "Apps Android" com este pacote e o SHA-1 do certificado:
 * uma chave copiada do APK não funciona fora do app.
 */
class AndroidAppIdentity(private val context: Context) {

    val headers: Map<String, String> by lazy {
        buildMap {
            put("X-Android-Package", context.packageName)
            signingCertSha1()?.let { put("X-Android-Cert", it) }
        }
    }

    private fun signingCertSha1(): String? = runCatching {
        val signature = signatures().firstOrNull() ?: return null
        MessageDigest.getInstance("SHA-1").digest(signature)
            .joinToString("") { "%02X".format(it) }
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun signatures(): List<ByteArray> {
        val pm = context.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                .signingInfo?.apkContentsSigners.orEmpty().map { it.toByteArray() }
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                .signatures.orEmpty().map { it.toByteArray() }
        }
    }
}
