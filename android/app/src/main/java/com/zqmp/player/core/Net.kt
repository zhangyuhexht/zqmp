package com.zqmp.player.core

import android.content.Context
import com.zqmp.player.R
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

object Net {
  @Volatile
  private var cached: OkHttpClient? = null

  private var cachedKey: String = ""

  /**
   * 服务器地址可能是局域网 IP 或穿透域名，主机名不固定；
   * 用 SPKI 固定把信任限制在交付证书这把密钥上，因此放宽主机名校验。
   */
  fun client(context: Context, token: String, host: String): OkHttpClient {
    val key = "$host|$token"
    cached?.let { if (cachedKey == key) return it }
    val cert = CertificateFactory.getInstance("X.509")
      .generateCertificate(context.resources.openRawResource(R.raw.zqmp_server_crt)) as X509Certificate
    val spki = MessageDigest.getInstance("SHA-256").digest(cert.publicKey.encoded)
    val pin = "sha256/" + android.util.Base64.encodeToString(spki, android.util.Base64.NO_WRAP)
    val trustManager = object : X509TrustManager {
      override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit

      override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        val serverCert = chain?.firstOrNull() ?: throw CertificateException("Missing server certificate")
        serverCert.checkValidity()
        serverCert.verify(cert.publicKey)
        if (!serverCert.publicKey.encoded.contentEquals(cert.publicKey.encoded)) {
          throw CertificateException("Server certificate does not match the bundled ZQMP certificate")
        }
      }

      override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf(cert)
    }
    val sslContext = SSLContext.getInstance("TLS").apply {
      init(null, arrayOf(trustManager), null)
    }
    val client = OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(40, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .sslSocketFactory(sslContext.socketFactory, trustManager)
      .certificatePinner(CertificatePinner.Builder().add(host, pin).build())
      .hostnameVerifier { _, _ -> true }
      .addInterceptor { chain ->
        val request = chain.request().newBuilder()
          .header("x-zqmp-token", token)
          .header("accept", "application/json")
          .build()
        chain.proceed(request)
      }
      .build()
    cached = client
    cachedKey = key
    return client
  }

  fun invalidate() {
    cached = null
    cachedKey = ""
  }
}