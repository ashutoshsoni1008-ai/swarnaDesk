package com.example.data.network

import android.util.Log
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

@JsonClass(generateAdapter = true)
data class GoldApiSpotResponse(
    @Json(name = "price") val price: Double = 0.0,
    @Json(name = "symbol") val symbol: String = ""
)

@JsonClass(generateAdapter = true)
data class FxRatesResponse(
    @Json(name = "rates") val rates: Map<String, Double> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class GoldPriceOrgResponse(
    @Json(name = "items") val items: List<GoldPriceOrgItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GoldPriceOrgItem(
    @Json(name = "xauPrice") val xauPrice: Double = 0.0,
    @Json(name = "xagPrice") val xagPrice: Double = 0.0
)

private interface GoldApiEndpoints {
    @GET("price/XAU")
    suspend fun getGoldSpotUsd(): GoldApiSpotResponse

    @GET("price/XAG")
    suspend fun getSilverSpotUsd(): GoldApiSpotResponse
}

private interface FxEndpoints {
    @GET("v6/latest/USD")
    suspend fun getUsdRates(): FxRatesResponse
}

private interface GoldPriceOrgEndpoints {
    @GET("dbXRates/INR")
    suspend fun getInrSpotRates(): GoldPriceOrgResponse
}

data class LiveBullionSnapshot(
    val gold24kPer10gInr: Double,
    val silver999PerKgInr: Double,
    val usdToInr: Double,
    val sourceLabel: String,
    val syncedAtEpochMs: Long
)

class LiveRateService {
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "SwarnaDesk-Android/1.0")
                .build()
            chain.proceed(req)
        }
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val goldApi = Retrofit.Builder()
        .baseUrl("https://api.gold-api.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GoldApiEndpoints::class.java)

    private val fxApi = Retrofit.Builder()
        .baseUrl("https://open.er-api.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(FxEndpoints::class.java)

    private val goldPriceOrgApi = Retrofit.Builder()
        .baseUrl("https://data-asg.goldprice.org/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GoldPriceOrgEndpoints::class.java)

    /**
     * Fetches live international XAU (Gold) & XAG (Silver) spot prices, converts troy ounces to
     * INR per 10g (Gold 24K) and INR per kg (Silver 999), and applies the shop's India bullion
     * duty/premium percentage.
     */
    suspend fun fetchLiveBullionRates(
        indiaPremiumPercent: Double
    ): Result<LiveBullionSnapshot> = withContext(Dispatchers.IO) {
        val premiumMultiplier = 1.0 + (indiaPremiumPercent.coerceIn(0.0, 35.0) / 100.0)
        val troyOunceGrams = 31.1034768

        // Primary Source: api.gold-api.com + open.er-api.com
        try {
            val goldDeferred = async { goldApi.getGoldSpotUsd() }
            val silverDeferred = async { goldApi.getSilverSpotUsd() }
            val fxDeferred = async { fxApi.getUsdRates() }

            val goldUsdPerOz = goldDeferred.await().price
            val silverUsdPerOz = silverDeferred.await().price
            val usdInr = fxDeferred.await().rates["INR"] ?: 84.5

            if (goldUsdPerOz > 500.0 && silverUsdPerOz > 5.0 && usdInr > 50.0) {
                val gold24k10g = ((goldUsdPerOz / troyOunceGrams) * 10.0 * usdInr * premiumMultiplier)
                    .roundToLong().toDouble()
                val silver999Kg = ((silverUsdPerOz / troyOunceGrams) * 1000.0 * usdInr * premiumMultiplier)
                    .roundToLong().toDouble()
                return@withContext Result.success(
                    LiveBullionSnapshot(
                        gold24kPer10gInr = gold24k10g,
                        silver999PerKgInr = silver999Kg,
                        usdToInr = usdInr,
                        sourceLabel = "Live Bullion Spot (+${String.format("%.1f", indiaPremiumPercent)}% India duty)",
                        syncedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
        } catch (e: Exception) {
            Log.w("LiveRateService", "Primary bullion API failed, trying secondary INR feed", e)
        }

        // Secondary Source: goldprice.org direct INR troy oz feed
        try {
            val response = goldPriceOrgApi.getInrSpotRates()
            val item = response.items.firstOrNull()
            if (item != null && item.xauPrice > 50_000.0 && item.xagPrice > 500.0) {
                val gold24k10g = ((item.xauPrice / troyOunceGrams) * 10.0 * premiumMultiplier)
                    .roundToLong().toDouble()
                val silver999Kg = ((item.xagPrice / troyOunceGrams) * 1000.0 * premiumMultiplier)
                    .roundToLong().toDouble()
                return@withContext Result.success(
                    LiveBullionSnapshot(
                        gold24kPer10gInr = gold24k10g,
                        silver999PerKgInr = silver999Kg,
                        usdToInr = 0.0,
                        sourceLabel = "Live INR Bullion Feed (+${String.format("%.1f", indiaPremiumPercent)}% duty)",
                        syncedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
        } catch (e: Exception) {
            Log.e("LiveRateService", "Secondary bullion API also failed", e)
            return@withContext Result.failure(e)
        }

        Result.failure(IllegalStateException("Could not fetch live gold and silver rates. Check internet connection or enter rates manually."))
    }
}
