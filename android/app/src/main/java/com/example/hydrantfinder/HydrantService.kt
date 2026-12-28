package com.example.hydrantfinder

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

data class Hydrant(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val distanceFeet: Int,
    val inService: Boolean?, // null means unknown
    val gpm: Double?,        // null means not listed
    val address: String,
    val source: String,      // always show this for outside data
)

/** [link] is where to fix the problem, if there is somewhere. */
open class ServiceException(message: String, val link: String? = null) : Exception(message)

class KeyRejectedException : ServiceException("FireDash didn't accept this API key.")

/** Calls the live FireDash API with your own key. */
class HydrantService(private val apiKey: String) {

    /** Hydrants near a point, nearest first. [feet] can be up to 2,640. */
    suspend fun nearby(latitude: Double, longitude: Double, feet: Int): List<Hydrant> =
        withContext(Dispatchers.IO) {
            val url = Uri.parse(ENDPOINT).buildUpon()
                .appendQueryParameter("latitude", latitude.toString())
                .appendQueryParameter("longitude", longitude.toString())
                .appendQueryParameter("distance", feet.toString())
                .build()

            val connection = URL(url.toString()).openConnection() as HttpURLConnection
            connection.setRequestProperty("fd-api-key", apiKey)
            connection.connectTimeout = 10_000
            connection.readTimeout = 30_000
            try {
                if (connection.responseCode != 200) throw error(connection)
                // Every reply is wrapped: {"response": ...}
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val rows = JSONObject(body).getJSONObject("response").getJSONArray("hydrants")
                List(rows.length()) { parse(rows.getJSONObject(it)) }
            } catch (_: JSONException) {
                throw ServiceException("The API sent a reply this example does not understand.")
            } finally {
                connection.disconnect()
            }
        }

    private fun error(connection: HttpURLConnection): ServiceException =
        when (val status = connection.responseCode) {
            401 -> KeyRejectedException()
            402 -> ServiceException(
                "Your free evaluation has ended, or this key needs a subscription.",
                DeveloperPortal.SUBSCRIBE,
            )
            429 -> ServiceException(
                "Too many requests. Try again in ${connection.getHeaderField("Retry-After") ?: "60"} seconds."
            )
            else -> {
                val body = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val detail = runCatching {
                    JSONObject(body).getJSONObject("response").getString("error")
                }.getOrNull()
                ServiceException(detail ?: "The API sent an error ($status).")
            }
        }

    // Most numbers arrive as strings, and fields can be null.
    private fun JSONObject.number(name: String) = optDouble(name).takeUnless { it.isNaN() }
    private fun JSONObject.text(name: String) =
        if (isNull(name)) null else getString(name).ifEmpty { null }

    private fun parse(row: JSONObject) = Hydrant(
        id = row.getString("hydrantId"),
        latitude = row.number("latitude") ?: 0.0,
        longitude = row.number("longitude") ?: 0.0,
        distanceFeet = (row.number("distance_in_feet") ?: row.number("distance") ?: 0.0).roundToInt(),
        inService = when (row.number("status")) {
            1.0 -> true
            0.0 -> false
            else -> null
        },
        gpm = row.number("gpm")?.takeIf { it > 0 },
        address = listOfNotNull(row.text("street1"), row.text("city"), row.text("state")).joinToString(", "),
        source = if (row.optBoolean("is_external")) {
            row.text("source_label") ?: row.text("source_name") ?: "Public map data"
        } else {
            "Agency record"
        },
    )

    private companion object {
        const val ENDPOINT = "https://api.firedash.us/v3/hydrants"
    }
}
