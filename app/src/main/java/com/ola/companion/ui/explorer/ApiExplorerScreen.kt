package com.ola.companion.ui.explorer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ola.companion.data.Endpoint
import com.ola.companion.data.EndpointCatalog
import com.ola.companion.data.OlaRepository
import com.ola.companion.data.Result
import com.ola.companion.ui.common.ExpressiveCard
import com.ola.companion.ui.common.MonoBox
import com.ola.companion.ui.common.Pill
import com.ola.companion.ui.common.bouncyClickable
import com.ola.companion.ui.theme.LocalOlaExtendedColors
import kotlinx.coroutines.launch

@Composable
fun ApiExplorerScreen(repo: OlaRepository, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val results = remember { mutableStateMapOf<String, String>() }
    val scope = rememberCoroutineScope()

    val q = query.trim().lowercase()
    val filtered = EndpointCatalog.all.filter {
        q.isBlank() || it.path.lowercase().contains(q) || it.group.lowercase().contains(q) || it.method.lowercase() == q
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerHigh)
                            .bouncyClickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onSurface)
                    }
                    Column {
                        Text(
                            com.ola.companion.data.Graph.dataBaseUrl(androidx.compose.ui.platform.LocalContext.current)
                                .removePrefix("https://").removePrefix("http://").trimEnd('/'),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                        Text("API Explorer", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                    }
                }
                Pill("${EndpointCatalog.all.size} routes", cs.onTertiaryContainer, cs.tertiaryContainer)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                placeholder = { Text("Search path, method or group…", color = cs.outline) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cs.surfaceContainerHighest,
                    unfocusedContainerColor = cs.surfaceContainerHigh,
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = cs.onSurface,
                    unfocusedTextColor = cs.onSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        items(filtered) { ep ->
            EndpointRow(ep, results[ep.path]) {
                val hasParams = ep.path.contains("{")
                if (ep.method == "GET" && !hasParams) {
                    results[ep.path] = "Calling…"
                    scope.launch {
                        results[ep.path] = when (val r = repo.rawGet(ep.path)) {
                            is Result.Ok -> r.value.take(1200).ifBlank { "(empty 200)" }
                            is Result.Err -> "ERROR ${r.code ?: ""}: ${r.message}"
                        }
                    }
                } else {
                    results[ep.path] = if (hasParams) {
                        "Needs a path parameter — not callable here"
                    } else {
                        "${ep.method} is a write — not invoked from the explorer"
                    }
                }
            }
        }
    }
}

@Composable
private fun EndpointRow(ep: Endpoint, result: String?, onRun: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val (bg, fg) = methodColors(ep.method)
    ExpressiveCard(Modifier.fillMaxWidth(), cornerRadius = 22.dp, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(ep.method, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(ep.path, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, fontFamily = FontFamily.Monospace)
                Text(ep.group, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(cs.primaryContainer)
                    .bouncyClickable(onClick = onRun)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text("Run", style = MaterialTheme.typography.labelSmall, color = cs.onPrimaryContainer, fontWeight = FontWeight.Bold)
            }
        }
        if (result != null) {
            Spacer(Modifier.height(10.dp))
            MonoBox(listOf(result))
        }
    }
}

@Composable
private fun methodColors(m: String): Pair<Color, Color> {
    val cs = MaterialTheme.colorScheme
    val ext = LocalOlaExtendedColors.current
    return when (m) {
        "GET" -> cs.primaryContainer to cs.onPrimaryContainer
        "POST" -> cs.tertiaryContainer to cs.onTertiaryContainer
        "PUT", "PATCH" -> ext.amberContainer to ext.onAmberContainer
        else -> cs.errorContainer to cs.onErrorContainer
    }
}
