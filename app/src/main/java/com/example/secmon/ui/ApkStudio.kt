package com.example.secmon.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val StudioBg = Color(0xFF0B0B14)
private val StudioCard = Color(0xFF171626)
private val StudioPurple = Color(0xFF9B7BFF)
private val StudioCyan = Color(0xFF53D8E8)

@Composable
fun ApkStudioHome() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("apk_studio", 0) }
    var page by remember { mutableIntStateOf(0) }
    var appName by remember { mutableStateOf(prefs.getString("app_name", "") ?: "") }
    var apkUri by remember { mutableStateOf<Uri?>(null) }
    var iconUri by remember { mutableStateOf<Uri?>(prefs.getString("icon_uri", null)?.let(Uri::parse)) }
    var status by remember { mutableStateOf("Ready to create a branding profile") }
    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        apkUri = uri
        if (uri != null) status = "APK selected: ${uri.lastPathSegment ?: "package.apk"}"
    }
    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        iconUri = uri
        if (uri != null) {
            prefs.edit().putString("icon_uri", uri.toString()).apply()
            status = "Icon image selected"
        }
    }
    val pages = listOf("Branding", "APK Editor", "Builder", "Advanced")
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF17132A), StudioBg, StudioBg))).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(15.dp), color = StudioPurple.copy(alpha = .18f), modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) { Text("✦", color = StudioPurple, style = MaterialTheme.typography.headlineMedium) }
            }
            Column(Modifier.weight(1f)) {
                Text("APK STUDIO", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text("Customize • Inspect • Build", color = Color(0xFFB7B2CC), style = MaterialTheme.typography.bodySmall)
            }
            Surface(shape = CircleShape, color = Color(0xFF17372F)) {
                Text("LOCAL", color = Color(0xFF6DE0B2), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(18.dp))
        Card(colors = CardDefaults.cardColors(containerColor = StudioCard), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("YOUR APK WORKSPACE", color = StudioCyan, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text("Make every detail feel like yours.", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Manage app branding and inspect packages in one place.", color = Color(0xFFB7B2CC), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("01", "Brand kit", Modifier.weight(1f))
                    StatTile("02", "APK inspect", Modifier.weight(1f))
                    StatTile("03", "Build tools", Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            pages.forEachIndexed { index, label ->
                val selected = page == index
                Surface(
                    onClick = { page = index },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) StudioPurple.copy(alpha = .24f) else StudioCard,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(label, color = if (selected) Color.White else Color(0xFFAAA5BE), style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (page) {
                0 -> {
                    SectionTitle("App Name & Icon Editor", "Create a reusable visual identity for your app.")
                    StudioPanel {
                        Text("APP DISPLAY NAME", color = StudioCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = appName, onValueChange = { appName = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Enter your app name") }, colors = studioFieldColors())
                        Button(onClick = { prefs.edit().putString("app_name", appName.trim()).apply(); status = "Branding profile saved on this device" }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = StudioPurple)) { Text("Save app name") }
                    }
                    StudioPanel {
                        Text("APP ICON / LOGO", color = StudioCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(if (iconUri == null) "No icon selected yet" else "Custom icon image selected", color = Color.White)
                        OutlinedButton(onClick = { iconPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("Choose icon image") }
                        Text("PNG or JPG image. This saves your branding choice; it does not alter an installed app by itself.", color = Color(0xFFAAA5BE), style = MaterialTheme.typography.bodySmall)
                    }
                    StudioPanel {
                        Text("LIVE BRAND PROFILE", color = StudioCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(shape = RoundedCornerShape(15.dp), color = StudioPurple.copy(alpha = .2f), modifier = Modifier.size(54.dp)) { Box(contentAlignment = Alignment.Center) { Text("✦", color = StudioPurple, style = MaterialTheme.typography.headlineMedium) } }
                            Column {
                                Text(appName.ifBlank { "Your App Name" }, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("Custom branding preview", color = Color(0xFFAAA5BE), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                1 -> {
                    SectionTitle("APK Editor", "Import an APK and review its package before making changes.")
                    StudioPanel {
                        Text("SOURCE APK", color = StudioCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(apkUri?.lastPathSegment ?: "No APK selected", color = Color.White)
                        Button(onClick = { apkPicker.launch("application/vnd.android.package-archive") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = StudioPurple)) { Text("Import APK") }
                        Text("Only edit APKs you own or have permission to modify.", color = Color(0xFFAAA5BE), style = MaterialTheme.typography.bodySmall)
                    }
                    StudioPanel {
                        Text("AVAILABLE EDITS", color = StudioCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        FeatureLine("App label", "Brand profile editor")
                        FeatureLine("Icon artwork", "Image selection and preview")
                        FeatureLine("Package details", "Inspection planned for imported APK")
                        FeatureLine("Resources / manifest", "Not yet enabled")
                    }
                }
                2 -> {
                    SectionTitle("APK Builder", "Prepare a customized package for export.")
                    StudioPanel {
                        Text("BUILD WORKSPACE", color = StudioCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(if (apkUri == null) "Import a source APK first." else "Source package selected. Build engine is not connected yet.", color = Color.White)
                        LinearProgressIndicator(progress = { 0f }, modifier = Modifier.fillMaxWidth(), color = StudioPurple, trackColor = Color(0xFF343047))
                        Text("Rebuild and APK signing are not available in this version. No fake APK will be generated.", color = Color(0xFFFFC27A), style = MaterialTheme.typography.bodySmall)
                    }
                    StudioPanel {
                        FeatureLine("1  •  Validate source", "APK structure check")
                        FeatureLine("2  •  Apply branding", "Name and icon resources")
                        FeatureLine("3  •  Rebuild package", "Compile modified resources")
                        FeatureLine("4  •  Sign & export", "Installable APK output")
                    }
                }
                else -> {
                    SectionTitle("Advanced Tools", "A clean toolkit for deeper APK analysis.")
                    StudioPanel {
                        FeatureLine("APK Analyzer", "Package size and metadata")
                        FeatureLine("Permission Explorer", "Requested and granted permissions")
                        FeatureLine("Resource Browser", "Manifest, assets and resources")
                        FeatureLine("Signature Inspector", "Certificate and signer details")
                        FeatureLine("Build History", "Track previous exports")
                    }
                    StudioPanel {
                        Text("SAFETY", color = StudioCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("The studio is designed for apps you own or are authorized to modify. It will not bypass licensing, app protections, or signature verification.", color = Color(0xFFB7B2CC), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Surface(color = Color(0xFF172A29), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(status, color = Color(0xFF83E4C0), modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StatTile(number: String, label: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(12.dp), color = Color(0xFF242138)) {
        Column(Modifier.padding(10.dp)) {
            Text(number, color = StudioPurple, fontWeight = FontWeight.ExtraBold)
            Text(label, color = Color(0xFFB7B2CC), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Color(0xFFAAA5BE), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun StudioPanel(content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = StudioCard), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun FeatureLine(title: String, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = StudioPurple.copy(alpha = .2f), modifier = Modifier.size(30.dp)) {
            Box(contentAlignment = Alignment.Center) { Text("✓", color = StudioPurple) }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, color = Color(0xFFAAA5BE), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun studioFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = StudioPurple,
    unfocusedBorderColor = Color(0xFF49445E),
    cursorColor = StudioPurple
)
