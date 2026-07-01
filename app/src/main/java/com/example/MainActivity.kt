package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.DiagnosticItem
import com.example.model.DiagnosticStatus
import com.example.model.WifiChannelData
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) { innerPadding ->
                    MainScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val viewModel: MainViewModel = viewModel()

    val diagnosticItems by viewModel.diagnosticItems.collectAsState()
    val isScanningDiag by viewModel.isScanningDiagnostics.collectAsState()

    var activeTab by remember { mutableStateOf(0) }

    // Request permissions reactively at startup
    val permissionsToRequest = arrayOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.CAMERA,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        viewModel.runDiagnostics()
    }

    LaunchedEffect(Unit) {
        val deniedList = permissionsToRequest.filter {
            context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (deniedList.isNotEmpty()) {
            permissionLauncher.launch(deniedList.toTypedArray())
        }
    }

    Column(modifier = modifier) {
        // 1. Telemetry Header Panel (Scientific Laboratory Terminal Vibe)
        LabHeaderPanel(onRefresh = { viewModel.runDiagnostics() }, isRefreshing = isScanningDiag)

        // 2. Navigation Tabs
        TabRow(
            selectedTabIndex = activeTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                    color = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Tuner Audit", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Default.Build, contentDescription = "Tuner Audit", modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("VLF SDR", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Default.Refresh, contentDescription = "VLF SDR", modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text("EMI Camera", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Default.Search, contentDescription = "EMI Camera", modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = activeTab == 3,
                onClick = { activeTab = 3 },
                text = { Text("Wi-Fi RF", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                icon = { Icon(Icons.Default.Info, contentDescription = "Wi-Fi RF", modifier = Modifier.size(18.dp)) }
            )
        }

        // 3. Main Views
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (activeTab) {
                0 -> TunerAuditView(diagnosticItems = diagnosticItems, onTriggerPermission = {
                    permissionLauncher.launch(permissionsToRequest)
                })
                1 -> VlfSdrView(viewModel = viewModel)
                2 -> CameraEmiView(viewModel = viewModel)
                3 -> WifiSdrView(viewModel = viewModel)
            }
        }
    }
}

// Custom Modifier helper to avoid layout issues
fun Modifier.fillSomeMaxSize() = this.fillMaxSize()

