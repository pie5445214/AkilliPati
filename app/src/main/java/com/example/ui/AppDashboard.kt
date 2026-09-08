package com.example.ui

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AnimalAnalysisResult
import com.example.data.HelpRequest
import com.example.viewmodel.AkilliPatiViewModel
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MapProperties
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.MapsInitializer
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun AppDashboard(viewModel: AkilliPatiViewModel) {
    val context = LocalContext.current
    val requests by viewModel.requests.collectAsStateWithLifecycle()
    val capturedPhoto by viewModel.capturedPhoto.collectAsStateWithLifecycle()
    val analyzingState by viewModel.analyzingState.collectAsStateWithLifecycle()
    val aiResult by viewModel.aiAnalysisResult.collectAsStateWithLifecycle()
    
    val currentLat by viewModel.currentLatitude.collectAsStateWithLifecycle()
    val currentLng by viewModel.currentLongitude.collectAsStateWithLifecycle()
    val regionName by viewModel.regionName.collectAsStateWithLifecycle()

    val duplicateWarningActive by viewModel.duplicateWarningActive.collectAsStateWithLifecycle()
    val potentialDuplicates by viewModel.potentialDuplicates.collectAsStateWithLifecycle()

    val isAuthorityMode by viewModel.isAuthorityMode.collectAsStateWithLifecycle()
    val isDyslexiaFontEnabled by viewModel.isDyslexiaFontEnabled.collectAsStateWithLifecycle()
    val currentLanguage by viewModel.currentLanguage.collectAsStateWithLifecycle()

    // Location permissions state
    val locationPermissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    // Trigger device location automatically when permission is granted
    LaunchedEffect(locationPermissionsState.allPermissionsGranted) {
        if (locationPermissionsState.allPermissionsGranted) {
            viewModel.requestDeviceLocation { _, _, name ->
                Toast.makeText(context, "📍 Otomatik konum algılandı: $name", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Launch permission request once on startup
    LaunchedEffect(Unit) {
        if (!locationPermissionsState.allPermissionsGranted) {
            locationPermissionsState.launchMultiplePermissionRequest()
        } else {
            viewModel.requestDeviceLocation()
        }
    }

    // UI Tab controller state
    var selectedTab by remember { mutableStateOf(0) }
    
    // Wizard Dialog controller state
    var showWizard by remember { mutableStateOf(false) }

    var activeNotificationReport by remember { mutableStateOf<HelpRequest?>(null) }

    LaunchedEffect(Unit) {
        viewModel.newIncomingReportEvent.collect { report ->
            activeNotificationReport = report
        }
    }

    // Selected simulation region
    var simulationRegionIndex by remember { mutableStateOf(0) }
    val regions = listOf(
        Triple(40.9782, 29.0255, "İstanbul, Kadıköy (Moda Sahil)"),
        Triple(39.9213, 32.8538, "Ankara, Çankaya (Kızılay Meydanı)"),
        Triple(38.4322, 27.1378, "İzmir, Alsancak (Kordonboyu)"),
        Triple(40.9754, 29.0664, "İstanbul, Kadıköy (Göztepe Parkı)")
    )

    // Sync selected location view from region
    LaunchedEffect(simulationRegionIndex) {
        if (!locationPermissionsState.allPermissionsGranted) {
            val reg = regions[simulationRegionIndex]
            viewModel.setLocation(reg.first, reg.second, reg.third)
        }
    }

    // Determine current typography
    val currentTypography = if (isDyslexiaFontEnabled) {
        MaterialTheme.typography.copy(
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Cursive, letterSpacing = 0.5.sp),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Cursive, letterSpacing = 0.5.sp),
            bodySmall = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Cursive, letterSpacing = 0.5.sp),
            titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Cursive, letterSpacing = 0.5.sp),
            titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Cursive, letterSpacing = 0.5.sp),
            titleSmall = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Cursive, letterSpacing = 0.5.sp),
            labelLarge = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Cursive, letterSpacing = 0.5.sp),
            labelMedium = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Cursive, letterSpacing = 0.5.sp),
            labelSmall = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Cursive, letterSpacing = 0.5.sp)
        )
    } else {
        MaterialTheme.typography
    }

    MaterialTheme(typography = currentTypography) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("app_scaffold"),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pets,
                                contentDescription = "Logo icon",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "AkıllıPati",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Sokak Hayvanları Acil Müdahale Portalı",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                },
                actions = {
                    val isInternetAvailable by viewModel.isInternetAvailable.collectAsStateWithLifecycle()
                    Row(
                        modifier = Modifier
                            .background(
                                if (isInternetAvailable) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                RoundedCornerShape(16.dp)
                            )
                            .border(
                                1.dp,
                                if (isInternetAvailable) Color(0xFFC8E6C9) else Color(0xFFFFCDD2),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(
                                    if (isInternetAvailable) Color(0xFF4CAF50) else Color(0xFFF44336),
                                    CircleShape
                                )
                        )
                        Text(
                            text = if (isInternetAvailable) "Çevrimiçi" else "Çevrimdışı",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isInternetAvailable) Color(0xFF2E7D32) else Color(0xFFC62828)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))

                    // Region dropdown select
                    Row(
                        modifier = Modifier
                            .clickable {
                                simulationRegionIndex = (simulationRegionIndex + 1) % regions.size
                                Toast.makeText(context, "Bölge Değiştirildi:\n${regions[simulationRegionIndex].third}", Toast.LENGTH_SHORT).show()
                            }
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Region select",
                            tint = Color.Red,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = regionName.substringBefore(",").trim(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Switch region",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                ),
                modifier = Modifier.shadow(2.dp)
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 6.dp,
                modifier = Modifier.testTag("app_navigation")
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.FlashOn, "Emergency triggers") },
                    label = { Text("Acil Bildirim", fontSize = 12.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = Color.Gray,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.Map, "Interactive smart map") },
                    label = { Text("Akıllı Harita", fontSize = 12.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = Color.Gray,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.History, "Request tracking history") },
                    label = { Text("İhbar Takibi", fontSize = 12.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = Color.Gray,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Filled.Settings, "Settings and Authority Mode") },
                    label = { Text("Ayarlar", fontSize = 12.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = Color.Gray,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        },
        containerColor = Color(0xFFFAFAF7)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Tab contents
            when (selectedTab) {
                0 -> EmergencyHomeTab(
                    requests = requests,
                    currentLat = currentLat,
                    currentLng = currentLng,
                    regionName = regionName,
                    permissionsState = locationPermissionsState,
                    onRefreshLocation = {
                        viewModel.requestDeviceLocation { _, _, name ->
                            Toast.makeText(context, "📍 Konum Güncellendi:\n$name", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onStartReport = { showWizard = true },
                    onRegionClick = { index -> simulationRegionIndex = index },
                    onTriggerVolunteerSupport = { id ->
                        viewModel.supportExistingReport(id) {
                            Toast.makeText(context, "İhbar desteklendi! Öncelik artırıldı.", Toast.LENGTH_LONG).show()
                        }
                    },
                    onOpenMapTab = { selectedTab = 1 }
                )
                1 -> SmartMapTab(
                    requests = requests,
                    currentLat = currentLat,
                    currentLng = currentLng,
                    regionName = regionName,
                    isAuthorityMode = isAuthorityMode,
                    onTriggerVolunteerSupport = { id ->
                        viewModel.supportExistingReport(id) {
                            Toast.makeText(context, "İhbar desteklendi! Öncelik artırıldı.", Toast.LENGTH_LONG).show()
                        }
                    },
                    onUpdateStatus = { id, status ->
                        viewModel.updateRequestStatus(id, status)
                        Toast.makeText(context, "Sistem Durumu Güncellendi: $status", Toast.LENGTH_SHORT).show()
                    }
                )
                2 -> ReportHistoryTab(
                    requests = requests,
                    isAuthorityMode = isAuthorityMode,
                    onTriggerVolunteerSupport = { id ->
                        viewModel.supportExistingReport(id) {
                            Toast.makeText(context, "İhbar desteklendi! Öncelik artırıldı.", Toast.LENGTH_LONG).show()
                        }
                    },
                    onUpdateStatus = { id, status ->
                        viewModel.updateRequestStatus(id, status)
                        Toast.makeText(context, "Durum Güncellendi: $status", Toast.LENGTH_SHORT).show()
                    }
                )
                3 -> SettingsTab(
                    viewModel = viewModel,
                    isAuthorityMode = isAuthorityMode,
                    isDyslexiaFontEnabled = isDyslexiaFontEnabled,
                    currentLanguage = currentLanguage
                )
            }

            // Reporting step wizard Dialog
            if (showWizard) {
                WizardDialog(
                    viewModel = viewModel,
                    regionName = regionName,
                    capturedPhoto = capturedPhoto,
                    analyzingState = analyzingState,
                    aiResult = aiResult,
                    duplicateWarningActive = duplicateWarningActive,
                    potentialDuplicates = potentialDuplicates,
                    onDismiss = {
                        showWizard = false
                        viewModel.resetDuplicateState()
                        viewModel.setCapturedPhoto(null)
                    },
                    onCompleted = {
                        showWizard = false
                        Toast.makeText(context, "🚨 Acil Yardım Talebiniz Ekiplere ve Gönüllülere İletildi!", Toast.LENGTH_LONG).show()
                    }
                )
            }

            // Real-time Peer Notification overlay sliding in at the bottom
            AnimatedVisibility(
                visible = activeNotificationReport != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                activeNotificationReport?.let { report ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), // Slate dark theme overlay
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(12.dp, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Notification alert",
                                        tint = Color(0xFF60A5FA),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "EŞZAMANLI YENİ İHBAR ALINDI",
                                        color = Color(0xFF93C5FD),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                IconButton(
                                    onClick = { activeNotificationReport = null },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Kapat",
                                        tint = Color.LightGray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Text(
                                text = "${report.reporterName} yakınlarda bir ${report.animalType} ihbarı bıraktı!",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "Açıklama: \"${report.description}\"",
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = "Bölge: ${report.regionName}",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { activeNotificationReport = null },
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF94A3B8))
                                ) {
                                    Text("Geç", fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        activeNotificationReport = null
                                        selectedTab = 1
                                        Toast.makeText(context, "Haritaya yönlendirildi. İhbarları inceleyebilirsiniz.", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Map,
                                        contentDescription = "Map icon",
                                        modifier = Modifier.size(14.dp),
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Haritada Göster", fontSize = 12.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

// ======================== GOOGLE MAPS VICINITY CARD (MAIN SCREEN) ========================
@Composable
fun VicinityGoogleMapsCard(
    requests: List<HelpRequest>,
    currentLat: Double,
    currentLng: Double,
    regionName: String,
    hasFineLocation: Boolean,
    onTriggerVolunteerSupport: (Int) -> Unit,
    onOpenFullMap: () -> Unit
) {
    val context = LocalContext.current
    var selectedReqOnMap by remember { mutableStateOf<HelpRequest?>(null) }
    // 0: Google Haritalar, 1: Canlı Harita (OSM)
    var activeMapEngine by remember { mutableStateOf(1) }

    // Explicitly initialize Google Maps SDK
    LaunchedEffect(Unit) {
        try {
            MapsInitializer.initialize(context, MapsInitializer.Renderer.LATEST, null)
        } catch (e: Exception) {
            try {
                MapsInitializer.initialize(context)
            } catch (ignored: Exception) {}
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(currentLat, currentLng), 14f)
    }

    LaunchedEffect(currentLat, currentLng) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(currentLat, currentLng), 14f)
    }

    // Sort requests by proximity to user
    val sortedRequests = remember(requests, currentLat, currentLng) {
        requests.sortedBy { calculateDistanceInMeters(currentLat, currentLng, it.latitude, it.longitude) }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .testTag("main_screen_google_maps_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with title and engine switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Vicinity Emergency Map",
                            tint = Color.Red,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Çevremdeki Acil İhbarlar",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        Text(
                            text = "Google Haritalar ile ${sortedRequests.size} acil vaka gösteriliyor",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }

                // Map engine toggle pill
                Row(
                    modifier = Modifier
                        .background(Color(0xFFF1F5F9), RoundedCornerShape(20.dp))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (activeMapEngine == 0) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { activeMapEngine = 0 }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Google",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeMapEngine == 0) Color.White else Color.Gray
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (activeMapEngine == 1) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { activeMapEngine = 1 }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Canlı",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeMapEngine == 1) Color.White else Color.Gray
                        )
                    }
                }
            }

            // Map Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
            ) {
                if (activeMapEngine == 0) {
                    // Google Maps instance on the main screen
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        properties = MapProperties(
                            isMyLocationEnabled = hasFineLocation
                        ),
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = false,
                            myLocationButtonEnabled = false
                        )
                    ) {
                        sortedRequests.forEach { req ->
                            val distMeters = calculateDistanceInMeters(currentLat, currentLng, req.latitude, req.longitude)
                            val distText = if (distMeters < 1000) "${distMeters.toInt()}m" else String.format(Locale.getDefault(), "%.1f km", distMeters / 1000.0)
                            Marker(
                                state = MarkerState(position = LatLng(req.latitude, req.longitude)),
                                title = "${req.animalType} (${req.predictedCondition})",
                                snippet = "$distText uzakta • ${req.description}",
                                onClick = {
                                    selectedReqOnMap = req
                                    false
                                }
                            )
                        }
                    }

                    // Recenter button
                    Box(
                        modifier = Modifier
                            .padding(10.dp)
                            .background(Color.White, CircleShape)
                            .size(38.dp)
                            .shadow(4.dp, CircleShape)
                            .border(1.dp, Color(0xFFE2E8F0), CircleShape)
                            .align(Alignment.TopEnd)
                            .clickable {
                                cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(currentLat, currentLng), 15f)
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "Recenter user location",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(18.dp)
                        )
                    }
                } else {
                    // Leaflet OpenStreetMap live view
                    OpenStreetMapLiveView(
                        requests = requests,
                        currentLat = currentLat,
                        currentLng = currentLng,
                        regionName = regionName,
                        onSelectRequest = { selectedReqOnMap = it },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Full screen overlay button to go to Akıllı Harita tab
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clickable { onOpenFullMap() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Fullscreen, "Full screen", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text("Büyük Harita", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Selected Emergency Info Card
            selectedReqOnMap?.let { req ->
                val distM = calculateDistanceInMeters(currentLat, currentLng, req.latitude, req.longitude)
                val distLabel = if (distM < 1000) "${distM.toInt()} m" else String.format(Locale.getDefault(), "%.1f km", distM / 1000.0)

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val emoji = when {
                                    req.animalType.contains("Kedi", ignoreCase = true) -> "🐱"
                                    req.animalType.contains("Köpek", ignoreCase = true) -> "🐶"
                                    req.animalType.contains("Kuş", ignoreCase = true) -> "🐦"
                                    else -> "🐾"
                                }
                                Text(emoji, fontSize = 20.sp)
                                Text(
                                    text = "${req.animalType} - ${req.predictedCondition}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }
                            IconButton(
                                onClick = { selectedReqOnMap = null },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray, modifier = Modifier.size(16.dp))
                            }
                        }

                        Text(
                            text = req.description,
                            fontSize = 12.sp,
                            color = Color(0xFF334155),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.NearMe, contentDescription = "Distance", tint = Color(0xFF2563EB), modifier = Modifier.size(14.dp))
                                Text("$distLabel uzakta • ${req.regionName}", fontSize = 11.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                            }
                            Button(
                                onClick = { onTriggerVolunteerSupport(req.id) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(28.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.VolunteerActivism, "Support", tint = Color.White, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Destek Ol (+1)", fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Quick Scrollable Vicinity Chips
            Text(
                text = "📍 Yakındaki Bildirimler (Hızlı Odaklan)",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.Gray
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sortedRequests.take(3).forEach { req ->
                    val dist = calculateDistanceInMeters(currentLat, currentLng, req.latitude, req.longitude)
                    val distShort = if (dist < 1000) "${dist.toInt()}m" else String.format(Locale.getDefault(), "%.1fkm", dist / 1000.0)
                    val emoji = when {
                        req.animalType.contains("Kedi", ignoreCase = true) -> "🐱"
                        req.animalType.contains("Köpek", ignoreCase = true) -> "🐶"
                        req.animalType.contains("Kuş", ignoreCase = true) -> "🐦"
                        else -> "🐾"
                    }
                    SuggestionChip(
                        onClick = {
                            selectedReqOnMap = req
                            cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(req.latitude, req.longitude), 16f)
                        },
                        label = { Text("$emoji ${req.animalType} ($distShort)", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = if (selectedReqOnMap?.id == req.id) MaterialTheme.colorScheme.primaryContainer else Color(0xFFF8FAFC)
                        )
                    )
                }
            }
        }
    }
}

// ======================== SUB HOME SCREEN (TAB 0) ========================
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun EmergencyHomeTab(
    requests: List<HelpRequest>,
    currentLat: Double,
    currentLng: Double,
    regionName: String,
    permissionsState: com.google.accompanist.permissions.MultiplePermissionsState,
    onRefreshLocation: () -> Unit,
    onStartReport: () -> Unit,
    onRegionClick: (Int) -> Unit,
    onTriggerVolunteerSupport: (Int) -> Unit,
    onOpenMapTab: () -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Header instructions
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Hayatta Kalma Mücadelelerine Ortak Ol!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Bir dostumuzun acil yardıma (kaza, şiddet, ağır enfeksiyon vb.) ihtiyacı olduğunu gördüğünüzde aşağıdaki butona basıp ihbarda bulunun. Yapay zekamız dostumuzun durumunu saniyeler içinde analiz eder.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        item {
            // Interactive GPS status card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF1F3F5)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Pulsing Green GPS active indicator or amber if not granted
                        val hasGps = permissionsState.allPermissionsGranted
                        Box(contentAlignment = Alignment.Center) {
                            val infiniteTransition = rememberInfiniteTransition(label = "gps_pulse")
                            val gpsScale by infiniteTransition.animateFloat(
                                initialValue = 1.0f,
                                targetValue = 1.6f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1500, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "gps_scale"
                            )
                            val gpsAlpha by infiniteTransition.animateFloat(
                                initialValue = 0.6f,
                                targetValue = 0.0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1500, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "gps_alpha"
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .scale(gpsScale)
                                    .background(
                                        if (hasGps) Color(0xFF2ECC71).copy(alpha = gpsAlpha)
                                        else Color(0xFFF39C12).copy(alpha = gpsAlpha),
                                        CircleShape
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(
                                        if (hasGps) Color(0xFF2ECC71) else Color(0xFFF39C12),
                                        CircleShape
                                    )
                            )
                        }

                        Column {
                            Text(
                                text = if (hasGps) "📍 Otomatik Konum Algılama (GPS)" else "⚠️ Konum İzni Gerekli",
                                fontSize = 11.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (hasGps) regionName else "Simülasyon / Manuel Seçim Yapılıyor",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2C3E50),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Refresh Button / Request Permission Button
                    IconButton(
                        onClick = {
                            if (permissionsState.allPermissionsGranted) {
                                onRefreshLocation()
                            } else {
                                permissionsState.launchMultiplePermissionRequest()
                            }
                        },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (permissionsState.allPermissionsGranted) Icons.Default.Refresh else Icons.Default.LocationOn,
                            contentDescription = "Refresh GPS Location",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            // Google Maps Emergency Vicinity Section on Main Screen
            VicinityGoogleMapsCard(
                requests = requests,
                currentLat = currentLat,
                currentLng = currentLng,
                regionName = regionName,
                hasFineLocation = permissionsState.allPermissionsGranted,
                onTriggerVolunteerSupport = onTriggerVolunteerSupport,
                onOpenFullMap = onOpenMapTab
            )
        }

        item {
            // Central Urgent Full Width Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                // Infinite Pulse Animation
                val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                val scale by infiniteTransition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 1.05f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulse_scale"
                )
                
                Button(
                    onClick = onStartReport,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE74C3C)), // Prominent Urgent Red
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .scale(scale)
                        .shadow(8.dp, RoundedCornerShape(16.dp))
                        .testTag("emergency_button")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pets,
                            contentDescription = "Urgent helper",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "ACİL İHBAR BIRAK",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        item {
            // Stats indicator panel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val totalActive = requests.count { it.status != "Müdahale Edildi" }
                val totalHandled = requests.count { it.status == "Müdahale Edildi" }
                
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE8ECEF))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Warning, "Active notifications", tint = Color(0xFFF39C12), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Aktif Vakalar", fontSize = 12.sp, color = Color.Gray)
                        Text("$totalActive", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2C3E50))
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE8ECEF))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.CheckCircle, "Handled cases", tint = Color(0xFF2ECC71), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Müdahale Edilen", fontSize = 12.sp, color = Color.Gray)
                        Text("$totalHandled", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2C3E50))
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE8ECEF))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.VolunteerActivism, "Active volunteers", tint = Color(0xFFE84393), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Uyanık Gönüllü", fontSize = 12.sp, color = Color.Gray)
                        Text("84", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2C3E50))
                    }
                }
            }
        }

        item {
            // Simulated Test locations
            Text(
                text = "Simülasyon İçin Bölge Seçimi",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                modifier = Modifier.padding(top = 8.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val regionTabs = listOf("Moda (Kedi)", "Kızılay (Köpek)", "Kordon (Martı)", "Yavru Kedi")
                regionTabs.forEachIndexed { idx, label ->
                    AssistChip(
                        onClick = { onRegionClick(idx) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = Color.White)
                    )
                }
            }
        }
    }
}

