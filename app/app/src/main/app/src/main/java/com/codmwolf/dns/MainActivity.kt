package com.codmwolf.dns

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress

private val Navy = Color(0xFF0A1020)
private val Panel = Color(0xFF151F33)
private val Blue = Color(0xFF24A8FF)
private val White = Color(0xFFF4F7FF)

data class DnsProfile(
    val name: String,
    val primary: String,
    val secondary: String = "",
    val custom: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WolfApp() }
    }
}

@Composable
fun WolfApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("wolf", 0)
    }

    val defaults = listOf(
        DnsProfile("TURKEY DNS", "45.12.55.56", "88.247.165.215"),
        DnsProfile("NORD DNS", "103.86.96.100", "103.86.99.100"),
        DnsProfile("COMSS DNS", "95.217.205.213"),
        DnsProfile("GOOGLE DNS", "8.8.8.8", "8.8.4.4")
    )

    var dns by remember {
        mutableStateOf(
            prefs.getString("dns", null)?.lines()
                ?.filter { it.isNotBlank() }
                ?.mapNotNull {
                    val p = it.split("|")
                    if (p.size == 4)
                        DnsProfile(p[0], p[1], p[2], p[3].toBoolean())
                    else null
                }?.ifEmpty { defaults } ?: defaults
        )
    }

    var configs by remember {
        mutableStateOf(
            prefs.getString("configs", "")!!
                .split("\n").filter { it.isNotBlank() }
        )
    }

    var tab by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("آماده اتصال") }
    var result by remember { mutableStateOf("هنوز تستی انجام نشده") }

    var showDns by remember { mutableStateOf(false) }
    var showConfig by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var ip1 by remember { mutableStateOf("") }
    var ip2 by remember { mutableStateOf("") }
    var config by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()

    fun saveDns() {
        prefs.edit().putString(
            "dns",
            dns.joinToString("\n") {
                "${it.name}|${it.primary}|${it.secondary}|${it.custom}"
            }
        ).apply()
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Blue,
            background = Navy,
            surface = Panel
        )
    ) {
        Column(
            Modifier.fillMaxSize()
                .background(Navy)
                .padding(18.dp)
        ) {
            Text("🐺 CODM WOLF", color = White,
                fontSize = 25.sp, fontWeight = FontWeight.Black)

            Text("DNS • VPN • GAMING",
                color = Blue, fontSize = 12.sp)

            Spacer(Modifier.height(20.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Panel
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("WOLF CONNECTION",
                        color = Blue, fontWeight = FontWeight.Bold)

                    Text(status, color = White, fontSize = 19.sp)

                    Button(onClick = {
                        status = "اتصال VPN هنوز پیاده‌سازی نشده است"
                    }) {
                        Text("CONNECT")
                    }

                    Text(
                        "نسخه آزمایشی؛ اتصال واقعی هنوز فعال نیست",
                        color = Color.LightGray,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("DNS") }
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("V2RAY") }
                )
            }

            Spacer(Modifier.height(12.dp))

            if (tab == 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("DNS SERVERS", color = White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))

                    Button(onClick = {
                        name = ""
                        ip1 = ""
                        ip2 = ""
                        showDns = true
                    }) { Text("+ افزودن") }
                }

                LazyColumn(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(dns) { item ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = Panel
                            )
                        ) {
                            Row(
                                Modifier.fillMaxWidth()
                                    .clickable {
                                        selected = dns.indexOf(item)
                                    }.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = dns.getOrNull(selected) == item,
                                    onClick = {
                                        selected = dns.indexOf(item)
                                    }
                                )

                                Column(Modifier.weight(1f)) {
                                    Text(item.name, color = White,
                                        fontWeight = FontWeight.Bold)
                                    Text(
                                        item.primary + " " + item.secondary,
                                        color = Color.LightGray,
                                        fontSize = 11.sp
                                    )
                                }

                                if (item.custom) {
                                    TextButton(onClick = {
                                        dns = dns - item
                                        saveDns()
                                    }) { Text("حذف") }
                                }
                            }
                        }
                    }
                }

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val host = dns.getOrNull(selected)?.primary
                            ?: return@Button

                        result = "در حال تست..."

                        scope.launch {
                            val ms = withContext(Dispatchers.IO) {
                                try {
                                    val start = System.currentTimeMillis()
                                    val ok = InetAddress.getByName(host)
                                        .isReachable(2500)
                                    if (ok) System.currentTimeMillis() - start
                                    else -1L
                                } catch (_: Exception) {
                                    -1L
                                }
                            }

                            result = if (ms >= 0)
                                "پاسخ: $ms ms"
                            else
                                "پاسخی دریافت نشد؛ ممکن است ICMP مسدود باشد."
                        }
                    }
                ) { Text("تست پینگ DNS") }

            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("V2RAY CONFIGS",
                        color = White, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))

                    Button(onClick = {
                        config = ""
                        showConfig = true
                    }) { Text("+ افزودن") }
                }

                Text(
                    "VLESS • VMess • Trojan • Shadowsocks",
                    color = Blue, fontSize = 12.sp
                )

                LazyColumn(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(configs) { cfg ->
                        Card(colors = CardDefaults.cardColors(
                            containerColor = Panel
                        )) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    cfg.take(38),
                                    color = White,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    configs = configs - cfg
                                    prefs.edit().putString(
                                        "configs", configs.joinToString("\n")
                                    ).apply()
                                }) { Text("حذف") }
                            }
                        }
                    }
                }

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        result = "تست واقعی نیازمند موتور Xray است."
                    }
                ) { Text("تست کانفیگ") }
            }

            Text(result, color = Blue, fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp))

            Spacer(Modifier.height(8.dp))

            Text(
                "CODM WOLF DNS • BUILT FOR GAMERS",
                color = Color.Gray,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }

    if (showDns) {
        AlertDialog(
            onDismissRequest = { showDns = false },
            title = { Text("افزودن DNS") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it },
                        label = { Text("نام DNS") })
                    OutlinedTextField(ip1, { ip1 = it },
                        label = { Text("DNS 1") })
                    OutlinedTextField(ip2, { ip2 = it },
                        label = { Text("DNS 2") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank() && ip1.isNotBlank()) {
                        dns = dns + DnsProfile(
                            name.trim(), ip1.trim(), ip2.trim(), true
                        )
                        saveDns()
                    }
                    showDns = false
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { showDns = false }) {
                    Text("لغو")
                }
            }
        )
    }

    if (showConfig) {
        AlertDialog(
            onDismissRequest = { showConfig = false },
            title = { Text("افزودن کانفیگ V2Ray") },
            text = {
                OutlinedTextField(
                    config,
                    { config = it },
                    label = { Text("لینک یا JSON کانفیگ") },
                    minLines = 4
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (config.isNotBlank()) {
                        configs = configs + config.trim()
                        prefs.edit().putString(
                            "configs", configs.joinToString("\n")
                        ).apply()
                    }
                    showConfig = false
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { showConfig = false }) {
                    Text("لغو")
                }
            }
        )
    }
}
