package com.example.secmon.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.secmon.data.Store
import com.example.secmon.detection.*
import com.example.secmon.monitoring.ScanWorker
import kotlinx.coroutines.*

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val scanner = Scanner(app)
    private val store = Store(app)
    val device = scanner.deviceInfo()
    var findings by mutableStateOf<List<Finding>?>(null); private set
    var apps by mutableStateOf<List<AppInfo>>(emptyList()); private set
    var history by mutableStateOf(store.history); private set
    var monitoring by mutableStateOf(store.monitoring); private set
    var lastScan by mutableStateOf(store.lastScan); private set
    var error by mutableStateOf<String?>(null); private set
    var scanning by mutableStateOf(false); private set

    fun scan() = viewModelScope.launch {
        if (scanning) return@launch
        scanning = true
        try {
            val result = withContext(Dispatchers.IO) { scanner.scan().also { store.record(it) } }
            apps = withContext(Dispatchers.IO) { scanner.apps() }
            findings = result; history = store.history; lastScan = store.lastScan; error = null
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = "Scan failed. Try again." }
        finally { scanning = false }
    }
    fun monitor(on: Boolean) { store.monitoring = on; monitoring = on; ScanWorker.set(getApplication(), on) }
    fun delete() { monitor(false); store.clear(); history = emptyList(); findings = null; lastScan = 0 }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setContent {
            MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) { Surface(Modifier.fillMaxSize()) { Home() } }
        }
    }
}

@Composable
fun Home(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.monitor(true)
    }
    Column(Modifier.safeDrawingPadding().padding(horizontal = 16.dp)) {
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp) {
            listOf("Status", "Apps", "History", "Privacy", "Settings", "Studio").forEachIndexed { i, t ->
                Tab(tab == i, { tab = i }, text = { Text(t) })
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
            when (tab) {
                0 -> {
                    item { Text("Device information", style = MaterialTheme.typography.titleLarge) }
                    item { Text(vm.device) }
                    item {
                        Button(onClick = { vm.scan() }, enabled = !vm.scanning) {
                            Text(if (vm.scanning) "Scanning…" else "Scan device")
                        }
                    }
                    vm.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
                    if (vm.lastScan > 0) item { Text("Last scan: ${java.util.Date(vm.lastScan)}") }
                    vm.findings?.let { list ->
                        item { Text(if (list.isEmpty()) "No indicators found by these checks" else "${list.size} item(s) to review", style = MaterialTheme.typography.titleLarge) }
                        items(list, key = { it.id }) { InfoCard("${it.severity}: ${it.title}", it.advice) }
                    }
                    item { Text("These checks identify limited security indicators. They do not certify that a device is malware-free.") }
                }
                1 -> {
                    item {
                        Text("Installed apps", style = MaterialTheme.typography.titleLarge)
                        Text("Tap an app to view its granted permissions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (vm.apps.isEmpty()) item {
                        Text("Run a scan to list launchable apps.")
                        Button(onClick = { vm.scan() }, enabled = !vm.scanning) { Text(if (vm.scanning) "Scanning…" else "Scan apps") }
                    }
                    items(vm.apps, key = { it.pkg }) { app -> AppCard(app) }
                }
                2 -> {
                    if (vm.history.isEmpty()) item { Text("No alerts yet.") }
                    items(vm.history) { Text(it) }
                }
                3 -> {
                    item { Text("Privacy & data", style = MaterialTheme.typography.titleLarge) }
                    item { Text("Security checks and alert history are processed and stored locally on this device. This app does not request Internet access and does not upload scan results.") }
                    item { Text("The app lists launchable apps and reads their package metadata and granted permissions to show an overview. It does not inspect private app data, messages, passwords, or files.") }
                    item { Text("Background checks are optional and run through Android WorkManager. Android may delay them during battery-saving modes.") }
                    item { Text("You can stop monitoring and delete locally stored history from Settings. Uninstalling the app also removes its private app data.") }
                    item { Text("Root checks use limited indicators and can miss hidden or temporary root. A finding is not proof of malware.") }
                }
                4 -> {
                    item { Text("Settings", style = MaterialTheme.typography.titleLarge) }
                    item { Text("Optional background security checks run about every 12 hours. Android may delay scheduled work.") }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Background monitoring", modifier = Modifier.weight(1f))
                            Switch(checked = vm.monitoring, onCheckedChange = { on ->
                                if (!on) vm.monitor(false)
                                else if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                    ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else vm.monitor(true)
                            })
                        }
                    }
                    item { Text("Notification permission is used only to show security alerts. If denied, scheduled checks may still run but alerts cannot be displayed.") }
                    item { OutlinedButton(onClick = { vm.delete() }) { Text("Stop monitoring & delete local data") } }
                }
                else -> { item { ApkStudioHome() } }
            }
        }
    }
}

@Composable
private fun AppCard(app: AppInfo) {
    val context = LocalContext.current
    val pm = context.packageManager
    var expanded by remember(app.pkg) { mutableStateOf(false) }
    val iconBitmap = remember(app.pkg) {
        runCatching {
            val drawable = pm.getApplicationIcon(app.pkg)
            val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
            val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
            Bitmap.createBitmap(width.coerceAtMost(256), height.coerceAtMost(256), Bitmap.Config.ARGB_8888).also { bitmap ->
                drawable.setBounds(0, 0, bitmap.width, bitmap.height)
                drawable.draw(Canvas(bitmap))
            }.asImageBitmap()
        }.getOrNull()
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (iconBitmap != null) {
                    Image(iconBitmap, contentDescription = "${app.name} app icon", modifier = Modifier.size(48.dp))
                } else {
                    Surface(modifier = Modifier.size(48.dp), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Box(contentAlignment = Alignment.Center) { Text(app.name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge) }
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(app.name, style = MaterialTheme.typography.titleMedium)
                    Text("Version ${app.version}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(app.pkg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (expanded) "▲" else "▼", color = MaterialTheme.colorScheme.primary)
            }
            if (expanded) {
                HorizontalDivider()
                Text("Granted permissions (${app.granted.size})", style = MaterialTheme.typography.titleSmall)
                if (app.granted.isEmpty()) Text("No granted permissions were reported.")
                else {
                    val groups = app.granted.groupBy { permissionCategory(pm, it) }
                    listOf("Dangerous", "Normal", "Special / other").forEach { group ->
                        val names = groups[group].orEmpty().sorted()
                        if (names.isNotEmpty()) {
                            Text("$group (${names.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            names.forEach { permission -> Text("• ${permission.substringAfterLast('.')}", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
                TextButton(onClick = {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}")))
                }) { Text("Open Android app settings") }
            }
        }
    }
}

private fun permissionCategory(pm: PackageManager, permission: String): String {
    return runCatching {
        val level = pm.getPermissionInfo(permission, 0).protectionLevel
        when (level and PermissionInfo.PROTECTION_MASK_BASE) {
            PermissionInfo.PROTECTION_DANGEROUS -> "Dangerous"
            PermissionInfo.PROTECTION_NORMAL -> if (level and PermissionInfo.PROTECTION_FLAG_APPOP != 0) "Special / other" else "Normal"
            else -> "Special / other"
        }
    }.getOrDefault("Special / other")
}

@Composable
fun InfoCard(title: String, body: String, onSettings: (() -> Unit)? = null) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body)
            if (onSettings != null) TextButton(onSettings) { Text("Manage in Settings") }
        }
    }
}
