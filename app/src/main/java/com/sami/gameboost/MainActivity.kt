package com.sami.gameboost

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.app.ActivityManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale

private val Bg = Color(0xFF070907)
private val Panel = Color(0xFF121712)
private val Neon = Color(0xFF63F58A)
private val Muted = Color(0xFF9AA69C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { GameBoostApp(this) }
    }
}

data class PingResult(val host: String, val ms: Long?, val message: String)

private suspend fun tcpLatency(host: String, port: Int = 443): PingResult =
    withContext(Dispatchers.IO) {
        val samples = mutableListOf<Long>()
        repeat(3) {
            val socket = Socket()
            try {
                val start = System.nanoTime()
                socket.connect(InetSocketAddress(host, port), 2500)
                samples += (System.nanoTime() - start) / 1_000_000
            } catch (_: Exception) {
                // A failed TCP connection is reported as unavailable, not as a made-up ping.
            } finally {
                try { socket.close() } catch (_: Exception) {}
            }
        }
        if (samples.isEmpty()) PingResult(host, null, "Connection failed")
        else PingResult(host, samples.average().toLong(), "TCP connect average · ${samples.size}/3")
    }

@Composable
private fun GameBoostApp(context: Context) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf("Overview") }
    var pingBusy by remember { mutableStateOf(false) }
    var pingResults by remember { mutableStateOf<List<PingResult>>(emptyList()) }
    var status by remember { mutableStateOf("Ready") }
    var profile by remember { mutableStateOf("Balanced") }

    val displayHz = remember {
        val display = (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay
        display.refreshRate
    }
    val batteryIntent = remember {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }
    val batteryTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
    val tempC = if (batteryTemp >= 0) batteryTemp / 10f else null
    val thermalText = remember {
        if (Build.VERSION.SDK_INT >= 29) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Normal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                else -> "Unknown"
            }
        } else "Not available on this Android version"
    }
    val memory = remember {
        val info = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
        val freeGb = info.availMem / (1024.0 * 1024 * 1024)
        String.format(Locale.US, "%.1f GB available", freeGb)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Neon, background = Bg, surface = Panel,
            onPrimary = Color.Black, onBackground = Color.White, onSurface = Color.White
        )
    ) {
        Column(
            Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("S4MI GAMEBOOST", color = Neon, fontSize = 24.sp)
                    Text("REDMI A5 · ANDROID EDITION", color = Muted, fontSize = 11.sp)
                }
                Text("● ONLINE", color = Neon, fontSize = 12.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Overview", "Network", "Profiles").forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab) }
                    )
                }
            }

            when (selectedTab) {
                "Overview" -> {
                    MetricCard("DISPLAY REFRESH RATE", String.format(Locale.US, "%.0f Hz (reported)", displayHz),
                        "This is the display mode, not a measurement of your game's FPS.")
                    MetricCard("AVAILABLE MEMORY", memory, "Android system memory snapshot.")
                    MetricCard("THERMAL STATUS", thermalText, tempC?.let { "Battery sensor: ${String.format(Locale.US, "%.1f", it)} °C" } ?: "Battery temperature unavailable.")
                    MetricCard("DEVICE", "${Build.MANUFACTURER} ${Build.MODEL}", "The app does not change CPU/GPU clocks.")
                    Text("FPS LIMITATION", color = Neon, fontSize = 13.sp)
                    Text(
                        "Android does not let an ordinary third-party app read another game's exact FPS. Use the game's built-in FPS counter, if available. This dashboard does not fabricate FPS values.",
                        color = Muted, fontSize = 12.sp
                    )
                }
                "Network" -> {
                    Text("NETWORK LATENCY TEST", color = Neon, fontSize = 17.sp)
                    Text("Tests TCP connection setup to public endpoints. This is useful for comparison, but it is not the same as in-game UDP ping.", color = Muted, fontSize = 12.sp)
                    Button(
                        enabled = !pingBusy,
                        onClick = {
                            scope.launch {
                                pingBusy = true
                                status = "Testing…"
                                pingResults = listOf(
                                    tcpLatency("1.1.1.1"),
                                    tcpLatency("8.8.8.8"),
                                    tcpLatency("www.google.com")
                                )
                                status = "Test complete"
                                pingBusy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Neon, contentColor = Color.Black)
                    ) { Text(if (pingBusy) "TESTING…" else "RUN LATENCY TEST") }
                    Text(status, color = Muted, fontSize = 12.sp)
                    pingResults.forEach {
                        MetricCard(it.host, it.ms?.let { ms -> "$ms ms" } ?: "Unavailable", it.message)
                    }
                    OutlinedButton(
                        onClick = {
                            try { context.startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) }
                            catch (_: Exception) {}
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("OPEN WI-FI SETTINGS") }
                    Text("Tip: compare 5 GHz Wi-Fi against mobile data from the same room and repeat tests. Choose the connection with lower, steadier results.", color = Muted, fontSize = 12.sp)
                }
                else -> {
                    Text("GAMING PROFILES", color = Neon, fontSize = 17.sp)
                    Text("Profiles provide safe checklists. Android does not grant this app permission to force system performance modes or kill other apps.", color = Muted, fontSize = 12.sp)
                    listOf("Balanced", "Cool & Stable", "Network Focus").forEach { item ->
                        Card(
                            onClick = { profile = item },
                            colors = CardDefaults.cardColors(containerColor = if (profile == item) Color(0xFF1D3324) else Panel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item)
                                Text(if (profile == item) "SELECTED" else "SELECT", color = Neon, fontSize = 11.sp)
                            }
                        }
                    }
                    MetricCard("ACTIVE PROFILE", profile, when (profile) {
                        "Cool & Stable" -> "Lower in-game graphics if heat rises; remove the case if safe; avoid gaming while charging."
                        "Network Focus" -> "Prefer stable 5 GHz Wi-Fi near the router; pause downloads and cloud backups."
                        else -> "Use the game's stable graphics preset and keep adequate free storage."
                    })
                }
            }

            Divider(color = Color(0xFF303A32))
            Text("S4MI GAMEBOOST 1.0.0 · NO ROOT · NO SHIZUKU", color = Muted, fontSize = 10.sp)
            Text("No hidden tweaks. No fake FPS or ping claims. Your device and game remain in control.", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, detail: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = Muted, fontSize = 10.sp)
            Text(value, color = Neon, fontSize = 21.sp)
            Text(detail, color = Muted, fontSize = 11.sp)
        }
    }
}
