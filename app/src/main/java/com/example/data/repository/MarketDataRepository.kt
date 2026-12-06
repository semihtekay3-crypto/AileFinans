package com.example.data.repository

import android.util.Log
import com.example.data.model.MarketIndicators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "MarketDataRepo"
private const val TROY_OUNCE_IN_GRAMS = 31.1034768

class MarketDataRepository(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()
) {

    suspend fun fetchLiveMarketIndicators(
        macro: MacroOverrides,
        previous: MarketIndicators = MarketIndicators()
    ): MarketIndicators = withContext(Dispatchers.IO) {
        var usdTry = previous.usdTry
        var eurTry = previous.eurTry
        var xauUsd = previous.xauUsd
        var fxLive = false
        var goldLive = false

        // 1. Live FX rates (USD/TRY and EUR/TRY via Open Exchange Rates public endpoint)
        try {
            val fxRequest = Request.Builder()
                .url("https://open.er-api.com/v6/latest/USD")
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(fxRequest).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        val rates = json.optJSONObject("rates")
                        val fetchedTry = rates?.optDouble("TRY", Double.NaN) ?: Double.NaN
                        val fetchedEur = rates?.optDouble("EUR", Double.NaN) ?: Double.NaN
                        if (!fetchedTry.isNaN() && fetchedTry > 1.0) {
                            usdTry = fetchedTry
                            fxLive = true
                            if (!fetchedEur.isNaN() && fetchedEur > 0.1) {
                                eurTry = fetchedTry / fetchedEur
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "FX live fetch fallback: ${e.message}")
        }

        // 2. Live Gold Spot (XAU/USD) to derive real-time Gram Altın in TRY
        try {
            val goldRequest = Request.Builder()
                .url("https://api.gold-api.com/price/XAU")
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(goldRequest).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        val price = json.optDouble("price", Double.NaN)
                        if (!price.isNaN() && price > 500.0) {
                            xauUsd = price
                            goldLive = true
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gold live fetch fallback: ${e.message}")
        }

        val gramGoldTry = (xauUsd / TROY_OUNCE_IN_GRAMS) * usdTry
        val sourceLabel = when {
            fxLive && goldLive -> "Canlı Piyasa (Döviz + Altın)"
            fxLive -> "Canlı Döviz + Tahmini Altın"
            goldLive -> "Canlı Altın + Referans Döviz"
            else -> "Çevrimdışı Referans"
        }

        MarketIndicators(
            usdTry = usdTry,
            eurTry = eurTry,
            goldGramTry = gramGoldTry,
            xauUsd = xauUsd,
            policyRatePct = macro.policyRatePct,
            depositNetAnnualPct = macro.depositNetAnnualPct,
            annualInflationPct = macro.annualInflationPct,
            monthlyInflationPct = macro.monthlyInflationPct,
            expectedGoldAnnualPct = (macro.annualInflationPct + 8.0).coerceIn(25.0, 90.0),
            expectedUsdAnnualPct = (macro.annualInflationPct * 0.72).coerceIn(12.0, 75.0),
            expectedEurAnnualPct = (macro.annualInflationPct * 0.76).coerceIn(14.0, 78.0),
            lastUpdatedMs = System.currentTimeMillis(),
            liveSourceLabel = sourceLabel
        )
    }
}
