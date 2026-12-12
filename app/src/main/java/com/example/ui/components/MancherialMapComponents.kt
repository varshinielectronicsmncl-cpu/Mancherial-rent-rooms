package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.model.MANCHERIAL_LOCALITY_COORDS
import com.example.model.isDefaultLocalityCoords
import com.example.ui.theme.LavenderSurfaceVariant
import com.example.ui.theme.PinkDeep
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletPrimary
import com.example.util.buildGeocodeSearchQueries
import com.example.util.forwardGeocodeAddress
import com.example.util.openGoogleMaps
import com.example.util.reverseGeocodeAddress
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import java.util.Locale

private fun hasValidMapsApiKey(): Boolean {
    val key = BuildConfig.MAPS_API_KEY
    return key.isNotBlank() && key != "YOUR_MAPS_API_KEY"
}

@Composable
fun RoomLocationMapCard(
    title: String,
    locality: String,
    address: String = "",
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var resolvedLat by remember(latitude, longitude, locality, address) { mutableDoubleStateOf(latitude) }
    var resolvedLng by remember(latitude, longitude, locality, address) { mutableDoubleStateOf(longitude) }
    var geocodedFromAddress by remember(latitude, longitude, locality, address) { mutableStateOf(false) }
    var pinDetectedAddress by remember(latitude, longitude, locality, address) { mutableStateOf<String?>(null) }

    LaunchedEffect(latitude, longitude, locality, address) {
        var activeLat = latitude
        var activeLng = longitude
        var matchedAddress = false

        if (address.isNotBlank() && isDefaultLocalityCoords(locality, latitude, longitude)) {
            val found = forwardGeocodeAddress(context, address, locality)
            if (found != null) {
                activeLat = found.first
                activeLng = found.second
                resolvedLat = activeLat
                resolvedLng = activeLng
                matchedAddress = true
            }
        }
        geocodedFromAddress = matchedAddress
        pinDetectedAddress = reverseGeocodeAddress(context, activeLat, activeLng)
    }

    val fullSearchQuery = remember(address, locality) {
        buildGeocodeSearchQueries(address, locality).firstOrNull().orEmpty()
    }
    val stillDefaultPin = !geocodedFromAddress && isDefaultLocalityCoords(locality, resolvedLat, resolvedLng)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Place, contentDescription = null, tint = PinkDeep)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Location: $locality",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = String.format(Locale.US, "%.4f, %.4f", resolvedLat, resolvedLng),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (address.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (!pinDetectedAddress.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Map Pin: $pinDetectedAddress",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                if (hasValidMapsApiKey()) {
                    val roomLatLng = LatLng(resolvedLat, resolvedLng)
                    val cameraState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(roomLatLng, 15f)
                    }
                    val markerState = remember { MarkerState(position = roomLatLng) }

                    LaunchedEffect(resolvedLat, resolvedLng) {
                        val updated = LatLng(resolvedLat, resolvedLng)
                        markerState.position = updated
                        cameraState.animate(CameraUpdateFactory.newLatLngZoom(updated, 15f))
                    }

                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraState,
                        uiSettings = MapUiSettings(zoomControlsEnabled = true)
                    ) {
                        Marker(
                            state = markerState,
                            title = title,
                            snippet = address.ifBlank { locality }
                        )
                    }
                } else {
                    MancherialInteractiveCanvasMap(
                        selectedLat = resolvedLat,
                        selectedLng = resolvedLng,
                        interactive = false,
                        onLocationPicked = { _, _ -> }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    openGoogleMaps(
                        context = context,
                        lat = resolvedLat,
                        lng = resolvedLng,
                        label = title,
                        addressQuery = fullSearchQuery,
                        useAddressSearchFirst = stillDefaultPin
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_google_maps_button")
            ) {
                Icon(Icons.Default.Directions, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Navigate in Google Maps")
            }

            if (fullSearchQuery.isNotBlank() && !stillDefaultPin) {
                TextButton(
                    onClick = {
                        openGoogleMaps(
                            context = context,
                            lat = resolvedLat,
                            lng = resolvedLng,
                            label = title,
                            addressQuery = fullSearchQuery,
                            useAddressSearchFirst = true
                        )
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Search Written Address in Google Maps",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun LocationPickerCard(
    latitude: Double,
    longitude: Double,
    locality: String = "",
    addressText: String = "",
    onCoordinatesChanged: (Double, Double) -> Unit,
    onAddressResolved: ((String) -> Unit)? = null,
    onStatusMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fusedClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }

    var isFetchingGps by remember { mutableStateOf(false) }
    var isFindingAddress by remember { mutableStateOf(false) }
    var detectedPinAddress by remember { mutableStateOf<String?>(null) }
    var autoFillAddressOnNextGps by remember { mutableStateOf(false) }

    val hasPermission = {
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }
    var locationPermissionGranted by remember { mutableStateOf(hasPermission()) }

    LaunchedEffect(latitude, longitude) {
        val resolved = reverseGeocodeAddress(context, latitude, longitude)
        detectedPinAddress = resolved
        if (autoFillAddressOnNextGps && !resolved.isNullOrBlank()) {
            autoFillAddressOnNextGps = false
            if (addressText.isBlank() && onAddressResolved != null) {
                onAddressResolved(resolved)
            }
        }
    }

    val applyNewGpsLocation: (Double, Double) -> Unit = { newLat, newLng ->
        isFetchingGps = false
        autoFillAddressOnNextGps = true
        onCoordinatesChanged(newLat, newLng)
        scope.launch {
            val resolved = reverseGeocodeAddress(context, newLat, newLng)
            if (!resolved.isNullOrBlank()) {
                detectedPinAddress = resolved
                if (addressText.isBlank() && onAddressResolved != null) {
                    onAddressResolved(resolved)
                    onStatusMessage("GPS location & address filled: $resolved")
                } else {
                    onStatusMessage("GPS pin updated ($resolved)")
                }
            } else {
                onStatusMessage("Location updated to current GPS position")
            }
        }
    }

    val fetchLocation = {
        isFetchingGps = true
        val cts = CancellationTokenSource()
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { currentLoc ->
                if (currentLoc != null) {
                    applyNewGpsLocation(currentLoc.latitude, currentLoc.longitude)
                } else {
                    fusedClient.lastLocation
                        .addOnSuccessListener { lastLoc ->
                            if (lastLoc != null) {
                                applyNewGpsLocation(lastLoc.latitude, lastLoc.longitude)
                            } else {
                                isFetchingGps = false
                                onStatusMessage("GPS signal unavailable; turn on GPS or tap the map pin")
                            }
                        }
                        .addOnFailureListener {
                            isFetchingGps = false
                            onStatusMessage("Could not fetch GPS; tap on map to set pin")
                        }
                }
            }
            .addOnFailureListener {
                fusedClient.lastLocation
                    .addOnSuccessListener { lastLoc ->
                        if (lastLoc != null) {
                            applyNewGpsLocation(lastLoc.latitude, lastLoc.longitude)
                        } else {
                            isFetchingGps = false
                            onStatusMessage("Could not fetch GPS; tap on map to set pin")
                        }
                    }
                    .addOnFailureListener {
                        isFetchingGps = false
                        onStatusMessage("Could not fetch GPS; tap on map to set pin")
                    }
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationPermissionGranted = granted
        if (granted) {
            fetchLocation()
        } else {
            onStatusMessage("Location permission denied. Tap the map to choose pin manually.")
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LavenderSurfaceVariant.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pin Room Location on Map",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format(Locale.US, "Lat: %.5f, Lng: %.5f", latitude, longitude),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (hasPermission()) {
                            locationPermissionGranted = true
                            fetchLocation()
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isFetchingGps && !isFindingAddress,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("use_gps_button")
                ) {
                    if (isFetchingGps) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isFetchingGps) "Getting..." else "Use GPS",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val query = addressText.ifBlank { locality }
                        if (query.isBlank()) {
                            onStatusMessage("Enter Full Address or choose Locality first")
                            return@OutlinedButton
                        }
                        isFindingAddress = true
                        scope.launch {
                            val coords = forwardGeocodeAddress(context, addressText, locality)
                            isFindingAddress = false
                            if (coords != null) {
                                onCoordinatesChanged(coords.first, coords.second)
                                onStatusMessage("Map pin moved to \"$query\"")
                            } else {
                                onStatusMessage("Could not match exact street; adjust pin by tapping the map")
                            }
                        }
                    },
                    enabled = !isFindingAddress && !isFetchingGps,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("find_address_on_map_button")
                ) {
                    if (isFindingAddress) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.LocationSearching, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isFindingAddress) "Searching..." else "Locate Typed Address on Map",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (!detectedPinAddress.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = "Map Pin Address:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = VioletPrimary
                        )
                        Text(
                            text = detectedPinAddress!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (onAddressResolved != null) {
                            Spacer(Modifier.height(2.dp))
                            TextButton(
                                onClick = {
                                    onAddressResolved(detectedPinAddress!!)
                                    onStatusMessage("Full Address updated from map pin")
                                },
                                modifier = Modifier.align(Alignment.End).testTag("apply_map_address_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Use This Address", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                if (hasValidMapsApiKey()) {
                    val latLng = LatLng(latitude, longitude)
                    val cameraState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(latLng, 15f)
                    }
                    val markerState = remember { MarkerState(position = latLng) }

                    LaunchedEffect(latitude, longitude) {
                        val updated = LatLng(latitude, longitude)
                        markerState.position = updated
                        cameraState.animate(CameraUpdateFactory.newLatLngZoom(updated, 15f))
                    }

                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraState,
                        properties = MapProperties(isMyLocationEnabled = locationPermissionGranted),
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = true,
                            myLocationButtonEnabled = false
                        ),
                        onMapClick = { clicked ->
                            onCoordinatesChanged(clicked.latitude, clicked.longitude)
                        }
                    ) {
                        Marker(
                            state = markerState,
                            title = "Selected Room Pin",
                            snippet = detectedPinAddress ?: locality
                        )
                    }
                } else {
                    MancherialInteractiveCanvasMap(
                        selectedLat = latitude,
                        selectedLng = longitude,
                        interactive = true,
                        onLocationPicked = onCoordinatesChanged
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tap the map, use GPS, or click \"Locate Typed Address\" so users reach the exact location.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MancherialInteractiveCanvasMap(
    selectedLat: Double,
    selectedLng: Double,
    interactive: Boolean,
    onLocationPicked: (Double, Double) -> Unit
) {
    // Expand bounding box around Mancherial district if pin is in nearby towns (e.g. Bellampally, Luxettipet)
    val minLat = minOf(18.855, selectedLat - 0.015)
    val maxLat = maxOf(18.910, selectedLat + 0.015)
    val minLng = minOf(79.375, selectedLng - 0.015)
    val maxLng = maxOf(79.485, selectedLng + 0.015)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEDE9FE))
            .then(
                if (interactive) {
                    Modifier.pointerInput(minLat, maxLat, minLng, maxLng) {
                        detectTapGestures { offset ->
                            val nx = (offset.x / size.width).coerceIn(0f, 1f)
                            val ny = (offset.y / size.height).coerceIn(0f, 1f)
                            val lng = minLng + nx * (maxLng - minLng)
                            val lat = maxLat - ny * (maxLat - minLat)
                            onLocationPicked(lat, lng)
                        }
                    }
                } else Modifier
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Grid lines
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            for (i in 1..4) {
                val x = w * i / 5f
                drawLine(Color(0xFFD8D0F5), Offset(x, 0f), Offset(x, h), strokeWidth = 1.5f, pathEffect = dash)
                val y = h * i / 5f
                drawLine(Color(0xFFD8D0F5), Offset(0f, y), Offset(w, y), strokeWidth = 1.5f, pathEffect = dash)
            }

            // Godavari River southern band
            drawLine(
                color = Color(0xFF60A5FA).copy(alpha = 0.45f),
                start = Offset(0f, h * 0.85f),
                end = Offset(w, h * 0.78f),
                strokeWidth = 22f
            )

            // Main NH-63 / R.P. Road corridor
            drawLine(
                color = Color.White,
                start = Offset(w * 0.1f, h * 0.55f),
                end = Offset(w * 0.92f, h * 0.42f),
                strokeWidth = 10f
            )
            drawLine(
                color = Color.White,
                start = Offset(w * 0.48f, h * 0.1f),
                end = Offset(w * 0.62f, h * 0.9f),
                strokeWidth = 8f
            )

            // Locality dots
            MANCHERIAL_LOCALITY_COORDS.forEach { loc ->
                val lx = (((loc.lng - minLng) / (maxLng - minLng)).toFloat().coerceIn(0.05f, 0.95f)) * w
                val ly = (((maxLat - loc.lat) / (maxLat - minLat)).toFloat().coerceIn(0.08f, 0.92f)) * h
                drawCircle(
                    color = TealAccent.copy(alpha = 0.7f),
                    radius = 7f,
                    center = Offset(lx, ly)
                )
            }

            // Selected pin
            val px = (((selectedLng - minLng) / (maxLng - minLng)).toFloat().coerceIn(0.05f, 0.95f)) * w
            val py = (((maxLat - selectedLat) / (maxLat - minLat)).toFloat().coerceIn(0.08f, 0.92f)) * h
            drawCircle(
                color = PinkDeep.copy(alpha = 0.25f),
                radius = 28f,
                center = Offset(px, py)
            )
            drawCircle(
                color = PinkDeep,
                radius = 12f,
                center = Offset(px, py)
            )
            drawCircle(
                color = Color.White,
                radius = 5f,
                center = Offset(px, py)
            )
        }

        Surface(
            color = Color.White.copy(alpha = 0.88f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = "Mancherial Locality Map",
                style = MaterialTheme.typography.labelSmall,
                color = VioletPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
