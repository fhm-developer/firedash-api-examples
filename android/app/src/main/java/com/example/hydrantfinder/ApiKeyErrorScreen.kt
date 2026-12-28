package com.example.hydrantfinder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

object DeveloperPortal {
    const val REGISTER = "https://developer.firedash.us/hub/register.php"
    const val APPLICATIONS = "https://developer.firedash.us/hub/?page=apps"
    const val SUBSCRIBE = "https://developer.firedash.us/hub/?page=subscribe"
}

enum class ApiKeyProblem(val title: String, val details: String) {
    MISSING(
        "API key missing",
        "Add FIREDASH_API_KEY to android/local.properties, then build and run again.",
    ),
    REJECTED(
        "API key not accepted",
        "FireDash didn't accept the key in android/local.properties. Correct it, then build and run again.",
    ),
}

/** Shown instead of the search when the app has no working API key. */
@Composable
fun ApiKeyErrorScreen(problem: ApiKeyProblem) {
    val links = LocalUriHandler.current

    Scaffold { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(problem.title, style = MaterialTheme.typography.headlineSmall)
            Text(problem.details, textAlign = TextAlign.Center)
            when (problem) {
                ApiKeyProblem.MISSING -> {
                    Button(onClick = { links.openUri(DeveloperPortal.REGISTER) }) {
                        Text("Create a developer account")
                    }
                    TextButton(onClick = { links.openUri(DeveloperPortal.APPLICATIONS) }) {
                        Text("I have an account")
                    }
                }
                ApiKeyProblem.REJECTED ->
                    Button(onClick = { links.openUri(DeveloperPortal.APPLICATIONS) }) {
                        Text("Check your applications")
                    }
            }
        }
    }
}