@Composable
fun LabHeaderPanel(onRefresh: () -> Unit, isRefreshing: Boolean) {
    val model = remember { android.os.Build.MODEL }
    val hardware = remember { android.os.Build.HARDWARE }
    
    Card(
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RF TV EXPLORER",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "HW: $hardware | BOARD: $model | SDR SPECTRUM AUDITOR",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .testTag("refresh_diagnostics_button")
                    .size(36.dp)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        RoundedCornerShape(4.dp)
                    )
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Re-Audit Hardware",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// VIEW 1: TUNER AUDIT & FEASIBILITY REPORT
// ==========================================
@Composable
fun TunerAuditView(
    diagnosticItems: List<DiagnosticItem>,
    onTriggerPermission: () -> Unit
) {
    var showRedesignWiki by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FeasibilitySummaryCard(
                onRedesignClick = { showRedesignWiki = !showRedesignWiki },
                showRedesign = showRedesignWiki
            )
        }

        if (showRedesignWiki) {
            item {
                RedesignWikiCard()
            }
        }

        item {
            Text(
                text = "LOW-LEVEL DEVICE REGISTER AUDIT (22-POINTS)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )
        }

        if (diagnosticItems.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Auditing device registries...",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(diagnosticItems) { item ->
            DiagnosticCard(item = item, onTriggerPermission = onTriggerPermission)
        }
        
        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun FeasibilitySummaryCard(onRedesignClick: () -> Unit, showRedesign: Boolean) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Warning",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "FEASIBILITY ANALYSIS REPORT",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "STATUS: TERRESTRIAL TV RECEPTION IMPOSSIBLE",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Commercial Android smartphones lack physical digital tuner chips (ATSC / DVB-T) and high-speed antenna mixers. " +
                        "Moreover, Linux permissions, SELinux enforcement, and closed Qualcomm modem binaries completely seal the hardware baseband.",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRedesignClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (showRedesign) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                    contentColor = if (showRedesign) MaterialTheme.colorScheme.primary else Color.Black
                ),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                Text(
                    text = if (showRedesign) "HIDE REDESIGN BLUEPRINTS" else "VIEW REDESIGN BLUEPRINTS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun RedesignWikiCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "THE RECEPTION BARRIER WALLS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            WikiBullet(
                title = "1. Demodulator Wall",
                text = "Cellular chips process high-speed LTE/5G protocols (QAM/OFDM). They contain zero circuitry to demodulate television broadcasts (8-VSB for ATSC, COFDM for DVB-T)."
            )
            WikiBullet(
                title = "2. Antenna RF Filtering",
                text = "Smartphone transceiver circuitry incorporates sharp bandpass filters. These physical filters prune off TV broadcast spectrums (174-806 MHz) to keep cellular links noiseless."
            )
            WikiBullet(
                title = "3. Sandbox Security Isolation",
                text = "Standard Android apps run in isolated sandboxes ('untrusted_app' domain). SELinux MAC policies block raw access to nodes like /dev/diag or /dev/radio0, regardless of ROOT or DAC permissions."
            )
            WikiBullet(
                title = "4. Signed Modem Microcode",
                text = "Qualcomm Hexagon DSP firmware is cryptographically verified by public/private key arrays. Third-party devs cannot load custom demodulation binaries onto the DSP hardware."
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "REDESIGNED TECHNICAL FEASIBILITY SUITE",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "To bypass these physical constraints, we redesigned the explorer to utilize other actual, active hardware paths that can legally execute RF and EM sensory functions:",
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            WikiBullet(
                title = "A. VLF Jack SDR (Tab 2)",
                text = "Channels the wired earphone jack (acting as an electric dipole antenna) directly into the internal 48kHz audio Analog-to-Digital Converter (ADC). Computes real-time FFT to sample Very Low Frequency electromagnetic fields."
            )
            WikiBullet(
                title = "B. EMI Camera Sensor (Tab 3)",
                text = "Puts camera arrays in high-gain RAW mode. When the lens is physically covered, CMOS silicon well fluctuations act as high-frequency electromagnetic noise and ionizing radiation sensors."
            )
            WikiBullet(
                title = "C. Wi-Fi Microwave Scanner (Tab 4)",
                text = "Maps local active beacons in the 2.4 GHz and 5.0 GHz bands, plotting relative signal strengths (RSSI) in standard decibel channels to analyze RF spectrum density."
            )
        }
    }
}

@Composable
fun WikiBullet(title: String, text: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = title,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = text,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)
        )
    }
}

@Composable
fun DiagnosticCard(item: DiagnosticItem, onTriggerPermission: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(
            1.dp,
            if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.id}. ${item.name}",
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "CAT: ${item.category}",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                StatusPill(status = item.status)
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Divider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = item.description,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "DIAGNOSTIC LOGS / HARDWARE REGISTER VALUES:",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(8.dp)
                            .border(width = 0.5.dp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = item.details,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            lineHeight = 14.sp
                        )
                    }

                    if (item.status == DiagnosticStatus.BLOCKED_BY_SYSTEM && item.name.contains("Permission")) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onTriggerPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                        ) {
                            Text(
                                text = "GRANT SYSTEM PERMISSIONS",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: DiagnosticStatus) {
    val (text, bgColor, textColor) = when (status) {
        DiagnosticStatus.AVAILABLE -> Triple("AVAILABLE", Color(0xFF1B5E20), Color(0xFFB9F6CA))
        DiagnosticStatus.BLOCKED_BY_SYSTEM -> Triple("SYS_BLOCKED", Color(0xFFE65100), Color(0xFFFFD180))
        DiagnosticStatus.BLOCKED_BY_KERNEL -> Triple("KER_BLOCKED", Color(0xFFB71C1C), Color(0xFFFF8A80))
        DiagnosticStatus.BLOCKED_BY_VENDOR -> Triple("HW_BLOCKED", Color(0xFF4A148C), Color(0xFFEA80FC))
        DiagnosticStatus.REQUIRES_ROOT -> Triple("ROOT_REQD", Color(0xFF01579B), Color(0xFF80D8FF))
        DiagnosticStatus.NOT_FOUND -> Triple("NOT_PRESENT", Color(0xFF37474F), Color(0xFFCFD8DC))
        DiagnosticStatus.INFO -> Triple("INFO", Color(0xFF006064), Color(0xFF84FFFF))
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(bgColor)
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = textColor
        )
    }
}

