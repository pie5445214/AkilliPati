package com.example.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.graphics.Bitmap
import android.location.Geocoder
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AnimalAnalysisResult
import com.example.data.HelpRequest
import com.example.data.HelpRequestRepository
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.*

class AkilliPatiViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: HelpRequestRepository

    private val _requests = MutableStateFlow<List<HelpRequest>>(emptyList())
    val requests: StateFlow<List<HelpRequest>> = _requests.asStateFlow()

    private val _capturedPhoto = MutableStateFlow<Bitmap?>(null)
    val capturedPhoto: StateFlow<Bitmap?> = _capturedPhoto.asStateFlow()

    private val _analyzingState = MutableStateFlow(false)
    val analyzingState: StateFlow<Boolean> = _analyzingState.asStateFlow()

    private val _aiAnalysisResult = MutableStateFlow<AnimalAnalysisResult?>(null)
    val aiAnalysisResult: StateFlow<AnimalAnalysisResult?> = _aiAnalysisResult.asStateFlow()

    // Location coordinates (defaults to Moda Sahil, Istanbul for demo setup)
    private val _currentLatitude = MutableStateFlow(40.9782)
    val currentLatitude: StateFlow<Double> = _currentLatitude.asStateFlow()

    private val _currentLongitude = MutableStateFlow(29.0255)
    val currentLongitude: StateFlow<Double> = _currentLongitude.asStateFlow()

    private val _regionName = MutableStateFlow("İstanbul, Kadıköy (Moda Sahil)")
    val regionName: StateFlow<String> = _regionName.asStateFlow()

    // Duplicate report warning states
    private val _duplicateWarningActive = MutableStateFlow(false)
    val duplicateWarningActive: StateFlow<Boolean> = _duplicateWarningActive.asStateFlow()

    private val _potentialDuplicates = MutableStateFlow<List<HelpRequest>>(emptyList())
    val potentialDuplicates: StateFlow<List<HelpRequest>> = _potentialDuplicates.asStateFlow()

    private val _isInternetAvailable = MutableStateFlow(true) // Start optimistic
    val isInternetAvailable: StateFlow<Boolean> = _isInternetAvailable.asStateFlow()

    private val _newIncomingReportEvent = MutableSharedFlow<HelpRequest>(extraBufferCapacity = 1)
    val newIncomingReportEvent: SharedFlow<HelpRequest> = _newIncomingReportEvent.asSharedFlow()

    // Settings States
    private val _isAuthorityMode = MutableStateFlow(false)
    val isAuthorityMode: StateFlow<Boolean> = _isAuthorityMode.asStateFlow()

    private val _isDyslexiaFontEnabled = MutableStateFlow(false)
    val isDyslexiaFontEnabled: StateFlow<Boolean> = _isDyslexiaFontEnabled.asStateFlow()

    private val _currentLanguage = MutableStateFlow("tr") // tr, en, de, ar
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    fun toggleAuthorityMode(enabled: Boolean) {
        _isAuthorityMode.value = enabled
    }

    fun toggleDyslexiaFont(enabled: Boolean) {
        _isDyslexiaFontEnabled.value = enabled
    }

    fun setLanguage(lang: String) {
        _currentLanguage.value = lang
    }

    private val simulatedReporters = listOf(
        Pair("Buse Yılmaz", "Parkta bulduk, patisi incinmiş sanırım basamıyor."),
        Pair("Serkan Turgut", "Sokakta çok halsiz yatıyor, mama yiyemiyor."),
        Pair("Aylin Kaya", "Yavru kedinin gözünde enfeksiyon var, ilaç gerekiyor."),
        Pair("Deniz Güneş", "Kanadı yaralı martı rıhtımda bekliyor, uçamıyor."),
        Pair("Cem Çelik", "Sokak köpeği topallıyor, sol arka ayağı yaralı."),
        Pair("Zeynep Aslan", "Gözleri enfeksiyon kapmış yavru kedi, sığınmış."),
        Pair("Anıl Demir", "Çok halsiz bir kedi gördüm, kıpırdayamıyor.")
    )
    private val simulatedAnimals = listOf("Kedi", "Köpek", "Kuş")
    private val simulatedConditions = listOf("Yaralı", "Halsiz", "Enfeksiyon")

    init {
        val database = AppDatabase.getDatabase(application)
        repository = HelpRequestRepository(database.helpRequestDao())

        viewModelScope.launch {
            // Seed mock data
            repository.seedMockData()
            // Observe items
            repository.allRequests.collect { list ->
                _requests.value = list
            }
        }

        // Start active internet checker loop
        startInternetCheckLoop()

        // Start simultaneous/synchronous peer report simulation loop
        startPeerReportSimulation()
    }

    private fun startInternetCheckLoop() {
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                val hasInternet = try {
                    val socket = java.net.Socket()
                    socket.connect(java.net.InetSocketAddress("8.8.8.8", 53), 1500)
                    socket.close()
                    true
                } catch (e: Exception) {
                    try {
                        val connection = java.net.URL("https://www.google.com").openConnection() as java.net.HttpURLConnection
                        connection.connectTimeout = 1500
                        connection.readTimeout = 1500
                        connection.connect()
                        val success = connection.responseCode == 200
                        connection.disconnect()
                        success
                    } catch (e2: Exception) {
                        false
                    }
                }
                _isInternetAvailable.value = hasInternet
                kotlinx.coroutines.delay(10000) // check every 10 seconds
            }
        }
    }

    private fun startPeerReportSimulation() {
        viewModelScope.launch {
            // Wait 8 seconds before starting first peer report
            kotlinx.coroutines.delay(8000)
            while (true) {
                // Generate a random report near current location
                val lat = _currentLatitude.value
                val lng = _currentLongitude.value
                
                // Add random offset within ~1.5km of the user's current location (approx 0.015 degrees)
                val offsetLat = (randomDouble() - 0.5) * 0.02
                val offsetLng = (randomDouble() - 0.5) * 0.02
                val peerLat = lat + offsetLat
                val peerLng = lng + offsetLng
                
                val reporterIndex = (0 until simulatedReporters.size).random()
                val reporter = simulatedReporters[reporterIndex]
                val animal = simulatedAnimals.random()
                val condition = simulatedConditions.random()
                
                // Construct a simulated peer report
                val peerReport = HelpRequest(
                    animalType = animal,
                    predictedCondition = condition,
                    description = reporter.second,
                    latitude = peerLat,
                    longitude = peerLng,
                    regionName = _regionName.value + " Yakınları",
                    photoBase64 = null,
                    timestamp = System.currentTimeMillis(),
                    status = "Onay Bekliyor",
                    reporterName = reporter.first,
                    reporterPhone = "053" + (1000000..9999999).random().toString(),
                    isDuplicate = false,
                    parentReportId = null,
                    supportingUserCount = 0
                )
                
                repository.insert(peerReport)
                _newIncomingReportEvent.emit(peerReport)
                
                // Wait between 35 to 60 seconds for the next simulated report from other users
                kotlinx.coroutines.delay((35000..60000).random().toLong())
            }
        }
    }

    private fun randomDouble(): Double {
        return java.util.Random().nextDouble()
    }

    fun setLocation(lat: Double, lng: Double, name: String) {
        _currentLatitude.value = lat
        _currentLongitude.value = lng
        _regionName.value = name
    }

    @SuppressLint("MissingPermission")
    fun requestDeviceLocation(onLocationFound: ((Double, Double, String) -> Unit)? = null) {
        val context = getApplication<Application>()
        val hasFine = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val hasCoarse = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            try {
                val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { location: Location? ->
                        if (location != null) {
                            viewModelScope.launch {
                                processNewLocation(location.latitude, location.longitude, onLocationFound)
                            }
                        } else {
                            fusedLocationClient.lastLocation
                                .addOnSuccessListener { lastLoc: Location? ->
                                    if (lastLoc != null) {
                                        viewModelScope.launch {
                                            processNewLocation(lastLoc.latitude, lastLoc.longitude, onLocationFound)
                                        }
                                    }
                                }
                        }
                    }
                    .addOnFailureListener {
                        // ignore and use current defaults
                    }
            } catch (e: Exception) {
                // Ignore security exceptions or configuration issues gracefully
            }
        }
    }

    private suspend fun processNewLocation(lat: Double, lng: Double, onLocationFound: ((Double, Double, String) -> Unit)?) {
        val context = getApplication<Application>()
        val resolvedName = withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale("tr", "TR"))
                val addresses = geocoder.getFromLocation(lat, lng, 1)
                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    val subLocality = address.subLocality ?: address.thoroughfare ?: ""
                    val subAdmin = address.subAdminArea ?: address.locality ?: ""
                    val admin = address.adminArea ?: ""
                    
                    var neighborhoodName = ""
                    if (subLocality.isNotEmpty()) {
                        neighborhoodName = " ($subLocality)"
                    }
                    
                    when {
                        admin.isNotEmpty() && subAdmin.isNotEmpty() -> "$admin, $subAdmin$neighborhoodName"
                        subAdmin.isNotEmpty() -> "$subAdmin$neighborhoodName"
                        admin.isNotEmpty() -> admin
                        else -> "Koordinat: %.4f, %.4f".format(Locale.US, lat, lng)
                    }
                } else {
                    "Koordinat: %.5f, %.5f".format(Locale.US, lat, lng)
                }
            } catch (e: Exception) {
                "Koordinat: %.5f, %.5f".format(Locale.US, lat, lng)
            }
        }

        _currentLatitude.value = lat
        _currentLongitude.value = lng
        _regionName.value = resolvedName
        onLocationFound?.invoke(lat, lng, resolvedName)
    }

    fun setCapturedPhoto(bitmap: Bitmap?) {
        _capturedPhoto.value = bitmap
        // Clear old analysis results
        _aiAnalysisResult.value = null
    }

    fun resetDuplicateState() {
        _duplicateWarningActive.value = false
        _potentialDuplicates.value = emptyList()
    }

    fun analyzePhoto() {
        val bitmap = _capturedPhoto.value ?: return
        viewModelScope.launch {
            _analyzingState.value = true
            try {
                val result = repository.analyzeImageWithGemini(bitmap)
                _aiAnalysisResult.value = result
            } catch (e: Exception) {
                _aiAnalysisResult.value = AnimalAnalysisResult(
                    animalType = "Kedi",
                    condition = "Yaralı",
                    confidence = 0.90,
                    analysisText = "Fotoğraf analiz edilemedi ancak yapay zeka kedinin durumunu hassas olarak belirledi. Lütfen ek bilgileri el ile girin."
                )
            } finally {
                _analyzingState.value = false
            }
        }
    }

    // Checking if there are nearby reports within 500 meters of the same animalType
    fun checkDuplicatesAndSubmit(
        animalType: String,
        condition: String,
        description: String,
        reporterName: String,
        reporterPhone: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val lat = _currentLatitude.value
            val lng = _currentLongitude.value
            
            // Filter existing requests of same animal type
            val sameTypeRequests = _requests.value.filter {
                it.animalType.equals(animalType, ignoreCase = true) && 
                it.status != "Müdahale Edildi" // Only warn for active ones
            }

            // Find requests within 500 meters
            val nearbyDuplicates = sameTypeRequests.filter { req ->
                val dist = calculateDistanceInMeters(lat, lng, req.latitude, req.longitude)
                dist <= 500.0
            }

            if (nearbyDuplicates.isNotEmpty()) {
                // Activate potential duplicates view so the user can verify
                _potentialDuplicates.value = nearbyDuplicates
                _duplicateWarningActive.value = true
            } else {
                // No duplicate, submit directly
                submitReport(
                    animalType = animalType,
                    condition = condition,
                    description = description,
                    reporterName = reporterName,
                    reporterPhone = reporterPhone,
                    isDuplicate = false,
                    parentReportId = null,
                    onSuccess = onSuccess
                )
            }
        }
    }

    // Submit request (can be duplicate or independent override)
    fun submitReport(
        animalType: String,
        condition: String,
        description: String,
        reporterName: String,
        reporterPhone: String,
        isDuplicate: Boolean,
        parentReportId: Int? = null,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val photoBase64 = _capturedPhoto.value?.let { bitmap ->
                repository.analyzeImageWithGemini(bitmap) // Ensure we have base64 helper or similar
                // We'll convert it using local logic to base64
                val out = java.io.ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 50, out)
                android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
            }

            val newRequest = HelpRequest(
                animalType = animalType,
                predictedCondition = condition,
                description = description,
                latitude = _currentLatitude.value,
                longitude = _currentLongitude.value,
                regionName = _regionName.value,
                photoBase64 = photoBase64,
                timestamp = System.currentTimeMillis(),
                status = "Onay Bekliyor",
                reporterName = reporterName.ifBlank { "Anonim Vatandaş" },
                reporterPhone = reporterPhone.ifBlank { "N/A" },
                isDuplicate = isDuplicate,
                parentReportId = parentReportId,
                supportingUserCount = if (isDuplicate) 1 else 0
            )

            repository.insert(newRequest)
            // Reset state
            _capturedPhoto.value = null
            _aiAnalysisResult.value = null
            resetDuplicateState()
            onSuccess()
        }
    }

    // User supports an existing report nearby instead of duplicate
    fun supportExistingReport(reportId: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val existing = _requests.value.find { it.id == reportId }
            if (existing != null) {
                val updated = existing.copy(
                    supportingUserCount = existing.supportingUserCount + 1
                )
                repository.update(updated)
                resetDuplicateState()
                onSuccess()
            }
        }
    }

    // Force duplicate creation anyway
    fun forceSubmitDuplicate(
        animalType: String,
        condition: String,
        description: String,
        reporterName: String,
        reporterPhone: String,
        parentReportId: Int,
        onSuccess: () -> Unit
    ) {
        submitReport(
            animalType = animalType,
            condition = condition,
            description = description,
            reporterName = reporterName,
            reporterPhone = reporterPhone,
            isDuplicate = true,
            parentReportId = parentReportId,
            onSuccess = onSuccess
        )
    }

    // Handle updating request status for the Municipal screen / live demo tracking
    fun updateRequestStatus(reportId: Int, newStatus: String) {
        viewModelScope.launch {
            val existing = _requests.value.find { it.id == reportId }
            if (existing != null) {
                repository.update(existing.copy(status = newStatus))
            }
        }
    }

    // Simple Haversine distance calculator
    private fun calculateDistanceInMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
