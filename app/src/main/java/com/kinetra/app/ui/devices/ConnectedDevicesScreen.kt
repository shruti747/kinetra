package com.kinetra.app.ui.devices

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kinetra.app.ui.components.KinetraFlowingBackground
import com.kinetra.app.ui.theme.*
import com.kinetra.app.wearable.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectedDevicesScreen(
    viewModel: ConnectedDevicesViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val isDark = KinetraTheme.colors.isDark

    val activeDevice by viewModel.activeDevice.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val isPhoneFallback by viewModel.isUsingPhoneFallback.collectAsState()
    val currentHeartRate by viewModel.currentHeartRate.collectAsState()
    val rememberedDevices by viewModel.rememberedDevices.collectAsState()
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val scanErrorMessage by viewModel.scanErrorMessage.collectAsState()
    val huaweiAvailability by viewModel.huaweiAvailability.collectAsState()
    val healthConnectStatus by viewModel.healthConnectStatus.collectAsState()
    val selectedDeviceForDetails by viewModel.selectedDeviceForDetails.collectAsState()

    var showDiscoverySheet by remember { mutableStateOf(false) }
    var showHuaweiSetupDialog by remember { mutableStateOf(false) }

    // Bluetooth permission launcher for Android 12+ (API 31+)
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val scanGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions[Manifest.permission.BLUETOOTH_SCAN] == true
        } else {
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        }
        if (scanGranted) {
            viewModel.startBleScan()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.checkPrerequisites(context)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        KinetraFlowingBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                // Top App Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                                .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = if (isDark) Color.White else KinetraTextBlack,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Connected Devices",
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "KINETRA · WEARABLES & SENSORS",
                                color = KinetraBurgundy,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    // Scan trigger icon
                    IconButton(
                        onClick = {
                            if (!viewModel.hasScanPermission()) {
                                val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_SCAN,
                                        Manifest.permission.BLUETOOTH_CONNECT
                                    )
                                } else {
                                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                                }
                                permissionLauncher.launch(perms)
                            } else {
                                showDiscoverySheet = true
                                viewModel.startBleScan()
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                            .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Scan",
                            tint = if (isScanning) KinetraBurgundy else if (isDark) Color.White else KinetraTextBlack,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Prominent "Connect New Device" Action Button
                Button(
                    onClick = {
                        if (!viewModel.hasScanPermission()) {
                            val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                arrayOf(
                                    Manifest.permission.BLUETOOTH_SCAN,
                                    Manifest.permission.BLUETOOTH_CONNECT
                                )
                            } else {
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                            }
                            permissionLauncher.launch(perms)
                        } else {
                            showDiscoverySheet = true
                            viewModel.startBleScan()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Connect New Device",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 2. Active Sensor / Device Card
                SectionTitle(title = "Active Sensor Telemetry", isDark = isDark)
                ActiveDeviceCard(
                    device = activeDevice,
                    connectionState = connectionState,
                    isPhoneFallback = isPhoneFallback,
                    currentHeartRate = currentHeartRate,
                    isDark = isDark,
                    onManageClick = {
                        activeDevice?.let { viewModel.selectDeviceForDetails(it) }
                    },
                    onDisconnectClick = {
                        viewModel.disconnectActiveDevice()
                    }
                )

                // 3. My Saved / Remembered Devices Section
                SectionTitle(title = "My Devices", isDark = isDark)
                if (rememberedDevices.isEmpty()) {
                    EmptyDevicesCard(isDark = isDark)
                } else {
                    rememberedDevices.forEach { dev ->
                        SavedDeviceItem(
                            device = dev,
                            isActive = activeDevice?.id == dev.id && !isPhoneFallback,
                            isDark = isDark,
                            onConnectClick = {
                                viewModel.connectDevice(context, dev)
                            },
                            onDisconnectClick = {
                                viewModel.disconnectActiveDevice()
                            },
                            onCardClick = {
                                viewModel.selectDeviceForDetails(dev)
                            }
                        )
                    }
                }

                // 4. Huawei Watch GT 4 & Smartwatch Ecosystems
                SectionTitle(title = "Smartwatch Ecosystems", isDark = isDark)
                HuaweiWatchCard(
                    availability = huaweiAvailability,
                    isDark = isDark,
                    onOpenSetup = { showHuaweiSetupDialog = true },
                    onOpenApp = { viewModel.openHuaweiHealth(context) }
                )

                // Additional ecosystem partner cards
                PartnerEcosystemCard(
                    name = "Samsung Galaxy Watch",
                    ecosystem = "Samsung Health Services · Wear OS",
                    statusNote = "Supported via Android Health Connect & Wear OS integration",
                    isDark = isDark
                )
                PartnerEcosystemCard(
                    name = "Garmin Smartwatches",
                    ecosystem = "Garmin Connect IQ · BLE Heart Rate",
                    statusNote = "Connect directly via standard BLE broadcast or Connect IQ",
                    isDark = isDark
                )
                PartnerEcosystemCard(
                    name = "Amazfit Smartwatches",
                    ecosystem = "Zepp OS Open Platform · BLE GATT",
                    statusNote = "Supported via standard BLE heart rate and workout export",
                    isDark = isDark
                )

                // 5. Android Health Connect Integration
                SectionTitle(title = "System Health Sync", isDark = isDark)
                HealthConnectCard(
                    status = healthConnectStatus,
                    isDark = isDark,
                    onOpenSettings = { viewModel.openHealthConnectSettings(context) }
                )

                // 6. Sensor Integrity Notice
                SensorIntegrityNotice(isDark = isDark)

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Modal: BLE Device Discovery Sheet / Dialog
    if (showDiscoverySheet) {
        DeviceDiscoveryDialog(
            isScanning = isScanning,
            discoveredDevices = discoveredDevices,
            errorMessage = scanErrorMessage,
            isBluetoothEnabled = viewModel.isBluetoothEnabled(),
            isDark = isDark,
            onDismiss = {
                viewModel.stopBleScan()
                showDiscoverySheet = false
            },
            onRefresh = { viewModel.startBleScan() },
            onSelectDevice = { discovered ->
                viewModel.connectDiscoveredDevice(context, discovered)
                showDiscoverySheet = false
            },
            onEnableBluetooth = {
                try {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                } catch (_: Exception) { }
            }
        )
    }

    // Modal: Device Information Details
    selectedDeviceForDetails?.let { device ->
        DeviceDetailsDialog(
            device = device,
            isActive = activeDevice?.id == device.id && !isPhoneFallback,
            isDark = isDark,
            onDismiss = { viewModel.selectDeviceForDetails(null) },
            onReconnect = {
                viewModel.connectDevice(context, device)
                viewModel.selectDeviceForDetails(null)
            },
            onDisconnect = {
                viewModel.disconnectActiveDevice()
                viewModel.selectDeviceForDetails(null)
            },
            onForget = {
                viewModel.forgetDevice(device.id)
                viewModel.selectDeviceForDetails(null)
            }
        )
    }

    // Modal: Huawei Watch GT 4 Setup Guide
    if (showHuaweiSetupDialog) {
        HuaweiSetupDialog(
            isDark = isDark,
            isInstalled = huaweiAvailability?.missingRequirements?.none { it.contains("com.huawei.health") } == true,
            onDismiss = { showHuaweiSetupDialog = false },
            onOpenHealth = {
                showHuaweiSetupDialog = false
                viewModel.openHuaweiHealth(context)
            }
        )
    }
}

@Composable
private fun SectionTitle(title: String, isDark: Boolean) {
    Text(
        text = title,
        color = if (isDark) Color.White else KinetraTextBlack,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
}

@Composable
private fun ActiveDeviceCard(
    device: WearableDevice?,
    connectionState: WearableConnectionState,
    isPhoneFallback: Boolean,
    currentHeartRate: Int?,
    isDark: Boolean,
    onManageClick: () -> Unit,
    onDisconnectClick: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF1C1E26) else Color.White
    val cardBorder = if (!isPhoneFallback) KinetraBurgundy.copy(alpha = 0.5f) else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header Row: Device icon, Name & Status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (!isPhoneFallback) KinetraBurgundy.copy(alpha = 0.15f) else (if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getDeviceIcon(device?.type, isPhoneFallback),
                            contentDescription = null,
                            tint = if (!isPhoneFallback) KinetraBurgundy else KinetraTextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = device?.name ?: "Phone Internal Sensors",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isPhoneFallback) "Built-in Hardware Sensors" else (device?.model ?: "Bluetooth LE Device"),
                            color = KinetraTextMuted,
                            fontSize = 12.sp
                        )
                    }
                }

                // Connection Status Badge
                StatusBadge(state = if (isPhoneFallback) WearableConnectionState.CONNECTED else connectionState, isPhoneFallback = isPhoneFallback)
            }

            HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

            // Real-Time Sensor Telemetry Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Heart Rate Telemetry
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Heart Rate",
                        tint = if (currentHeartRate != null) AthleticRed else KinetraTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (currentHeartRate != null) "$currentHeartRate bpm" else "-- bpm",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (currentHeartRate != null) {
                        Text(
                            text = "LIVE",
                            color = AthleticGreen,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(AthleticGreen.copy(alpha = 0.15f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                // Battery Indicator (if available)
                if (device?.batteryLevel != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BatteryChargingFull,
                            contentDescription = "Battery",
                            tint = AthleticGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${device.batteryLevel}%",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Capability tags
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TagChip(label = "Heart Rate", isSupported = device?.capabilities?.hasHeartRate == true, isDark = isDark)
                TagChip(label = "3-Axis Accel", isSupported = device?.capabilities?.hasAccelerometer == true, isDark = isDark)
                TagChip(label = "Gyroscope", isSupported = device?.capabilities?.hasGyroscope == true, isDark = isDark)
                TagChip(label = "GPS", isSupported = device?.capabilities?.hasGps == true, isDark = isDark)
            }

            // Action Buttons Row
            if (!isPhoneFallback) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onManageClick) {
                        Text("Manage Device", color = KinetraBurgundy, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = onDisconnectClick,
                        colors = ButtonDefaults.textButtonColors(contentColor = AthleticRed)
                    ) {
                        Text("Disconnect", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedDeviceItem(
    device: WearableDevice,
    isActive: Boolean,
    isDark: Boolean,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onCardClick: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF1C1E26) else Color.White
    val cardBorder = if (isActive) KinetraBurgundy.copy(alpha = 0.5f) else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
            .clickable { onCardClick() }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isActive) KinetraBurgundy.copy(alpha = 0.15f) else (if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getDeviceIcon(device.type, false),
                        contentDescription = null,
                        tint = if (isActive) KinetraBurgundy else KinetraTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = device.name,
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${device.brand.displayName} · ${formatTimestamp(device.lastSyncTimeMillis)}",
                        color = KinetraTextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isActive) {
                OutlinedButton(
                    onClick = onDisconnectClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticRed),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(AthleticRed.copy(alpha = 0.5f))),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Disconnect", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onConnectClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Connect", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun EmptyDevicesCard(isDark: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(14.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.BluetoothSearching,
                contentDescription = null,
                tint = KinetraTextMuted,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = "No Saved Wearables",
                color = if (isDark) Color.White else KinetraTextBlack,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tap 'Connect New Device' to pair a smartwatch or Bluetooth heart rate sensor.",
                color = KinetraTextMuted,
                fontSize = 12.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun HuaweiWatchCard(
    availability: ProviderAvailability?,
    isDark: Boolean,
    onOpenSetup: () -> Unit,
    onOpenApp: () -> Unit
) {
    val isInstalled = availability?.missingRequirements?.none { it.contains("com.huawei.health") } == true

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KinetraBurgundy.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Watch,
                            contentDescription = "Huawei Watch GT 4",
                            tint = KinetraBurgundy,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Huawei Watch GT 4",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "HarmonyOS · TruSeen 5.5+ PPG",
                            color = KinetraTextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isInstalled) AthleticGreen.copy(alpha = 0.15f) else (if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1)))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isInstalled) "APP INSTALLED" else "SETUP REQUIRED",
                        color = if (isInstalled) AthleticGreen else KinetraBurgundy,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "Huawei Watch GT 4 pairing is mediated through Huawei Health. Sync workout records into KINETRA via Android Health Connect.",
                color = KinetraTextMuted,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSetup,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KinetraBurgundy),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(KinetraBurgundy.copy(alpha = 0.5f)))
                ) {
                    Text("Setup Guide", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onOpenApp,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                ) {
                    Text(if (isInstalled) "Open Health" else "Install Health", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PartnerEcosystemCard(
    name: String,
    ecosystem: String,
    statusNote: String,
    isDark: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(text = ecosystem, color = KinetraBurgundy, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = statusNote, color = KinetraTextMuted, fontSize = 11.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(text = "READY", color = KinetraTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HealthConnectCard(
    status: com.kinetra.app.wearable.healthconnect.HealthConnectStatus?,
    isDark: Boolean,
    onOpenSettings: () -> Unit
) {
    val isReady = status?.isAvailable == true

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.HealthAndSafety,
                        contentDescription = null,
                        tint = if (isReady) AthleticGreen else KinetraBurgundy,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Android Health Connect",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isReady) AthleticGreen.copy(alpha = 0.15f) else (if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1)))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isReady) "AVAILABLE" else "UNAVAILABLE",
                        color = if (isReady) AthleticGreen else KinetraBurgundy,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = status?.statusMessage ?: "Checking Android Health Connect permissions...",
                color = KinetraTextMuted,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Button(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))
            ) {
                Text("Manage Health Connect Permissions", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SensorIntegrityNotice(isDark: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = KinetraBurgundy,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Hardware Telemetry Integrity: KINETRA never fabricates synthetic heart rate readings. When a wearable is disconnected, workout tracking continues with your smartphone's GPS and internal motion sensors.",
                color = KinetraTextMuted,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun StatusBadge(state: WearableConnectionState, isPhoneFallback: Boolean) {
    val (bgColor, textColor, label) = when {
        isPhoneFallback -> Triple(AccentTintSurface, KinetraBurgundy, "PHONE FALLBACK")
        state == WearableConnectionState.CONNECTED -> Triple(AthleticGreen.copy(alpha = 0.15f), AthleticGreen, "CONNECTED")
        state.isInProgress -> Triple(Color(0xFFFF9100).copy(alpha = 0.15f), Color(0xFFFF9100), state.displayName.uppercase())
        else -> Triple(Color(0xFFE53935).copy(alpha = 0.15f), Color(0xFFE53935), state.displayName.uppercase())
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(bgColor)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TagChip(label: String, isSupported: Boolean, isDark: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSupported) KinetraBurgundy.copy(alpha = 0.12f) else (if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1)))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = if (isSupported) KinetraBurgundy else KinetraTextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DeviceDiscoveryDialog(
    isScanning: Boolean,
    discoveredDevices: List<DiscoveredBleDevice>,
    errorMessage: String?,
    isBluetoothEnabled: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onSelectDevice: (DiscoveredBleDevice) -> Unit,
    onEnableBluetooth: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Discover Devices",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isScanning) "Scanning nearby BLE sensors..." else "Scan finished",
                            color = KinetraTextMuted,
                            fontSize = 12.sp
                        )
                    }

                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = KinetraBurgundy,
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Rescan", tint = KinetraBurgundy)
                        }
                    }
                }

                if (!isBluetoothEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFF9100).copy(alpha = 0.15f))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Bluetooth is Turned Off",
                                color = Color(0xFFFF9100),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = onEnableBluetooth,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9100))
                            ) {
                                Text("Turn On Bluetooth", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }

                errorMessage?.let { error ->
                    Text(text = error, color = AthleticRed, fontSize = 12.sp)
                }

                // Discovered Devices List
                if (discoveredDevices.isEmpty() && isScanning) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(color = KinetraBurgundy, strokeWidth = 2.dp)
                            Text(
                                text = "Searching for nearby Bluetooth devices...",
                                color = KinetraTextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else if (discoveredDevices.isEmpty() && !isScanning) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No compatible devices found nearby.\nMake sure your sensor is awake and in pairing mode.",
                            color = KinetraTextMuted,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(discoveredDevices) { dev ->
                            DiscoveredDeviceRow(device = dev, isDark = isDark, onSelect = { onSelectDevice(dev) })
                        }
                    }
                }

                // Close Button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))
                ) {
                    Text("Close", color = if (isDark) Color.White else KinetraTextBlack, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DiscoveredDeviceRow(
    device: DiscoveredBleDevice,
    isDark: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))
            .clickable { onSelect() }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = getDeviceIcon(device.type, false),
                    contentDescription = null,
                    tint = KinetraBurgundy,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = device.name ?: "Unknown Sensor",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${device.type.displayName} · ${device.address}",
                        color = KinetraTextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Button(
                onClick = onSelect,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("Pair", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DeviceDetailsDialog(
    device: WearableDevice,
    isActive: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    onForget: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = device.name, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(text = device.brand.displayName, color = KinetraBurgundy, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    StatusBadge(state = device.connectionState, isPhoneFallback = false)
                }

                HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                // Detail rows
                DetailRow(label = "Hardware Address", value = device.id, isDark = isDark)
                DetailRow(label = "Device Category", value = device.type.displayName, isDark = isDark)
                DetailRow(label = "Connection Conduit", value = device.dataSource.displayName, isDark = isDark)
                DetailRow(label = "Battery Percentage", value = device.batteryLevel?.let { "$it%" } ?: "Not Reported", isDark = isDark)
                DetailRow(label = "Last Synced", value = formatTimestamp(device.lastSyncTimeMillis), isDark = isDark)

                Spacer(modifier = Modifier.height(4.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isActive) {
                        OutlinedButton(
                            onClick = onDisconnect,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticRed)
                        ) {
                            Text("Disconnect", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onReconnect,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                        ) {
                            Text("Reconnect", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = onForget,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
                    ) {
                        Text("Forget Device", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close", color = KinetraTextMuted, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, isDark: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = KinetraTextMuted, fontSize = 12.sp)
        Text(text = value, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun HuaweiSetupDialog(
    isDark: Boolean,
    isInstalled: Boolean,
    onDismiss: () -> Unit,
    onOpenHealth: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Huawei Watch GT 4 Setup",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "To connect your Huawei Watch GT 4 to KINETRA:",
                    color = KinetraTextMuted,
                    fontSize = 13.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepItem(step = "1", text = "Install Huawei Health and pair your Watch GT 4.", isDone = isInstalled, isDark = isDark)
                    StepItem(step = "2", text = "Open Huawei Health Settings → Privacy Management → Data Sharing.", isDone = false, isDark = isDark)
                    StepItem(step = "3", text = "Enable Health Connect synchronization.", isDone = false, isDark = isDark)
                    StepItem(step = "4", text = "Authorize KINETRA in Health Connect to read Heart Rate and Activity.", isDone = false, isDark = isDark)
                }

                Button(
                    onClick = onOpenHealth,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                ) {
                    Text(if (isInstalled) "Open Huawei Health" else "Install Huawei Health", color = Color.White, fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close", color = KinetraTextMuted)
                }
            }
        }
    }
}

@Composable
private fun StepItem(step: String, text: String, isDone: Boolean, isDark: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (isDone) AthleticGreen else KinetraBurgundy),
            contentAlignment = Alignment.Center
        ) {
            Text(text = step, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            text = text,
            color = if (isDark) Color.White else KinetraTextBlack,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}

private fun getDeviceIcon(type: WearableDeviceType?, isPhoneFallback: Boolean): ImageVector {
    if (isPhoneFallback) return Icons.Filled.Smartphone
    return when (type) {
        WearableDeviceType.SMARTWATCH -> Icons.Filled.Watch
        WearableDeviceType.FITNESS_BAND -> Icons.Filled.FitnessCenter
        WearableDeviceType.HEART_RATE_MONITOR -> Icons.Filled.Favorite
        WearableDeviceType.CYCLING_SENSOR -> Icons.AutoMirrored.Filled.DirectionsBike
        WearableDeviceType.PHONE_SENSORS -> Icons.Filled.Smartphone
        else -> Icons.Filled.Bluetooth
    }
}

private fun formatTimestamp(millis: Long?): String {
    millis ?: return "Never connected"
    val diff = System.currentTimeMillis() - millis
    if (diff < 60_000) return "Just now"
    if (diff < 3600_000) return "${diff / 60_000} mins ago"
    if (diff < 86400_000) return "${diff / 3600_000} hours ago"
    val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return sdf.format(Date(millis))
}