// ======================== LIVE OPENSTREETMAP COMPOSABLE ========================
@Composable
fun OpenStreetMapLiveView(
    requests: List<HelpRequest>,
    currentLat: Double,
    currentLng: Double,
    regionName: String,
    onSelectRequest: (HelpRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var isMapLoaded by remember { mutableStateOf(false) }

    // Serialize requests to JSON string for Leaflet JS
    val markersJson = remember(requests) {
        val array = org.json.JSONArray()
        requests.forEach { req ->
            val obj = org.json.JSONObject()
            obj.put("id", req.id)
            obj.put("lat", req.latitude)
            obj.put("lng", req.longitude)
            obj.put("animal", req.animalType)
            obj.put("condition", req.predictedCondition)
            obj.put("desc", req.description)
            obj.put("region", req.regionName)
            obj.put("status", req.status)
            obj.put("count", req.supportingUserCount)
            val emoji = when (req.animalType) {
                "Kedi" -> "🐱"
                "Köpek" -> "🐶"
                "Kuş" -> "🐦"
                else -> "🐾"
            }
            obj.put("emoji", emoji)
            val pinClass = when (req.predictedCondition) {
                "Yaralı" -> "pin-urgent"
                "Enfeksiyon" -> "pin-warning"
                else -> "pin-info"
            }
            obj.put("pinClass", pinClass)
            array.put(obj)
        }
        array.toString()
    }

    // When requests or location change and map is ready, update JS dynamically
    LaunchedEffect(markersJson, isMapLoaded) {
        if (isMapLoaded) {
            webViewInstance?.evaluateJavascript("if (typeof renderMarkers === 'function') { renderMarkers($markersJson); }", null)
        }
    }

    LaunchedEffect(currentLat, currentLng, isMapLoaded) {
        if (isMapLoaded) {
            webViewInstance?.evaluateJavascript("if (typeof setMapView === 'function') { setMapView($currentLat, $currentLng, 14); }", null)
        }
    }

    val htmlDocument = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <style>
                html, body, #map {
                    width: 100%;
                    height: 100%;
                    margin: 0;
                    padding: 0;
                    background: #eef2f5;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                }
                .pet-marker {
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    border-radius: 50%;
                    font-size: 17px;
                    border: 2.5px solid #ffffff;
                    box-shadow: 0 4px 10px rgba(0,0,0,0.35);
                    cursor: pointer;
                    user-select: none;
                    transition: transform 0.15s ease;
                }
                .pet-marker:active {
                    transform: scale(1.2);
                }
                .pin-urgent { background: linear-gradient(135deg, #e74c3c, #c0392b); }
                .pin-warning { background: linear-gradient(135deg, #f39c12, #d35400); }
                .pin-info { background: linear-gradient(135deg, #3498db, #2980b9); }
                .user-marker {
                    width: 18px;
                    height: 18px;
                    background: #2ecc71;
                    border-radius: 50%;
                    border: 3px solid #ffffff;
                    box-shadow: 0 0 0 5px rgba(46, 204, 113, 0.4), 0 3px 8px rgba(0,0,0,0.3);
                }
                .leaflet-popup-content-wrapper {
                    border-radius: 12px;
                    box-shadow: 0 4px 16px rgba(0,0,0,0.2);
                }
                .leaflet-popup-content {
                    font-size: 12px;
                    line-height: 1.4;
                    margin: 8px 12px;
                }
            </style>
        </head>
        <body>
            <div id="map"></div>
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <script>
                var map = L.map('map', {
                    zoomControl: true,
                    attributionControl: false
                }).setView([$currentLat, $currentLng], 14);

                L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                    maxZoom: 19
                }).addTo(map);

                var userMarker = null;
                function updateUserPos(lat, lng) {
                    if (userMarker) {
                        userMarker.setLatLng([lat, lng]);
                    } else {
                        var userIcon = L.divIcon({
                            className: 'user-marker',
                            iconSize: [20, 20],
                            iconAnchor: [10, 10]
                        });
                        userMarker = L.marker([lat, lng], { icon: userIcon }).addTo(map);
                    }
                }
                updateUserPos($currentLat, $currentLng);

                var markersLayer = L.layerGroup().addTo(map);

                function renderMarkers(data) {
                    markersLayer.clearLayers();
                    if (!data) return;
                    data.forEach(function(item) {
                        var customIcon = L.divIcon({
                            className: 'pet-marker ' + item.pinClass,
                            html: item.emoji,
                            iconSize: [36, 36],
                            iconAnchor: [18, 18],
                            popupAnchor: [0, -18]
                        });

                        var m = L.marker([item.lat, item.lng], { icon: customIcon });
                        m.bindPopup("<b>" + item.emoji + " " + item.animal + " (" + item.condition + ")</b><br/>" + item.desc + "<br/><small style='color:gray;'>Bölge: " + item.region + "</small>");
                        m.on('click', function() {
                            if (window.AndroidBridge && window.AndroidBridge.onSelectMarker) {
                                window.AndroidBridge.onSelectMarker(item.id);
                            }
                        });
                        markersLayer.addLayer(m);
                    });
                }

                function setMapView(lat, lng, zoom) {
                    map.setView([lat, lng], zoom || 14);
                    updateUserPos(lat, lng);
                }

                if (window.AndroidBridge && window.AndroidBridge.onMapReady) {
                    window.AndroidBridge.onMapReady();
                }
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    // Use software layer rendering to avoid Linux DRM/Mesa rendernode access errors in emulator environments
                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isMapLoaded = true
                            view?.evaluateJavascript("if (typeof renderMarkers === 'function') { renderMarkers($markersJson); }", null)
                        }
                    }
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun onSelectMarker(id: Int) {
                            val req = requests.find { it.id == id }
                            if (req != null) {
                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                    onSelectRequest(req)
                                }
                            }
                        }

                        @JavascriptInterface
                        fun onMapReady() {
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                isMapLoaded = true
                                evaluateJavascript("if (typeof renderMarkers === 'function') { renderMarkers($markersJson); }", null)
                            }
                        }
                    }, "AndroidBridge")

                    loadDataWithBaseURL("https://unpkg.com", htmlDocument, "text/html", "UTF-8", null)
                    webViewInstance = this
                }
            },
            onRelease = { webView ->
                try {
                    webView.stopLoading()
                    webView.destroy()
                } catch (ignored: Exception) {}
            },
            modifier = Modifier.fillMaxSize()
        )

        // Reset / Locate Button
        Box(
            modifier = Modifier
                .padding(12.dp)
                .background(Color.White, CircleShape)
                .size(42.dp)
                .shadow(4.dp, CircleShape)
                .border(1.dp, Color(0xFFE2E8F0), CircleShape)
                .align(Alignment.TopEnd)
                .clickable {
                    webViewInstance?.evaluateJavascript("setMapView($currentLat, $currentLng, 15);", null)
                }
        ) {
            Icon(
                Icons.Filled.MyLocation,
                "Reset view",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(20.dp)
            )
        }
    }
}

