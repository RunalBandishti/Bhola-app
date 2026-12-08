package com.ola.companion.ui.security

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ola.companion.sola.SolaEngine
import com.ola.companion.ui.common.ConnectedButtonGroup
import com.ola.companion.ui.common.ExpressiveCard
import com.ola.companion.ui.common.MonoBox
import com.ola.companion.ui.common.Pill
import com.ola.companion.ui.common.bouncyClickable

@Composable
fun SecurityConsoleScreen(onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val findings = remember { SolaEngine.findings() }
    val showFixed = remember { mutableStateMapOf<String, Boolean>() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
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
                    Text("On-device ECU & crypto simulator", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    Text("Security Console", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                }
            }
        }

        items(findings) { f ->
            val fixed = showFixed[f.number] == true
            ExpressiveCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(
                        text = "${f.number} · ${if (fixed) "FIXED" else "SHIPPED"}",
                        fg = if (fixed) cs.onPrimaryContainer else cs.onErrorContainer,
                        bg = if (fixed) cs.primaryContainer else cs.errorContainer,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(f.title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(f.subtitle, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))

                AnimatedContent(
                    targetState = fixed,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "secDiff",
                ) { isFixed ->
                    MonoBox(
                        lines = if (isFixed) f.fixed else f.shipped,
                        textColor = if (isFixed) cs.primary else cs.error,
                    )
                }

                Spacer(Modifier.height(12.dp))
                ConnectedButtonGroup(
                    items = listOf(false, true),
                    selected = fixed,
                    labelOf = { if (it) "Run fixed" else "Run shipped" },
                    onSelect = { showFixed[f.number] = it },
                    activeContainerOf = { if (it) cs.primary else Color(0xFFFF5C72) },
                    activeContentOf = { if (it) cs.onPrimary else Color(0xFF36000A) },
                )

                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.primaryContainer)
                        .padding(12.dp),
                ) {
                    Text(f.fix, style = MaterialTheme.typography.labelSmall, color = cs.onPrimaryContainer)
                }
            }
        }
    }
}
