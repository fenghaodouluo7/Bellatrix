package com.bellatrixos

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Geocoder
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * The menu bar's weather item and its detail panel — the macOS weather popover
 * shape (place, current temperature, hi/lo, hourly strip, "open Weather").
 *
 * Data comes from Open-Meteo (no key) using the tablet's last known location,
 * falling back to IP geolocation. Everything runs off the main thread; the
 * panel degrades to "—" when there is no network.
 */
object MiDeskWeather {
    private val handler = Handler(Looper.getMainLooper())

    data class Hour(val label: String, val code: Int, val temp: Int)

    data class Weather(
        val city: String,
        val temp: Int,
        val code: Int,
        val hi: Int,
        val lo: Int,
        val hours: List<Hour>,
    )

    private var cached: Weather? = null
    private var loading = false

    private const val PREFS = "MiDeskWeather"
    private const val KEY_CACHE = "cache"
    private const val FRESH_MS = 10 * 60 * 1000L
    private var fetchedAt = 0L
    private var prefsLoaded = false

    /** Restores the last successful reading so the bar shows something before the network answers. */
    private fun loadCache(context: Context) {
        if (prefsLoaded) return
        prefsLoaded = true
        val raw =
            runCatching {
                context.applicationContext
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(KEY_CACHE, null)
            }.getOrNull() ?: return
        runCatching {
            val root = org.json.JSONObject(raw)
            val hoursJson = root.optJSONArray("hours") ?: org.json.JSONArray()
            val hours = ArrayList<Hour>(hoursJson.length())
            for (i in 0 until hoursJson.length()) {
                val h = hoursJson.getJSONObject(i)
                hours.add(Hour(h.optString("label"), h.optInt("code"), h.optInt("temp")))
            }
            cached =
                Weather(
                    city = root.optString("city", context.getString(R.string.midesk_weather_location)),
                    temp = root.optInt("temp"),
                    code = root.optInt("code"),
                    hi = root.optInt("hi"),
                    lo = root.optInt("lo"),
                    hours = hours,
                )
            fetchedAt = root.optLong("fetchedAt", 0L)
        }
    }

