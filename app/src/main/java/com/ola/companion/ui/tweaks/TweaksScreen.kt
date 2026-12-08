package com.ola.companion.ui.tweaks

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ola.companion.sola.SolaData
import com.ola.companion.sola.VinDecoder
import com.ola.companion.ui.common.ConnectedButtonGroup
import com.ola.companion.ui.common.ExpressiveCard
import com.ola.companion.ui.common.ExpressiveReveal
import com.ola.companion.ui.common.EyebrowRow
import com.ola.companion.ui.common.LivePulseDot
import com.ola.companion.ui.common.Pill
import com.ola.companion.ui.common.bouncyClickable
import com.ola.companion.ui.theme.LocalOlaExtendedColors

private enum class RefCat(val label: String) { FAULT("Faults"), DTC("DTCs"), LIVE("Live"), CAN("CAN") }

@Composable
fun TweaksScreen() {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ext = LocalOlaExtendedColors.current
    val data = remember { SolaData(context) }
    var vin by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(RefCat.FAULT) }
    var query by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Sola WiFi-CAN & Offline Reference", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    Text("Tweaks", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                }
                Pill("gRPC :50005", ext.onAmberContainer, ext.amberContainer)
            }
        }

        // Sola Live Diagnostics Hero Card
        item {
            ExpressiveReveal(delayIndex = 0) {
                ExpressiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = ext.amberContainer,
                    cornerRadius = 30.dp,
                    padding = 18.dp,
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Pill("SOLA LIVE TOOLKIT", ext.onAmberContainer, Color.Black.copy(alpha = if (ext.isDark) 0.24f else 0.08f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            LivePulseDot(ext.onAmberContainer, size = 6.dp)
                            Text("Hotspot ready", style = MaterialTheme.typography.labelSmall, color = ext.onAmberContainer)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Live CAN Diagnostics", style = MaterialTheme.typography.headlineMedium, color = ext.onAmberContainer)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Overview, faults, actuator tests, modes, resets and developer tools over the scooter WiFi hotspot (gRPC :50005).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.onAmberContainer.copy(alpha = 0.86f),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SolaMiniTile("CAN msgs", "${data.canSignals.size}", Modifier.weight(1f))
                        SolaMiniTile("DTCs", "${data.dtcs.size}", Modifier.weight(1f))
                        SolaMiniTile("Bus", "500 kbps", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(CircleShape)
                            .background(ext.onAmberContainer)
                            .bouncyClickable {
                                runCatching { context.startActivity(Intent(context, dev.sola.MainActivity::class.java)) }
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, tint = ext.amberContainer, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open live diagnostics", style = MaterialTheme.typography.titleMedium, color = ext.amberContainer, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Interactive 17-char VIN Decoder
        item {
            ExpressiveReveal(delayIndex = 1) {
                ExpressiveCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EyebrowRow(left = "VIN decoder", modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceContainerHigh)
                                .bouncyClickable {
                                    vin = if (vin.startsWith("P53AW")) "P53BS25K1S0019284" else "P53AW24G9R0048219"
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("Try sample", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    TonalTextField(vin, "Enter 17-char Ola VIN") { vin = it.uppercase().take(17) }
                    Spacer(Modifier.height(12.dp))
                    val id = VinDecoder.decode(vin)
                    if (id != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VinSpecTile("Model", id.model, Modifier.weight(1f))
                            VinSpecTile("Gen", id.generation, Modifier.weight(1f))
                            VinSpecTile("Pack", id.battery.ifBlank { "—" }, Modifier.weight(1f))
                        }
                    } else {
                        Text(
                            "Enter a 17-character VIN (e.g. P53AW…) to identify scooter model, generation and pack.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Reference Browser Header
        item {
            ExpressiveReveal(delayIndex = 2) {
                ExpressiveCard(Modifier.fillMaxWidth()) {
                    EyebrowRow(left = "Reference browser", right = "${data.canSignals.size} CAN signals")
                    Spacer(Modifier.height(10.dp))
                    ConnectedButtonGroup(
                        items = RefCat.entries,
                        selected = cat,
                        labelOf = { it.label },
                        onSelect = { cat = it; query = "" },
                    )
                    Spacer(Modifier.height(10.dp))
                    TonalTextField(query, "Search ${cat.label.lowercase()}…") { query = it }
                }
            }
        }

        val q = query.trim().lowercase()
        when (cat) {
            RefCat.FAULT -> items(
                data.faults.filter { q.isBlank() || it.title.lowercase().contains(q) || it.component.lowercase().contains(q) }.take(60),
            ) {
                val (bg, fg) = severityColors(it.severity)
                RefItemRow(it.title, "${it.component} · ${it.description.take(46)}", it.severity, bg, fg)
            }
            RefCat.DTC -> items(
                data.dtcs.filter { q.isBlank() || it.code.lowercase().contains(q) || it.description.lowercase().contains(q) }.take(60),
            ) {
                RefItemRow(it.code, it.description, it.ecu, ext.amberContainer, ext.onAmberContainer)
            }
            RefCat.LIVE -> items(
                data.liveParams.filter { q.isBlank() || it.name.lowercase().contains(q) || it.dbcName.lowercase().contains(q) }.take(60),
            ) {
                RefItemRow(it.name, "${it.dbcName} · 0x${it.canId}", it.unit.ifBlank { it.ecu }, cs.tertiaryContainer, cs.onTertiaryContainer)
            }
            RefCat.CAN -> items(
                data.canSignals.filter { q.isBlank() || it.name.lowercase().contains(q) || it.message.lowercase().contains(q) }.take(60),
            ) {
                RefItemRow(it.name, "${it.message} · ${it.length}-bit", "0x%03X".format(it.id), cs.primaryContainer, cs.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun SolaMiniTile(label: String, value: String, modifier: Modifier = Modifier) {
    val ext = LocalOlaExtendedColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (ext.isDark) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, fontSize = 10.sp, color = ext.onAmberContainer.copy(alpha = 0.75f))
        Text(value, fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ext.onAmberContainer)
    }
}

@Composable
private fun VinSpecTile(label: String, value: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surfaceContainerHigh)
            .padding(10.dp),
    ) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, fontSize = 9.5.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = cs.primary, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun RefItemRow(title: String, sub: String, badge: String, badgeBg: Color, badgeFg: Color) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cs.surfaceContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, fontFamily = FontFamily.Monospace, maxLines = 1)
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(badgeBg)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(badge, style = MaterialTheme.typography.labelSmall, color = badgeFg, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun severityColors(sev: String): Pair<Color, Color> {
    val cs = MaterialTheme.colorScheme
    val ext = LocalOlaExtendedColors.current
    return when (sev.uppercase()) {
        "CRITICAL" -> cs.errorContainer to cs.onErrorContainer
        "HIGH", "MAJOR" -> ext.amberContainer to ext.onAmberContainer
        else -> cs.tertiaryContainer to cs.onTertiaryContainer
    }
}

@Composable
private fun TonalTextField(value: String, hint: String, onChange: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        placeholder = { Text(hint, color = cs.outline) },
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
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