// ==========================================
// VIEW 2: VLF AUDIO JACK SDR SPECTROGRAM
// ==========================================
@Composable
fun VlfSdrView(viewModel: MainViewModel) {
    val spectrum by viewModel.vlfSpectrum.collectAsState()
    val isRunning by viewModel.isVlfRunning.collectAsState()
    val sampleRate by viewModel.vlfSampleRate.collectAsState()

    // Peak frequency calculation
    val peakIndex = remember(spectrum) {
        var maxVal = -120f
        var maxIdx = -1
        // Skip index 0-2 (DC offset noise)
        for (i in 3 until spectrum.size) {
            if (spectrum[i] > maxVal) {
                maxVal = spectrum[i]
                maxIdx = i
            }
        }
        maxIdx
    }

    val peakFrequency = remember(peakIndex, sampleRate) {
        if (peakIndex != -1) {
            (peakIndex * (sampleRate.toDouble() / 1024.0)).toInt()
        } else {
            0
        }
    }

    val peakDb = remember(peakIndex, spectrum) {
        if (peakIndex != -1) {
            spectrum[peakIndex]
        } else {
            -100f
        }
    }

    // Historical scrolling waterfall array
    val waterfallHistory = remember { mutableStateListOf<FloatArray>() }
    
    // Push new spectrum frames to waterfall
    LaunchedEffect(spectrum) {
        if (isRunning) {
            waterfallHistory.add(0, spectrum.clone())
            if (waterfallHistory.size > 25) {
                waterfallHistory.removeLast()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "VERY LOW FREQUENCY (VLF) SDR RECEIVER",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SDR HARDWARE TUNER STATE",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isRunning) "ACTIVE: SAMPLING DIRECT ADC" else "IDLE / STANDBY",
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = if (isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = { viewModel.toggleVlf(48000) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(2.dp),
                            modifier = Modifier
                                .testTag("toggle_vlf_button")
                                .height(32.dp)
                        ) {
                            Text(
                                text = if (isRunning) "STOP SDR" else "START SDR",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Divider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SdrGauge(
                            label = "PEAK SPECTRAL BIN",
                            value = if (isRunning && peakFrequency > 0) "$peakFrequency Hz" else "--- Hz"
                        )
                        SdrGauge(
                            label = "BIN POWER LEVEL",
                            value = if (isRunning && peakFrequency > 0) String.format("%.1f dB", peakDb) else "--- dB"
                        )
                        SdrGauge(
                            label = "BAND CLASS",
                            value = if (isRunning) getBandClassification(peakFrequency) else "STANDBY"
                        )
                    }
                }
            }
        }

        // FFT Line Spectrum Graph
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "LIVE FFT POWER SPECTRUM (0 - ${sampleRate / 2} Hz)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    VlfSpectrumCanvas(spectrum = spectrum, maxFreq = sampleRate / 2)
                }
            }
        }

        // Live waterfall graph
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "TIME-FREQUENCY WATERFALL PLOT (ROLLING)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    VlfWaterfallCanvas(history = waterfallHistory)
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "HOW VLF JACK DIRECT-SAMPLING WORKS:",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Wired headphones act as a crude dipole antenna. Electromagnetic waves in the Very Low Frequency (VLF) range couple onto the earphone wires, inducing microvolt-level voltages. " +
                                "The smartphone's audio ADC (analog-to-digital converter) captures these signals. Bypassing RF downconverters, our real-time software FFT converts this time data into an active electromagnetic spectrum.",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SdrGauge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