    /** Saves the last successful reading for the next launch. */
    private fun saveCache(context: Context, weather: Weather) {
        runCatching {
            val hoursJson = org.json.JSONArray()
            for (hour in weather.hours) {
                hoursJson.put(
                    org.json.JSONObject()
                        .put("label", hour.label)
                        .put("code", hour.code)
                        .put("temp", hour.temp),
                )
            }
            val root =
                org.json.JSONObject()
                    .put("city", weather.city)
                    .put("temp", weather.temp)
                    .put("code", weather.code)
                    .put("hi", weather.hi)
                    .put("lo", weather.lo)
                    .put("hours", hoursJson)
                    .put("fetchedAt", System.currentTimeMillis())
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CACHE, root.toString())
                .apply()
            fetchedAt = System.currentTimeMillis()
        }
    }

    /** Compact status text: a condition glyph and the temperature (cached from the last fetch). */
    fun statusText(context: Context): String {
        if (cached == null) loadCache(context)
        return cached?.let { "${glyph(it.code)} ${it.temp}\u00B0" } ?: ""
    }

    /**
     * Hands a cached reading back right away, then refreshes in the background: on a
     * successful fetch [onReady] runs again with the new data. A failed refresh keeps
     * showing the previous reading instead of clearing the bar.
     */
    fun ensure(context: Context, onReady: () -> Unit) {
        if (cached == null) loadCache(context)
        val current = cached
        if (current != null) onReady()
        if (loading) return
        if (current != null && System.currentTimeMillis() - fetchedAt < FRESH_MS) return
        loading = true
        val appContext = context.applicationContext
        Thread {
            val weather = runCatching { fetch(appContext) }.getOrNull()
            handler.post {
                loading = false
                if (weather != null) {
                    cached = weather
                    saveCache(appContext, weather)
                    onReady()
                }
            }
        }.start()
    }

    /** The detail panel: place, current, hi/lo, hourly strip and the open-weather row. */
    fun showPanel(activity: AppCompatActivity, anchor: View) {
        if (cached == null) loadCache(activity)
        val px = { dp: Int -> (dp * activity.resources.displayMetrics.density).toInt() }
        val ink = 0xFF1D1D1F.toInt()
        val muted = 0xB36E6E73.toInt()

        val panel =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(18), px(16), px(18), px(12))
                background =
                    GradientDrawable().apply {
                        setColor(0xE6F2F2F7.toInt())
                        cornerRadius = px(22).toFloat()
                        setStroke(px(1), 0x66FFFFFF)
                    }
            }

        val current = cached
        val title =
            TextView(activity).apply {
                text = current?.city ?: activity.getString(R.string.midesk_weather_location)
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
            }
        panel.addView(title, wrapWrap)

        val bigRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        bigRow.addView(
            TextView(activity).apply {
                text = current?.let { "${it.temp}\u00B0" } ?: "\u2014"
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f)
                typeface = Typeface.DEFAULT_BOLD
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        bigRow.addView(
            TextView(activity).apply {
                text = current?.let { "${glyph(it.code)}" } ?: ""
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            },
            wrapWrap,
        )
        bigRow.addView(
            TextView(activity).apply {
                text =
                    current?.let {
                        "${activity.getString(R.string.midesk_weather_hi)} ${it.hi}\u00B0  " +
                            "${activity.getString(R.string.midesk_weather_lo)} ${it.lo}\u00B0"
                    } ?: ""
                setTextColor(muted)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.END
                setPadding(px(10), 0, 0, 0)
            },
            wrapWrap,
        )
        panel.addView(bigRow, wrapWrap)

        val hours = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, px(12), 0, px(6))
        }
        val list = current?.hours ?: emptyList()
        for (hour in list) {
            val column =
                LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                }
            column.addView(
                TextView(activity).apply {
                    text = hour.label
                    setTextColor(muted)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                },
                wrapWrap,
            )
            column.addView(
                TextView(activity).apply {
                    text = glyph(hour.code)
                    setTextColor(ink)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                },
                wrapWrap,
            )
            column.addView(
                TextView(activity).apply {
                    text = "${hour.temp}\u00B0"
                    setTextColor(ink)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                },
                wrapWrap,
            )
            hours.addView(column, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        panel.addView(hours, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val footer =
            TextView(activity).apply {
                text = activity.getString(R.string.midesk_weather_open)
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, px(8), 0, px(2))
                setOnClickListener {
                    for (pkg in listOf("com.miui.weather2", "com.miui.weather")) {
                        val intent = activity.packageManager.getLaunchIntentForPackage(pkg) ?: continue
                        runCatching { activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        break
                    }
                }
            }
        panel.addView(footer, wrapWrap)

        val popup =
            PopupWindow(panel, px(320), ViewGroup.LayoutParams.WRAP_CONTENT, true).apply {
                elevation = px(10).toFloat()
                isOutsideTouchable = true
            }
        popup.showAsDropDown(anchor, -px(140), px(4))
        if (current == null) {
            ensure(activity) { popup.dismiss(); showPanel(activity, anchor) }
        }
    }

    private val wrapWrap =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    /** WMO weather code to a text glyph. */
    private fun glyph(code: Int): String =
        when (code) {
            0 -> "\u2600"
            in 1..3 -> "\u2601"
            in 45..48 -> "\u2601"
            in 51..67 -> "\u2602"
            in 71..77 -> "\u2744"
            in 80..82 -> "\u2602"
            in 85..86 -> "\u2744"
            in 95..99 -> "\u26A1"
            else -> "\u2601"
        }

    private fun fetch(context: Context): Weather? {
        val place = locate(context)
        val (lat, lon, city) = place ?: return null
        val url =
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code&hourly=temperature_2m,weather_code" +
                "&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto"
        val json = get(url) ?: return null
        val root = org.json.JSONObject(json)
        val current = root.getJSONObject("current")
        val daily = root.getJSONObject("daily")
        val hourly = root.getJSONObject("hourly")
        val times = hourly.getJSONArray("time")
        val temps = hourly.getJSONArray("temperature_2m")
        val codes = hourly.getJSONArray("weather_code")
        val now = current.getString("time").substring(11, 13).toInt()
        val hours = ArrayList<Hour>(6)
        var i = now
        while (i < times.length() && hours.size < 6) {
            hours.add(
                Hour(
                    String.format(Locale.getDefault(), "%02d:00", i),
                    codes.getInt(i),
                    temps.getDouble(i).toInt(),
                ),
            )
            i++
        }
        return Weather(
            city = city,
            temp = current.getDouble("temperature_2m").toInt(),
            code = current.getInt("weather_code"),
            hi = daily.getJSONArray("temperature_2m_max").getDouble(0).toInt(),
            lo = daily.getJSONArray("temperature_2m_min").getDouble(0).toInt(),
            hours = hours,
        )
    }

    /** Last known location, or IP geolocation as the fallback. */
    private fun locate(context: Context): Triple<Double, Double, String>? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        for (provider in listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)) {
            val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            val city =
                runCatching {
                    Geocoder(context, Locale.getDefault())
                        .getFromLocation(loc.latitude, loc.longitude, 1)
                        ?.firstOrNull()
                        ?.locality
                }.getOrNull() ?: context.getString(R.string.midesk_weather_location)
            return Triple(loc.latitude, loc.longitude, city)
        }
        val json = get("https://ipapi.co/json/") ?: return null
        val root = org.json.JSONObject(json)
        if (!root.has("latitude") || !root.has("longitude")) return null
        return Triple(
            root.getDouble("latitude"),
            root.getDouble("longitude"),
            root.optString("city", context.getString(R.string.midesk_weather_location)),
        )
    }

    private fun get(url: String): String? =
        runCatching {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 6000
            connection.readTimeout = 6000
            connection.inputStream.bufferedReader().use { it.readText() }
        }.getOrNull()
}
