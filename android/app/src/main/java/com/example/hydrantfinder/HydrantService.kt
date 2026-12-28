package com.example.hydrantfinder

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** One hydrant, as the example server in `web-map/` returns it. */
data class Hydrant(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val distanceFeet: Int,
    val inService: Boolean?, // null means unknown
    val gpm: Double?,        // null means not listed
    val address: String,
    val source: String,
)

class ServiceException(message: String) : Exception(message)

/**
 * Talks to YOUR server, never to FireDash directly.
 *
 * Anything inside an app can be extracted from it, so an API key must not ship
 * in one. The server keeps the key; the app only knows the server's address.
 *
 * The emulator reaches your computer at 10.0.2.2.
 */
class HydrantService(private val server: String = "http://10.0.2.2:3000") {

    suspend fun nearby(latitude: Double, longitude: Double, feet: Int): List<Hydrant> =
        withContext(Dispatchers.IO) {
            val url = Uri.parse("$server/api/hydrants").buildUpon()
                .appendQueryParameter("latitude", latitude.toString())
                .appendQueryParameter("longitude", longitude.toString())
                .appendQueryParameter("distance", feet.toString())
                .build()

            val connection = URL(url.toString()).openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 30_000
            try {
                if (connection.responseCode != 200) {
                    val body = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    val error = runCatching { JSONObject(body).getString("error") }.getOrNull()
                    throw ServiceException(error ?: "The server sent an error.")
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val rows = JSONObject(body).getJSONArray("hydrants")
                List(rows.length()) { parse(rows.getJSONObject(it)) }
            } finally {
                connection.disconnect()
            }
        }

    private fun parse(row: JSONObject) = Hydrant(
        id = row.getString("id"),
        latitude = row.getDouble("latitude"),
        longitude = row.getDouble("longitude"),
        distanceFeet = row.getInt("distanceFeet"),
        inService = if (row.isNull("inService")) null else row.getBoolean("inService"),
        gpm = if (row.isNull("gpm")) null else row.getDouble("gpm"),
        address = row.getString("address"),
        source = row.getString("source"),
    )
}