fun getBandClassification(freq: Int): String {
    return when {
        freq <= 0 -> "STANDBY"
        freq < 150 -> "AC Mains / EMI"
        freq in 150..3000 -> "ELF / Voice EM"
        freq in 3000..9000 -> "VLF Lightning"
        freq in 9000..15000 -> "Aviation Nav"
        freq in 15000..22000 -> "Submarine Comms"
        else -> "Ultrasonic Snd"
    }
}

@Composable
fun VlfSpectrumCanvas(spectrum: FloatArray, maxFreq: Int) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Draw decibel grid lines
        val dbs = listOf(-10f, -30f, -50f, -70f, -90f)
        for (db in dbs) {
            val y = height * (db / -100f)
            drawLine(
                color = Color.White.copy(alpha = 0.1f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1f
            )
        }

        // Draw frequency guides (ticks)
        val numTicks = 5
        for (i in 0 until numTicks) {
            val x = width * (i.toFloat() / (numTicks - 1))
            drawLine(
                color = Color.White.copy(alpha = 0.1f),
                start = Offset(x, 0f),
                end = Offset(x, height),
                strokeWidth = 1f
            )
        }

        // Draw the spectrum signal path
        if (spectrum.isNotEmpty()) {
            val points = spectrum.size
            val path = Path()
            
            for (i in 0 until points) {
                val db = spectrum[i]
                val normX = i.toFloat() / (points - 1)
                val x = normX * width
                
                // Map -100dB -> bottom, 0dB -> top
                val normY = ((db + 100f) / 100f).coerceIn(0f, 1f)
                val y = height - (normY * height)
                
                if (i == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }

            // Draw glowing gradient line
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF00E676), Color(0xFF00E5FF))
                ),
                style = Stroke(width = 3f)
            )

            // Draw transparent shadow area below line
            val fillPath = Path().apply {
                addPath(path)
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF00E676).copy(alpha = 0.15f),
                        Color.Transparent
                    )
                )
            )
        }
    }
}

@Composable
fun VlfWaterfallCanvas(history: List<FloatArray>) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        if (history.isNotEmpty()) {
            val rows = history.size
            val rowHeight = height / rows

            for (r in 0 until rows) {
                val spectrum = history[r]
                val bins = spectrum.size
                val binWidth = width / bins

                for (b in 0 until bins) {
                    val db = spectrum[b]
                    val color = mapDbToSpectrumColor(db)
                    
                    drawRect(
                        color = color,
                        topLeft = Offset(b * binWidth, r * rowHeight),
                        size = Size(binWidth + 1f, rowHeight + 1f)
                    )
                }
            }
        } else {
            // Draw empty grid
            drawRect(
                color = Color.Black,
                topLeft = Offset(0f, 0f),
                size = Size(width, height)
            )
            drawLine(
                color = Color(0xFF00E676).copy(alpha = 0.3f),
                start = Offset(0f, height / 2),
                end = Offset(width, height / 2),
                strokeWidth = 2f
            )
        }
    }
}

fun mapDbToSpectrumColor(db: Float): Color {
    // Map -100dB..0dB -> 0.0..1.0
    val norm = ((db + 100f) / 100f).coerceIn(0f, 1f)
    return when {
        norm < 0.2f -> Color(0, 0, (norm * 5 * 60).toInt()) // Very dark blue
        norm < 0.5f -> {
            val r = (norm - 0.2f) / 0.3f
            Color(0, (r * 150).toInt(), 120 + (r * 135).toInt()) // Cyan-blue
        }
        norm < 0.8f -> {
            val r = (norm - 0.5f) / 0.3f
            Color((r * 180).toInt(), 220 + (r * 35).toInt(), (100 - r * 100).toInt()) // Green-Yellow
        }
        else -> {
            val r = (norm - 0.8f) / 0.2f
            Color(255, (255 - r * 200).toInt(), 0) // Amber-Red hot spot
        }
    }
}

