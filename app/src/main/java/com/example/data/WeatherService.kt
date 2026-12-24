package com.example.data

import com.example.model.DailyForecast
import com.example.model.HourlyForecast
import com.example.model.WeatherLocation
import com.example.model.WeatherReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class WeatherService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun searchLocation(query: String): Result<List<WeatherLocation>> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=en&format=json"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Location search unavailable"))
                }
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val arr = root.optJSONArray("results") ?: return@withContext Result.success(emptyList())
                val list = mutableListOf<WeatherLocation>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val admin1 = obj.optString("admin1", "")
                    val country = obj.optString("country", "")
                    val region = listOf(admin1, country).filter { it.isNotBlank() }.joinToString(", ")
                    list.add(
                        WeatherLocation(
                            name = obj.optString("name", query),
                            region = region,
                            latitude = obj.getDouble("latitude"),
                            longitude = obj.getDouble("longitude"),
                        )
                    )
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchWeather(
        latitude: Double,
        longitude: Double,
        locationLabel: String,
    ): Result<WeatherReport> = withContext(Dispatchers.IO) {
        try {
            val url = buildString {
                append("https://api.open-meteo.com/v1/forecast")
                append("?latitude=").append(latitude)
                append("&longitude=").append(longitude)
                append("&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m")
                append("&hourly=temperature_2m,precipitation_probability,weather_code")
                append("&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset")
                append("&timezone=auto&forecast_days=7")
            }
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Weather service unavailable"))
                }
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val current = root.getJSONObject("current")
                val hourlyObj = root.getJSONObject("hourly")
                val dailyObj = root.getJSONObject("daily")

                val hourlyTimes = hourlyObj.getJSONArray("time")
                val hourlyTemps = hourlyObj.getJSONArray("temperature_2m")
                val hourlyRain = hourlyObj.getJSONArray("precipitation_probability")
                val hourlyCodes = hourlyObj.getJSONArray("weather_code")

                val currentTimeStr = current.optString("time", "")
                var startIdx = 0
                for (i in 0 until hourlyTimes.length()) {
                    if (hourlyTimes.getString(i).take(13) >= currentTimeStr.take(13)) {
                        startIdx = i
                        break
                    }
                }
                val hourlyList = mutableListOf<HourlyForecast>()
                val endIdx = minOf(startIdx + 24, hourlyTimes.length())
                for (i in startIdx until endIdx) {
                    val raw = hourlyTimes.getString(i)
                    val hh = raw.substringAfter("T", "00:00").take(5)
                    hourlyList.add(
                        HourlyForecast(
                            timeLabel = hh,
                            temperatureC = hourlyTemps.optDouble(i, 0.0),
                            rainProbability = hourlyRain.optInt(i, 0),
                            weatherCode = hourlyCodes.optInt(i, 0),
                        )
                    )
                }

                val dailyDates = dailyObj.getJSONArray("time")
                val dailyMax = dailyObj.getJSONArray("temperature_2m_max")
                val dailyMin = dailyObj.getJSONArray("temperature_2m_min")
                val dailyRain = dailyObj.getJSONArray("precipitation_probability_max")
                val dailyCodes = dailyObj.getJSONArray("weather_code")
                val dailySunrise = dailyObj.getJSONArray("sunrise")
                val dailySunset = dailyObj.getJSONArray("sunset")

                val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val dayFmt = SimpleDateFormat("EEE", Locale.US)

                val dailyList = mutableListOf<DailyForecast>()
                for (i in 0 until dailyDates.length()) {
                    val iso = dailyDates.getString(i)
                    val dayLabel = if (i == 0) "Today" else try {
                        inFmt.parse(iso)?.let { dayFmt.format(it) } ?: iso
                    } catch (_: Exception) { iso }
                    dailyList.add(
                        DailyForecast(
                            dayLabel = dayLabel,
                            dateIso = iso,
                            minTempC = dailyMin.optDouble(i, 0.0),
                            maxTempC = dailyMax.optDouble(i, 0.0),
                            rainProbability = dailyRain.optInt(i, 0),
                            weatherCode = dailyCodes.optInt(i, 0),
                            sunrise = dailySunrise.optString(i, "").substringAfter("T", "06:00").take(5),
                            sunset = dailySunset.optString(i, "").substringAfter("T", "18:00").take(5),
                        )
                    )
                }

                val code = current.optInt("weather_code", 0)
                val updatedLabel = SimpleDateFormat("h:mm a", Locale.US).format(Date())
                val todayDaily = dailyList.firstOrNull()

                Result.success(
                    WeatherReport(
                        locationLabel = locationLabel,
                        currentTempC = current.optDouble("temperature_2m", 0.0),
                        feelsLikeC = current.optDouble("apparent_temperature", 0.0),
                        humidityPercent = current.optInt("relative_humidity_2m", 0),
                        windSpeedKmh = current.optDouble("wind_speed_10m", 0.0),
                        rainProbability = hourlyList.firstOrNull()?.rainProbability ?: todayDaily?.rainProbability ?: 0,
                        weatherCode = code,
                        conditionText = weatherCodeToLabel(code, false),
                        sunrise = todayDaily?.sunrise ?: "06:00",
                        sunset = todayDaily?.sunset ?: "18:00",
                        updatedAtLabel = updatedLabel,
                        sourceName = "Open-Meteo",
                        hourly = hourlyList,
                        daily = dailyList,
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun weatherCodeToLabel(code: Int, isTelugu: Boolean): String = when (code) {
            0 -> if (isTelugu) "స్పష్టమైన ఆకాశం" else "Clear sky"
            1, 2 -> if (isTelugu) "పాక్షికంగా మేఘావృతం" else "Partly cloudy"
            3 -> if (isTelugu) "మేఘావృతం" else "Overcast"
            45, 48 -> if (isTelugu) "పొగమంచు" else "Foggy"
            51, 53, 55, 56, 57 -> if (isTelugu) "జల్లులు" else "Light drizzle"
            61, 63, 65, 66, 67 -> if (isTelugu) "వర్షం" else "Rain"
            80, 81, 82 -> if (isTelugu) "వర్షపు జల్లులు" else "Rain showers"
            95, 96, 99 -> if (isTelugu) "ఉరుములతో వర్షం" else "Thunderstorm"
            else -> if (isTelugu) "సాధారణ వాతావరణం" else "Fair weather"
        }

        fun farmAdvisories(report: WeatherReport, isTelugu: Boolean): List<String> {
            val tips = mutableListOf<String>()
            val rainNext = report.daily.take(2).maxOfOrNull { it.rainProbability } ?: report.rainProbability
            if (rainNext >= 60) {
                tips.add(
                    if (isTelugu) "రాబోయే 48 గంటల్లో వర్షం అవకాశం ఎక్కువ ($rainNext%). నీటిపారుదల మరియు పిచికారీ వాయిదా వేయండి."
                    else "High rain likelihood ($rainNext%) over the next 48 hours. Consider pausing irrigation and foliar sprays."
                )
            } else if (report.currentTempC >= 35.0) {
                tips.add(
                    if (isTelugu) "అధిక ఉష్ణోగ్రత (${report.currentTempC.toInt()}°C). త్వరగా నీరు ఆవిరి కాకుండా ఉదయం లేదా సాయంత్రం నీరు పెట్టండి."
                    else "High temperature (${report.currentTempC.toInt()}°C). Irrigate early morning or late evening to reduce evaporation."
                )
            } else {
                tips.add(
                    if (isTelugu) "నీటిపారుదలకు అనుకూల సమయం: ఉదయం 6:00 – 8:30 మధ్య."
                    else "Good irrigation window: early morning between 6:00 AM and 8:30 AM."
                )
            }
            if (report.windSpeedKmh >= 20.0) {
                tips.add(
                    if (isTelugu) "గాలి వేగం ఎక్కువ (${report.windSpeedKmh.toInt()} km/h). పురుగుమందుల పిచికారీ నివారించండి."
                    else "Windy conditions (${report.windSpeedKmh.toInt()} km/h). Avoid spraying to prevent drift."
                )
            }
            if (report.humidityPercent >= 80) {
                tips.add(
                    if (isTelugu) "గాలిలో తేమ ఎక్కువ (${report.humidityPercent}%). ఆకులపై శిలీంధ్ర వ్యాధుల లక్షణాలను గమనించండి."
                    else "High humidity (${report.humidityPercent}%). Monitor lower leaves for early fungal symptoms."
                )
            }
            return tips
        }
    }
}
