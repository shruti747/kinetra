package com.kinetra.app.data

import android.content.Context
import android.os.Build
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private const val PREFS_NAME = "kinetra_network_config"
    private const val KEY_CUSTOM_BASE_URL = "custom_base_url"

    // Default development endpoints for emulator (10.0.2.2) and local LAN host (172.20.10.3)
    private const val EMULATOR_BASE_URL = "http://10.0.2.2/kinetra-backend/api/"
    private const val PHYSICAL_BASE_URL = "http://172.20.10.3/kinetra-backend/api/"

    @Volatile
    private var customBaseUrl: String? = null

    @Volatile
    private var retrofitInstance: Retrofit? = null

    private fun isRunningOnEmulator(): Boolean {
        return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
            || Build.FINGERPRINT.startsWith("generic")
            || Build.FINGERPRINT.startsWith("unknown")
            || Build.HARDWARE.contains("goldfish")
            || Build.HARDWARE.contains("ranchu")
            || Build.MODEL.contains("google_sdk")
            || Build.MODEL.contains("Emulator")
            || Build.MODEL.contains("Android SDK built for x86")
            || Build.PRODUCT.contains("sdk_gphone")
            || Build.PRODUCT.contains("emulator")
    }

    /**
     * Dynamically resolves the active base URL with emulator detection and configurable override.
     */
    val activeBaseUrl: String
        get() {
            val configured = customBaseUrl
            if (!configured.isNullOrBlank()) {
                return if (configured.endsWith("/")) configured else "$configured/"
            }
            return if (isRunningOnEmulator()) EMULATOR_BASE_URL else PHYSICAL_BASE_URL
        }

    /**
     * Allows configuring a custom local development server base URL dynamically.
     * Persists preference if context is provided.
     */
    fun setCustomBaseUrl(url: String?, context: Context? = null) {
        synchronized(this) {
            customBaseUrl = if (!url.isNullOrBlank()) {
                if (url.endsWith("/")) url else "$url/"
            } else null
            retrofitInstance = null

            context?.let { ctx ->
                val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs.edit().putString(KEY_CUSTOM_BASE_URL, customBaseUrl).apply()
            }
        }
    }

    /**
     * Initializes custom network configuration from local preferences if previously configured.
     */
    fun initConfig(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_CUSTOM_BASE_URL, null)
        if (!saved.isNullOrBlank()) {
            setCustomBaseUrl(saved, null)
        }
    }

    /**
     * Attaches the device's per-installation Bearer token to every authenticated API request.
     * Never logs passwords or authentication tokens.
     */
    private val authHeaderInterceptor = Interceptor { chain ->
        val original = chain.request()
        val token = SessionManager.getAuthToken()
        val request = if (!token.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .header("X-Auth-Token", token)
                .build()
        } else {
            original
        }
        chain.proceed(request)
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(authHeaderInterceptor)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private fun getRetrofit(): Retrofit {
        val current = retrofitInstance
        if (current != null) return current
        synchronized(this) {
            val existing = retrofitInstance
            if (existing != null) return existing
            val created = Retrofit.Builder()
                .baseUrl(activeBaseUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            retrofitInstance = created
            return created
        }
    }

    val authApi: AuthApi
        get() = getRetrofit().create(AuthApi::class.java)

    val kinetraApi: KinetraApi
        get() = getRetrofit().create(KinetraApi::class.java)

    val communityApi: com.kinetra.app.community.data.CommunityApi
        get() = getRetrofit().create(com.kinetra.app.community.data.CommunityApi::class.java)

    val routeApi: com.kinetra.app.tracking.route.RouteApi
        get() = getRetrofit().create(com.kinetra.app.tracking.route.RouteApi::class.java)
}