// ======================== SMART MAP SCREEN (TAB 1) ========================
@Composable
fun SmartMapTab(
    requests: List<HelpRequest>,
    currentLat: Double,
    currentLng: Double,
    regionName: String,
    isAuthorityMode: Boolean,
    onTriggerVolunteerSupport: (Int) -> Unit,
    onUpdateStatus: (Int, String) -> Unit
) {
    var selectedReqOnMap by remember { mutableStateOf<HelpRequest?>(null) }
    val context = LocalContext.current

    // Map Engine Mode: 0 = Canlı Harita (OSM), 1 = Google Haritalar, 2 = Şematik Çizim
    // Defaults to 0 (Canlı Harita / OpenStreetMap) to ensure reliable internet-based map display with zero authorization failure
    var selectedMapEngine by remember { mutableStateOf(0) }
    var showConfigHelpOverlay by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Map Info block with quick instruction toggle
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, Color(0xFFE8ECEF))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Map instructions",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Canlı İhbar ve Kurtarma Haritası",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2C3E50)
                    )
                    Text(
                        text = "Yakındaki tüm hayvan ihbarları eşzamanlı olarak haritada gösterilir. Simgelere dokunarak yardım sağlayabilirsiniz.",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        lineHeight = 15.sp
                    )
                }
                IconButton(
                    onClick = { showConfigHelpOverlay = !showConfigHelpOverlay },
                    modifier = Modifier
                        .background(Color(0xFFEBF5FB), CircleShape)
                        .size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Toggle API Key Info",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 3-way Map Engine Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF1F3F5), RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Option 0: Canlı Harita (OSM)
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selectedMapEngine == 0) Color.White else Color.Transparent)
                    .clickable { selectedMapEngine = 0 }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🗺️ Canlı Harita",
                    fontSize = 11.sp,
                    fontWeight = if (selectedMapEngine == 0) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedMapEngine == 0) MaterialTheme.colorScheme.primary else Color.Gray
                )
            }

            // Option 1: Google Haritalar
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selectedMapEngine == 1) Color.White else Color.Transparent)
                    .clickable { selectedMapEngine = 1 }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🌐 Google",
                    fontSize = 11.sp,
                    fontWeight = if (selectedMapEngine == 1) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedMapEngine == 1) MaterialTheme.colorScheme.primary else Color.Gray
                )
            }

            // Option 2: Şematik Çizim
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selectedMapEngine == 2) Color.White else Color.Transparent)
                    .clickable { selectedMapEngine = 2 }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🎨 Şematik",
                    fontSize = 11.sp,
                    fontWeight = if (selectedMapEngine == 2) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedMapEngine == 2) MaterialTheme.colorScheme.primary else Color.Gray
                )
            }
        }

        // Main map frame
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .border(2.dp, MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(24.dp))
                .shadow(4.dp, RoundedCornerShape(24.dp))
                .testTag("interactive_map_view")
        ) {
            when (selectedMapEngine) {
                0 -> {
                    // Real Live Interactive OpenStreetMap View via Leaflet
                    OpenStreetMapLiveView(
                        requests = requests,
                        currentLat = currentLat,
                        currentLng = currentLng,
                        regionName = regionName,
                        onSelectRequest = { selectedReqOnMap = it },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                1 -> {
                    // Real Google Map implementation with safe location handling
                    val cameraPositionState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(LatLng(currentLat, currentLng), 14f)
                    }

                    LaunchedEffect(currentLat, currentLng) {
                        cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(currentLat, currentLng), 14f)
                    }

                    val hasFineLocation = remember {
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.ACCESS_FINE_LOCATION
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    }

                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        properties = MapProperties(
                            isMyLocationEnabled = hasFineLocation
                        ),
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = false,
                            myLocationButtonEnabled = false
                        )
                    ) {
                        requests.forEach { req ->
                            Marker(
                                state = MarkerState(position = LatLng(req.latitude, req.longitude)),
                                title = "${req.animalType} (${req.predictedCondition})",
                                snippet = req.description,
                                onClick = {
                                    selectedReqOnMap = req
                                    true
                                }
                            )
                        }
                    }

                    // Locate-me overlay on Google Map
                    Box(
                        modifier = Modifier
                            .padding(12.dp)
                            .background(Color.White, CircleShape)
                            .size(40.dp)
                            .border(1.dp, Color.LightGray, CircleShape)
                            .align(Alignment.TopEnd)
                            .clickable { 
                                cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(currentLat, currentLng), 15f)
                                selectedReqOnMap = null 
                            }
                    ) {
                        Icon(
                            Icons.Filled.MyLocation,
                            "Reset view",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(20.dp)
                        )
                    }

                    // Google Map Auth Notice Banner
                    Card(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .fillMaxWidth(0.85f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xF0FFFFFF)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = "Info",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Harita yüklenmezse 'Canlı Harita' sekmesini kullanabilirsiniz.",
                                fontSize = 10.sp,
                                color = Color.DarkGray,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Canlı Harita",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { selectedMapEngine = 0 }
                            )
                        }
                    }
                }
                else -> {
                    // Colorful, highly interactive Schematic/Simulated Vector Map Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .align(Alignment.Center)
                            .background(Color(0xFFEBF5FB))
                            .pointerInput(requests, currentLat, currentLng) {
                                detectTapGestures { offset ->
                                    var closestReq: HelpRequest? = null
                                    var closestDist = 80.0

                                    requests.forEach { req ->
                                        val dx = (req.longitude - currentLng) * 20000.0
                                        val dy = (req.latitude - currentLat) * -20000.0

                                        val rx = size.width / 2f + dx.toFloat()
                                        val ry = size.height / 2f + dy.toFloat()

                                        val dist = Math.hypot((offset.x - rx).toDouble(), (offset.y - ry).toDouble())
                                        if (dist < closestDist) {
                                            closestDist = dist
                                            closestReq = req
                                        }
                                    }
                                    selectedReqOnMap = closestReq
                                }
                            }
                    ) {
                        drawLine(
                            color = Color.White,
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 36f
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(size.width / 3f, 0f),
                            end = Offset(size.width / 3f, size.height),
                            strokeWidth = 36f
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 2f / 3f, 0f),
                            end = Offset(size.width * 2f / 3f, size.height),
                            strokeWidth = 36f
                        )

                        drawRect(
                            color = Color(0xFFD5F5E3),
                            topLeft = Offset(20f, 20f),
                            size = androidx.compose.ui.geometry.Size(size.width / 3f - 50f, size.height / 2f - 50f)
                        )
                        drawRect(
                            color = Color(0xFFD5F5E3),
                            topLeft = Offset(size.width * 2f / 3f + 30f, size.height / 2f + 30f),
                            size = androidx.compose.ui.geometry.Size(size.width - (size.width * 2f / 3f + 50f), size.height - (size.height / 2f + 50f))
                        )

                        requests.forEach { req ->
                            val dx = (req.longitude - currentLng) * 20000.0
                            val dy = (req.latitude - currentLat) * -20000.0

                            val rx = size.width / 2f + dx.toFloat()
                            val ry = size.height / 2f + dy.toFloat()

                            val pinX = rx.coerceIn(40f, size.width - 40f)
                            val pinY = ry.coerceIn(40f, size.height - 40f)

                            val glowColor = when (req.predictedCondition) {
                                "Yaralı" -> Color(0x66E74C3C)
                                "Enfeksiyon" -> Color(0x66F39C12)
                                else -> Color(0x663498DB)
                            }

                            drawCircle(
                                color = glowColor,
                                radius = 35f + (req.supportingUserCount * 2f).coerceAtMost(30f),
                                center = Offset(pinX, pinY)
                            )

                            val solidColor = when (req.predictedCondition) {
                                "Yaralı" -> Color(0xFFE74C3C)
                                "Enfeksiyon" -> Color(0xFFF39C12)
                                else -> Color(0xFF3498DB)
                            }

                            drawCircle(
                                color = solidColor,
                                radius = 16f,
                                center = Offset(pinX, pinY)
                            )

                            drawCircle(
                                color = Color.White,
                                radius = 6f,
                                center = Offset(pinX, pinY)
                            )
                        }

                        drawCircle(
                            color = Color(0xFF2ECC71),
                            radius = 12f,
                            center = Offset(size.width / 2f, size.height / 2f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .padding(12.dp)
                            .background(Color.White, CircleShape)
                            .size(40.dp)
                            .border(1.dp, Color.LightGray, CircleShape)
                            .align(Alignment.TopEnd)
                            .clickable { selectedReqOnMap = null }
                    ) {
                        Icon(
                            Icons.Filled.MyLocation,
                            "Reset view",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(20.dp)
                        )
                    }
                }
            }

            // High-visibility status badge overlay at the bottom center
            Box(
                modifier = Modifier
                    .padding(12.dp)
                    .background(Color(0xE62F3640), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .align(Alignment.BottomCenter)
            ) {
                Text(
                    text = "📍 $regionName • ${requests.size} Eşzamanlı İhbar",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Instructional API key and Map Setup configuration dialog overlay
            if (showConfigHelpOverlay) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(12.dp)
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Config Status",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Harita ve Yetkilendirme Ayarları",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                            }
                            IconButton(
                                onClick = { showConfigHelpOverlay = false },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss info",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = "Uygulamada harita gösterimi için 'Canlı Harita (OpenStreetMap)' varsayılan olarak açıktır ve API yetkilendirme hatası vermeden dünya genelindeki tüm sokak ve binaları gösterir.",
                            fontSize = 11.sp,
                            color = Color(0xFF334155),
                            lineHeight = 15.sp
                        )

                        Text(
                            text = "Google Haritalar'ı kullanmak isterseniz, Google Cloud Console üzerinde bu projeye ait şu bilgileri tanımlamalısınız:",
                            fontSize = 11.sp,
                            color = Color(0xFF334155),
                            lineHeight = 15.sp
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White, RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Paket Adı: com.aistudio.akillipati.mrcqsk",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "SHA-1: EA:BC:9A:49:AD:DD:4D:BF:8B:7E:88:53:61:46:1F:7C:8E:F1:6E:45",
                                fontSize = 10.sp,
                                color = Color(0xFF475569)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText(
                                        "Google Maps Info",
                                        "Package: com.aistudio.akillipati.mrcqsk\nSHA-1: EA:BC:9A:49:AD:DD:4D:BF:8B:7E:88:53:61:46:1F:7C:8E:F1:6E:45"
                                    )
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Paket adı ve SHA-1 panoya kopyalandı!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(14.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bilgileri Kopyala", fontSize = 11.sp, color = Color.White)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    selectedMapEngine = 0
                                    showConfigHelpOverlay = false
                                }
                            ) {
                                Text("🗺️ Canlı Haritayı Kullan (Önerilen)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Active highlighted map card
        AnimatedVisibility(
            visible = selectedReqOnMap != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            selectedReqOnMap?.let { req ->
                HelpRequestMapCard(
                    request = req,
                    isAuthorityMode = isAuthorityMode,
                    onTriggerVolunteerSupport = { onTriggerVolunteerSupport(req.id) },
                    onUpdateStatus = { status -> onUpdateStatus(req.id, status) },
                    onDismiss = { selectedReqOnMap = null }
                )
            }
        }
    }
}

// Map screen item card
@Composable
fun HelpRequestMapCard(
    request: HelpRequest,
    isAuthorityMode: Boolean,
    onTriggerVolunteerSupport: () -> Unit,
    onUpdateStatus: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                        imageVector = if (request.animalType == "Kedi") Icons.Filled.Pets else Icons.Filled.Pets,
                        contentDescription = "Animal item icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${request.animalType} (${request.predictedCondition})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2C3E50)
                    )
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusBadge(status = request.status)
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Filled.Close, "Close card", tint = Color.Gray, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Text(
                text = request.description,
                fontSize = 13.sp,
                color = Color.DarkGray,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "🏠 ${request.regionName}", fontSize = 11.sp, color = Color.Gray)
                    Text(
                        text = "📢 Bildiren: ${request.reporterName}",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Favorite, "Supporting count", tint = Color.Red, modifier = Modifier.size(12.dp))
                    Text(text = "${request.supportingUserCount} Destekçi", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                }
            }

            Divider(color = Color(0xFFF1F3F5), thickness = 1.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Support button (Gönüllü)
                Button(
                    onClick = onTriggerVolunteerSupport,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.VolunteerActivism, "Volunteer support icon", modifier = Modifier.size(16.dp))
                        Text("Destek Ver", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Simulate status update (acting as Municipal responder)
                if (isAuthorityMode) {
                    val context = LocalContext.current
                    OutlinedButton(
                        onClick = {
                            val nextStatus = when (request.status) {
                                "Onay Bekliyor" -> "Ekipler Sevk Edildi"
                                "Ekipler Sevk Edildi" -> "Müdahale Ediliyor"
                                "Müdahale Ediliyor" -> "Tamamlandı"
                                else -> "Onay Bekliyor"
                            }
                            onUpdateStatus(nextStatus)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = when (request.status) {
                                "Onay Bekliyor" -> "Ekip Sevk Et"
                                "Ekipler Sevk Edildi" -> "Müdahale Et"
                                "Müdahale Ediliyor" -> "Tamamla"
                                else -> "Arşive Taşı"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

// ======================== REPORT TRACKING LIST SCREEN (TAB 2) ========================
@Composable
fun ReportHistoryTab(
    requests: List<HelpRequest>,
    isAuthorityMode: Boolean,
    onTriggerVolunteerSupport: (Int) -> Unit,
    onUpdateStatus: (Int, String) -> Unit
) {
    var selectedReportForDetails by remember { mutableStateOf<HelpRequest?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Sistemdeki Tüm Acil Bildirimler",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF2C3E50),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (requests.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Pets,
                        contentDescription = "Empty states icon",
                        tint = Color.LightGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Henüz bildirilmiş canlı vakası bulunamadı.", fontSize = 14.sp, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(requests) { req ->
                    HelpRequestRow(
                        request = req,
                        onClick = { selectedReportForDetails = req },
                        onTriggerVolunteerSupport = { onTriggerVolunteerSupport(req.id) }
                    )
                }
            }
        }
    }

    // AI Analysis detail Dialog popup
    if (selectedReportForDetails != null) {
        AIDetailDialog(
            request = selectedReportForDetails!!,
            isAuthorityMode = isAuthorityMode,
            onDismiss = { selectedReportForDetails = null },
            onUpdateStatus = { status ->
                onUpdateStatus(selectedReportForDetails!!.id, status)
                selectedReportForDetails = selectedReportForDetails!!.copy(status = status)
            }
        )
    }
}

@Composable
fun HelpRequestRow(
    request: HelpRequest,
    onClick: () -> Unit,
    onTriggerVolunteerSupport: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("help_request_row_${request.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFF1F3F5))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Icon layout based on category
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .background(
                        color = when (request.animalType) {
                            "Kedi" -> Color(0xFFFFF1E6)
                            "Köpek" -> Color(0xFFFFE3D8)
                            else -> Color(0xFFE2F0F9)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Pets,
                    contentDescription = "Animal Type Icon",
                    tint = when (request.animalType) {
                        "Kedi" -> Color(0xFFE67E22)
                        "Köpek" -> Color(0xFFD35400)
                        else -> Color(0xFF2980B9)
                    },
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = request.animalType,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2C3E50)
                    )
                    StatusBadge(status = request.status)
                }
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Text(
                    text = request.description,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "📍 ${request.regionName.substringBefore(",")}",
                        fontSize = 11.sp,
                        color = Color.LightGray,
                        fontWeight = FontWeight.Medium
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Filled.Favorite, "Votes icon count", tint = Color.Red, modifier = Modifier.size(10.dp))
                        Text("${request.supportingUserCount} Oy", fontSize = 11.sp, color = Color.Gray)
                    }

                    if (request.isDuplicate) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            color = Color(0xFFF7D070).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "Mükerrer-Farklı",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD35400),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Quick Priority support action button
            IconButton(
                onClick = onTriggerVolunteerSupport,
                modifier = Modifier
                    .size(36.dp)
                    .background(Color(0xFFFAFAF7), CircleShape)
                    .border(1.dp, Color(0xFFE8ECEF), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.FavoriteBorder,
                    contentDescription = "Support and vote",
                    tint = Color.Red,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// Custom status badge template
@Composable
fun StatusBadge(status: String) {
    val (bgColor, textColor) = when (status) {
        "Onay Bekliyor" -> Pair(Color(0xFFFFF9E6), Color(0xFFD35400))
        "Ekipler Yolda" -> Pair(Color(0xFFE2F0F9), Color(0xFF2980B9))
        "Müdahale Edildi" -> Pair(Color(0xFFEAF9EB), Color(0xFF27AE60))
        else -> Pair(Color(0xFFF2F4F4), Color(0xFF7F8C8D))
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = status,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

// ======================== AI ANALYSIS DETAILS DIALOG DIRECT WIDGET ========================
@Composable
fun AIDetailDialog(
    request: HelpRequest,
    isAuthorityMode: Boolean,
    onDismiss: () -> Unit,
    onUpdateStatus: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🔍 Pati AI Teşhisi",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2C3E50)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Close, "Close details", tint = Color.Gray)
                    }
                }

                // AI summary block
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Belirlenen Tür", fontSize = 12.sp, color = Color.Gray)
                            Text(request.animalType, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tahmini Durum", fontSize = 12.sp, color = Color.Gray)
                            Text(request.predictedCondition, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Yapay Zeka Doğruluk", fontSize = 12.sp, color = Color.Gray)
                            Text("%94.2", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF27AE60))
                        }
                    }
                }

                Text(
                    text = "Açıklama & Gözlemler",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray
                )
                Text(
                    text = request.description,
                    fontSize = 13.sp,
                    color = Color.Gray,
                    lineHeight = 18.sp
                )

                // Render customized preview drawing base64 if it has one
                if (request.photoBase64 != null) {
                    // Pre-convert and display Bitmap
                    val bitmap = remember(request.photoBase64) {
                        try {
                            val bytes = android.util.Base64.decode(request.photoBase64, android.util.Base64.DEFAULT)
                            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    bitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "Report snapshot",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, Color.LightGray, RoundedCornerShape(16.dp))
                        )
                    }
                } else {
                    // Generated sample icon visual standard
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .background(Color(0xFFFAFAF7), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Image, "Fallback logo image placeholder", tint = Color.LightGray, modifier = Modifier.size(36.dp))
                            Text("İhbar Fotoğrafı (Sıkıştırılmış Arşiv)", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("📍 Bölge: ${request.regionName}", fontSize = 11.sp, color = Color.Gray)
                    val formattedDate = SimpleDateFormat("HH:mm - dd/MM", Locale.getDefault()).format(Date(request.timestamp))
                    Text("🕒 Saat: $formattedDate", fontSize = 11.sp, color = Color.Gray)
                }

                Divider(color = Color(0xFFF1F3F5), thickness = 1.dp)

                // Responders quick change list (Only for Authorities)
                if (isAuthorityMode) {
                    Text(
                        text = "Belediye ve Gönüllü Sevk İşlemleri",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.DarkGray
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onUpdateStatus("Ekipler Sevk Edildi") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2980B9)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Ekipleri Sevk Et", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { onUpdateStatus("Müdahale Ediliyor") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE67E22)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Müdahale Ediliyor", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Button(
                            onClick = { onUpdateStatus("Tamamlandı") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2ECC71)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Tamamlandı", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ======================== EMERGENCY WIZARD MULTI STEP (CITIZENS) ========================
@Composable
fun WizardDialog(
    viewModel: AkilliPatiViewModel,
    regionName: String,
    capturedPhoto: Bitmap?,
    analyzingState: Boolean,
    aiResult: AnimalAnalysisResult?,
    duplicateWarningActive: Boolean,
    potentialDuplicates: List<HelpRequest>,
    onDismiss: () -> Unit,
    onCompleted: () -> Unit
) {
    var step by remember { mutableStateOf(1) }

    // Forms inputs state
    var selectedAnimalPresetIndex by remember { mutableStateOf(-1) }
    val animalPresets = listOf(
        // animalType, condition, description, label
        Quadruple("Kedi", "Yaralı", "Kaldırım kenarında bacağı yaralanmış acı çeken bir kedi.", "Yaralı Kadıköy Kedisi"),
        Quadruple("Köpek", "Halsiz", "Meydanda güneş altında baygın yatan, su içmeyen bir sokak köpeği.", "Bitkin Kızılay Köpeği"),
        Quadruple("Kuş", "Yaralı", "Kanadı kırık martı uçmaya debeleniyor ama uçamıyor.", "Yaralı Alsancak Martısı"),
        Quadruple("Kedi", "Enfeksiyon", "Gözleri enfeksiyon kapmış akıntılı küçük sokak yavrusu.", "Enfeksiyonlu Park Kedisi")
    )

    // User customized descriptions
    var inputDescription by remember { mutableStateOf("") }
    var inputReporterName by remember { mutableStateOf("") }
    var inputReporterPhone by remember { mutableStateOf("") }
    var anonymousSubmit by remember { mutableStateOf(false) }

    // Auto-fill form from Preset or Gemini
    LaunchedEffect(selectedAnimalPresetIndex) {
        if (selectedAnimalPresetIndex >= 0) {
            val preset = animalPresets[selectedAnimalPresetIndex]
            val generatedBitmap = ResourceHelper.generateAnimalBitmap(preset.first, preset.second)
            viewModel.setCapturedPhoto(generatedBitmap)
            inputDescription = preset.third
        }
    }

    LaunchedEffect(aiResult) {
        aiResult?.let {
            inputDescription = it.analysisText
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Wizard Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Hızlı Acil Bildirim",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2C3E50)
                        )
                        Text(
                            text = "Adım $step / 3 - ${if (duplicateWarningActive) "Mükerrer Bildirim Uyarısı" else "Bilgi Girişi"}",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Close, "Cancel report")
                    }
                }

                // Stage selection content switcher
                if (duplicateWarningActive) {
                    // MÜKERRER BİLDİRİM KONTROL EKRANI (Requirement 4)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = Color(0xFFF7D070).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Error, "Warning alert icon", tint = Color(0xFFD35400))
                                Column {
                                    Text("Mükerrer İhbar Algılandı!", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD35400))
                                    Text("Bu bölgede zaten benzer bir bildirim mevcut.", fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }

                        Text("Mevcut Bildirim Detayı:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                        
                        // List the detected duplicate
                        val parentReport = potentialDuplicates.first()
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAF7)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${parentReport.animalType} (${parentReport.predictedCondition})", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    StatusBadge(status = parentReport.status)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(parentReport.description, fontSize = 11.sp, color = Color.Gray, maxLines = 2)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("📍 Adres: ${parentReport.regionName}", fontSize = 10.sp, color = Color.LightGray)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Double Big accessible buttons for choices
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.supportExistingReport(parentReport.id) {
                                        onCompleted()
                                    }
                                },
                                modifier = Modifier.weight(1.1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Evet, Destekliyorum", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    val finalType = if (selectedAnimalPresetIndex >= 0) animalPresets[selectedAnimalPresetIndex].first else "Kedi"
                                    val finalCond = if (selectedAnimalPresetIndex >= 0) animalPresets[selectedAnimalPresetIndex].second else "Yaralı"
                                    viewModel.forceSubmitDuplicate(
                                        animalType = finalType,
                                        condition = finalCond,
                                        description = inputDescription,
                                        reporterName = inputReporterName,
                                        reporterPhone = inputReporterPhone,
                                        parentReportId = parentReport.id,
                                        onSuccess = onCompleted
                                    )
                                },
                                modifier = Modifier.weight(0.9f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray),
                                border = BorderStroke(1.dp, Color.LightGray)
                            ) {
                                Text("Farklı, Yine de Gönder", fontSize = 10.sp)
                            }
                        }
                    }
                } else {
                    when (step) {
                        1 -> {
                            // PHOTO UPLOAD & PRESET SELECTION FLOW
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "1. Aşama: Canlı Rapor Fotoğrafı",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.DarkGray
                                )
                                Text(
                                    text = "Yapay zekanın dostumuzu analiz etmesi için lütfen bir örnek durum veya canlı fotoğrafını çekin.",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )

                                // Simple mock custom photos selector list (very robust way)
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .border(1.dp, Color(0xFFF1F3F5), RoundedCornerShape(12.dp)),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(6.dp)
                                ) {
                                    items(animalPresets.size) { idx ->
                                        val item = animalPresets[idx]
                                        val isSelected = selectedAnimalPresetIndex == idx
                                        
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                    else Color.White
                                                )
                                                .clickable { selectedAnimalPresetIndex = idx }
                                                .border(
                                                    1.dp,
                                                    if (isSelected) MaterialTheme.colorScheme.primary
                                                    else Color.Transparent,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.PhotoCamera,
                                                contentDescription = "Presets indicators",
                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column {
                                                Text(item.fourth, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                Text("${item.first} - ${item.second}", fontSize = 11.sp, color = Color.Gray)
                                            }
                                        }
                                    }
                                }

                                if (capturedPhoto != null) {
                                    // Row with Analyze button and picture thumbnail
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFFFAFAF7), RoundedCornerShape(12.dp))
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Image(
                                            bitmap = capturedPhoto.asImageBitmap(),
                                            contentDescription = "Selected custom preview",
                                            modifier = Modifier
                                                .size(60.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Sıkıştırılmış Görüntü Girişi", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Text("AI Analizi için hazır durumda", fontSize = 10.sp, color = Color.Gray)
                                        }

                                        Button(
                                            onClick = { viewModel.analyzePhoto() },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            if (analyzingState) {
                                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                                            } else {
                                                Text("Yapay Zekaya Gönder", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { step = 2 },
                                    enabled = capturedPhoto != null,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("İleri (Konum ve Bilgi Girişi)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        2 -> {
                            // AI RESULT PREVIEW AND SUMMARY ENTRY
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "2. Aşama: Teşhis & Açıklama",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.DarkGray
                                )

                                // AI Response info card
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, "AI feedback status", tint = Color(0xFFF1C40F))
                                        Column {
                                            if (aiResult != null) {
                                                Text("Pati AI Teşhisi Başarılı!", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text("Belirlenen Dostumuz: ${aiResult.animalType} (%${(aiResult.confidence * 100).toInt()}) - ${aiResult.condition}", fontSize = 11.sp, color = Color.Gray)
                                            } else {
                                                Text("İsteğe Bağlı AI Teşhisi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text("Durumu yapay zeka olmadan manuel bildirebilirsiniz.", fontSize = 11.sp, color = Color.Gray)
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = inputDescription,
                                    onValueChange = { inputDescription = it },
                                    label = { Text("Durum Gözlemleri / Açıklama") },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    placeholder = { Text("Örn: Sol bacağında kırıktan şüpheleniyoruz...") }
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { step = 1 },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Geri")
                                    }

                                    Button(
                                        onClick = { step = 3 },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("İleri")
                                    }
                                }
                            }
                        }
                        3 -> {
                            // REPORTER CONTACT AND CONFIRMATION
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "3. Aşama: İletişim Bilgileri",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.DarkGray
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = anonymousSubmit,
                                        onCheckedChange = { anonymousSubmit = it }
                                    )
                                    Text("Anonim Olarak Gönder (Kimliğimi Gizle)", fontSize = 13.sp)
                                }

                                if (!anonymousSubmit) {
                                    OutlinedTextField(
                                        value = inputReporterName,
                                        onValueChange = { inputReporterName = it },
                                        label = { Text("Adınız Soyadınız") },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    OutlinedTextField(
                                        value = inputReporterPhone,
                                        onValueChange = { inputReporterPhone = it },
                                        label = { Text("Telefon Numaranız") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { step = 2 },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Geri")
                                    }

                                    Button(
                                        onClick = {
                                            val finalType = if (selectedAnimalPresetIndex >= 0) animalPresets[selectedAnimalPresetIndex].first else "Kedi"
                                            val finalCond = if (selectedAnimalPresetIndex >= 0) animalPresets[selectedAnimalPresetIndex].second else "Yaralı"
                                            
                                            // Check duplicate and potentially report
                                            viewModel.checkDuplicatesAndSubmit(
                                                animalType = finalType,
                                                condition = finalCond,
                                                description = inputDescription,
                                                reporterName = if (anonymousSubmit) "Anonim Vatandaş" else inputReporterName,
                                                reporterPhone = if (anonymousSubmit) "N/A" else inputReporterPhone,
                                                onSuccess = onCompleted
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE74C3C))
                                    ) {
                                        Text("Bildirimi Gönder", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Custom Quadruple dataclass for presets mapping
data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

// Haversine distance calculator for vicinity calculations
fun calculateDistanceInMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371000.0 // Earth radius in meters
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2)
    val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    return r * c
}


// ======================== SETTINGS TAB ========================
@Composable
fun SettingsTab(
    viewModel: AkilliPatiViewModel,
    isAuthorityMode: Boolean,
    isDyslexiaFontEnabled: Boolean,
    currentLanguage: String
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Ayarlar ve Tercihler", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            
            // Authority Mode (Belediye/Saha Ekipleri)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFE8ECEF))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Yetkili Operasyon Modu", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Belediye ve saha kurtarma ekipleri için müdahale güncelleme yetkisi sağlar.", fontSize = 12.sp, color = Color.Gray)
                    }
                    Switch(
                        checked = isAuthorityMode,
                        onCheckedChange = { viewModel.toggleAuthorityMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
        
        item {
            // Accessibility: Dyslexia Font
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFE8ECEF))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Disleksi Dostu Yazı Tipi", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Arayüz metinlerini disleksi hastalarının daha rahat okuyabileceği formata dönüştürür.", fontSize = 12.sp, color = Color.Gray)
                    }
                    Switch(
                        checked = isDyslexiaFontEnabled,
                        onCheckedChange = { viewModel.toggleDyslexiaFont(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
        
        item {
            // Language Selection
            Text("Dil / Language", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val languages = listOf(
                    "tr" to "Türkçe",
                    "en" to "English",
                    "de" to "Deutsch",
                    "ar" to "العربية"
                )
                languages.forEach { (code, name) ->
                    val selected = currentLanguage == code
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setLanguage(code) },
                        label = { Text(name, fontSize = 12.sp) }
                    )
                }
            }
        }
    }
}
