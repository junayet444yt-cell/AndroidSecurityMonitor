package com.example.secmon.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
        TabRow(tab) {
            listOf("Status", "Apps", "History", "Privacy", "Settings").forEachIndexed { i, t ->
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
                    if (vm.apps.isEmpty()) item { Text("Run a scan to list launchable apps.") }
                    items(vm.apps, key = { it.pkg }) { app ->
                        val detail = (listOf("${app.pkg}, version ${app.version}") + permissionNotes(app.granted) +
                            app.granted.map { it.substringAfterLast('.') }).joinToString("\n")
                        InfoCard(app.name, detail) {
                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}")))
                        }
                    }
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
                else -> {
                    item { Text("Settings", style = MaterialTheme.typography.titleLarge) }
                    item { Text("Optional background security checks run about every 12 hours. Android may delay scheduled work.") }
                    item {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("Background monitoring", modifier = Modifier.weight(1f))
                            Switch(checked = vm.monitoring, onCheckedChange = { on ->
                                if (!on) vm.monitor(false)
                                else if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                    ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else vm.monitor(true)
                            })
                        }
                    }
                    item { Text("Notification permission is used only to show security alerts. If denied, scheduled checks may still run but alerts cannot be displayed.") }
                    item { OutlinedButton(onClick = { vm.delete() }) { Text("Stop monitoring & delete local data") } }
                }
            }
        }
    }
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