// ==========================================
// VIEW 3: CAMERA EMI SENSOR SCANNER
// ==========================================
@Composable
fun CameraEmiView(viewModel: MainViewModel) {
    val isSensing by viewModel.isCameraSensing.collectAsState()
    val variance by viewModel.emiVariance.collectAsState()
    val mean by viewModel.emiMean.collectAsState()
    val spikes by viewModel.emiSpikes.collectAsState()
    val status by viewModel.cameraStatus.collectAsState()

    val history = remember { mutableStateListOf<Float>() }

    LaunchedEffect(variance) {
        if (isSensing) {
            history.add(variance)
            if (history.size > 50) {
                history.removeAt(0)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "CAMERA SILICON EMI SENSOR",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SILICON JUNCTION SENSOR STATE",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = status,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = if (isSensing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = { viewModel.toggleCameraSensing() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSensing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(2.dp),
                            modifier = Modifier
                                .testTag("toggle_camera_button")
                                .height(32.dp)
                        ) {
                            Text(
                                text = if (isSensing) "STOP SCAN" else "START SCAN",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Divider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SdrGauge(
                            label = "VARIANCE (RMS DEV)",
                            value = if (isSensing) String.format("%.3f σ", variance) else "0.000 σ"
                        )
                        SdrGauge(
                            label = "DARK MEAN INTENSITY",
                            value = if (isSensing) String.format("%.2f Luma", mean) else "0.00 Luma"
                        )
                        SdrGauge(
                            label = "COSMIC / EMI SPIKES",
                            value = if (isSensing) "$spikes cts" else "0 cts"
                        )
                    }
                }
            }
        }

        // Rolling plot of EMI variance
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "ELECTROMAGNETIC FIELD COUPLING VARIANCE (ROLLING)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    EmiHistoryPlotCanvas(history = history)
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "THE SENSORY PHENOMENON:",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Bypassing standard software post-processing filters, this sensor reads raw frame variance from the CMOS silicon junction. " +
                                "By completely covering the camera lens, light is blocked. Under high amplification (3200+ ISO), the individual pixel sensor wells become highly susceptible to " +
                                "ionizing particles (cosmic rays) and low-frequency high-power RF EMI coupling, showing up as tiny, detectable luma standard deviation variances.",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun EmiHistoryPlotCanvas(history: List<Float>) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Draw horizontal grid lines
        for (i in 1..4) {
            val y = height * (i.toFloat() / 5)
            drawLine(
                color = Color.White.copy(alpha = 0.1f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1f
            )
        }

        if (history.isNotEmpty()) {
            val maxVal = (history.maxOrNull() ?: 1.0f).coerceAtLeast(3.0f)
            val points = history.size
            val path = Path()

            for (i in 0 until points) {
                val value = history[i]
                val normX = i.toFloat() / 49f // 50 items max
                val x = normX * width
                val normY = (value / maxVal).coerceIn(0f, 1f)
                val y = height - (normY * height)

                if (i == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }

            drawPath(
                path = path,
                color = Color(0xFFFFB300),
                style = Stroke(width = 3.5f)
            )

            // Draw live dot at end
            if (points > 0) {
                val lastVal = history.last()
                val lastX = ((points - 1).toFloat() / 49f) * width
                val normLastY = (lastVal / maxVal).coerceIn(0f, 1f)
                val lastY = height - (normLastY * height)
                drawCircle(
                    color = Color(0xFFFF3D00),
                    radius = 6f,
                    center = Offset(lastX, lastY)
                )
            }
        } else {
            // Static line
            drawLine(
                color = Color(0xFFFFB300).copy(alpha = 0.3f),
                start = Offset(0f, height * 0.8f),
                end = Offset(width, height * 0.8f),
                strokeWidth = 2f
            )
        }
    }
}

// ==========================================
// VIEW 4: WI-FI MICROWAVE BEACON SPECTRUM
// ==========================================
@Composable
fun WifiSdrView(viewModel: MainViewModel) {
    val isScanning by viewModel.isWifiScanning.collectAsState()
    val channels by viewModel.wifiChannels.collectAsState()
    val status by viewModel.wifiStatus.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "WI-FI MICROWAVE BEACON SCANNER (2.4 / 5.0 GHz)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "RF CHANNEL DETECTOR STATE",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = status,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = if (isScanning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = { viewModel.toggleWifiScan() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isScanning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(2.dp),
                            modifier = Modifier
                                .testTag("toggle_wifi_button")
                                .height(32.dp)
                        ) {
                            Text(
                                text = if (isScanning) "STOP SCAN" else "START SCAN",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Overlapping parabolic channel occupancy graph
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "RF MICROWAVE CHANNEL MAP (2.4 GHz BAND)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    WifiChannelCanvas(channels = channels.filter { it.band == "2.4 GHz" })
                }
            }
        }

        item {
            Text(
                text = "DETECTED RF MICROWAVE TRANSMITTERS",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
            )
        }

        if (channels.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "No Wi-Fi signals mapped. Start scan to probe the microwave spectrum.",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        items(channels) { channel ->
            WifiSignalRow(channel = channel)
        }
        
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun WifiSignalRow(channel: WifiChannelData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .padding(10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.ssid,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "FREQ: ${channel.frequencyMhz} MHz | CH: ${channel.channel} | BAND: ${channel.band}",
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "${channel.rssiDbm} dBm",
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = when {
                    channel.rssiDbm >= -55 -> MaterialTheme.colorScheme.primary
                    channel.rssiDbm >= -75 -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
fun WifiChannelCanvas(channels: List<WifiChannelData>) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Draw 14 channel baseline marks (channels 1 to 14)
        val channelsCount = 14
        for (i in 1..channelsCount) {
            val normX = i.toFloat() / 15f
            val x = normX * width
            drawLine(
                color = Color.White.copy(alpha = 0.15f),
                start = Offset(x, 0f),
                end = Offset(x, height),
                strokeWidth = 1f
            )
        }

        // Draw overlapping parabolic curves for each detected Wi-Fi node
        for (ap in channels) {
            val ch = ap.channel
            if (ch in 1..14) {
                val centerNormX = ch.toFloat() / 15f
                val centerX = centerNormX * width

                // Map RSSI (-100dBm..-30dBm) to height (0..1)
                val normHeight = ((ap.rssiDbm + 100f) / 70f).coerceIn(0.05f, 1f)
                val curveHeight = normHeight * height

                val path = Path()
                val startX = centerX - (width * 0.12f) // Width of channel spillover
                val endX = centerX + (width * 0.12f)

                path.moveTo(startX, height)
                path.cubicTo(
                    startX + (width * 0.04f), height,
                    centerX - (width * 0.02f), height - curveHeight,
                    centerX, height - curveHeight
                )
                path.cubicTo(
                    centerX + (width * 0.02f), height - curveHeight,
                    endX - (width * 0.04f), height,
                    endX, height
                )

                // Pick color deterministically from SSID
                val colorHash = ap.ssid.hashCode().absoluteValue
                val rColor = Color(
                    red = (colorHash % 120 + 80) / 255f,
                    green = (colorHash % 150 + 105) / 255f,
                    blue = (colorHash % 255) / 255f,
                    alpha = 0.5f
                )

                // Draw curve border
                drawPath(
                    path = path,
                    color = rColor.copy(alpha = 0.9f),
                    style = Stroke(width = 2.5f)
                )

                // Draw filled gradient area
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        colors = listOf(rColor.copy(alpha = 0.25f), Color.Transparent)
                    )
                )
            }
        }

        // Draw bottom baseline
        drawLine(
            color = Color(0xFF00E676).copy(alpha = 0.3f),
            start = Offset(0f, height),
            end = Offset(width, height),
            strokeWidth = 3f
        )
    }
}

// Inline absolute value helper since Kotlin standard library has different package locations sometimes
private val Int.absoluteValue: Int get() = if (this < 0) -this else this
