package com.example.hydrantfinder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.NumberFormat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // local.properties -> app/build.gradle.kts -> BuildConfig -> here
        val apiKey = BuildConfig.FIREDASH_API_KEY
        setContent {
            MaterialTheme {
                if (apiKey.isEmpty()) {
                    ApiKeyErrorScreen(ApiKeyProblem.MISSING)
                } else {
                    HydrantListScreen(HydrantService(apiKey))
                }
            }
        }
    }
}

@Composable
fun HydrantListScreen(service: HydrantService) {
    var latitude by remember { mutableStateOf("32.546471") }
    var longitude by remember { mutableStateOf("-94.371426") }
    var hydrants by remember { mutableStateOf(emptyList<Hydrant>()) }
    var message by remember { mutableStateOf("Enter a location, then tap Search.") }
    var helpLink by remember { mutableStateOf<String?>(null) }
    var isKeyRejected by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val links = LocalUriHandler.current

    suspend fun search() {
        val lat = latitude.toDoubleOrNull()
        val lng = longitude.toDoubleOrNull()
        if (lat == null || lng == null) {
            message = "Latitude and longitude must be numbers."
            return
        }
        isLoading = true
        helpLink = null
        try {
            hydrants = service.nearby(lat, lng, feet = 1000)
            message = "${hydrants.size} hydrant(s) within 1,000 ft."
        } catch (error: IOException) {
            hydrants = emptyList()
            message = "Can't reach FireDash. Check your internet connection."
        } catch (_: KeyRejectedException) {
            isKeyRejected = true
        } catch (error: ServiceException) {
            hydrants = emptyList()
            message = error.message.orEmpty()
            helpLink = error.link
        } finally {
            isLoading = false
        }
    }

    if (isKeyRejected) {
        ApiKeyErrorScreen(ApiKeyProblem.REJECTED)
        return
    }

    Scaffold { insets ->
        LazyColumn(
            modifier = Modifier.padding(insets).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Hydrant Finder", style = MaterialTheme.typography.headlineMedium)
                    CoordinateField("Latitude", latitude) { latitude = it }
                    CoordinateField("Longitude", longitude) { longitude = it }
                    Button(onClick = { scope.launch { search() } }, enabled = !isLoading) {
                        Text("Search")
                    }
                    Text(if (isLoading) "Searching…" else message)
                    helpLink?.let { link ->
                        TextButton(onClick = { links.openUri(link) }) { Text("Open the Developer Portal") }
                    }
                }
            }
            items(hydrants, key = { it.id }) { HydrantRow(it) }
        }
    }
}

@Composable
private fun CoordinateField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun HydrantRow(hydrant: Hydrant) {
    val status = when (hydrant.inService) {
        true -> "In service"
        false -> "Out of service"
        null -> "Status unknown"
    }
    val flow = hydrant.gpm?.let { "${NumberFormat.getInstance().format(it)} GPM" } ?: "Flow not listed"
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HorizontalDivider()
        Text(
            "${hydrant.distanceFeet} ft · $status",
            style = MaterialTheme.typography.titleMedium,
            color = if (hydrant.inService == false) colors.error else colors.onSurface,
        )
        Text(flow)
        if (hydrant.address.isNotEmpty()) Text(hydrant.address)
        Text(
            "Source: ${hydrant.source}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}
