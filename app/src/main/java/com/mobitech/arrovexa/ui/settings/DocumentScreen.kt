package com.mobitech.arrovexa.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.ui.components.BackTopBar
import com.mobitech.arrovexa.ui.components.ScreenBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shows the bundled privacy policy or terms text, available offline. */
@Composable
fun DocumentScreen(document: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val (titleRes, rawRes) = if (document == "terms") R.string.settings_terms to R.raw.terms else R.string.settings_privacy_policy to R.raw.privacy_policy
    var text by remember { mutableStateOf("") }
    LaunchedEffect(rawRes) {
        text = withContext(Dispatchers.IO) {
            context.resources.openRawResource(rawRes).bufferedReader().use { it.readText() }
        }
    }
    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            BackTopBar(stringResource(titleRes), onBack)
            Text(
                text,
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
