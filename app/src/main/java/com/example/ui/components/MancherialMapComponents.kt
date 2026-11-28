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
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.ui.theme.LavenderSurfaceVariant
import com.example.ui.theme.PinkDeep
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletPrimary
import com.example.util.openGoogleMaps
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

private fun hasValidMapsApiKey(): Boolean {
    val key = BuildConfig.MAPS_API_KEY
    return key.isNotBlank() && key != "YOUR_MAPS_API_KEY"
}

@Composable
fun RoomLocationMapCard(
    title: String,
    locality: String,
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Place, contentDescription = null, tint = PinkDeep)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Location: $locality",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = String.format(Locale.US, "%.4f, %.4f", latitude, longitude),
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
                    val roomLatLng = LatLng(latitude, longitude)
                    val cameraState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(roomLatLng, 15f)
                    }
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraState,
                        uiSettings = MapUiSettings(zoomControlsEnabled = true)
                    ) {
                        Marker(
                            state = MarkerState(position = roomLatLng),
                            title = title,
                            snippet = locality
                        )
                    }
                } else {
                    MancherialInteractiveCanvasMap(
                        selectedLat = latitude,
                        selectedLng = longitude,
                        interactive = false,
                        onLocationPicked = { _, _ -> }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { openGoogleMaps(context, latitude, longitude, title) },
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
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun LocationPickerCard(
    latitude: Double,
    longitude: Double,
    onCoordinatesChanged: (Double, Double) -> Unit,
    onStatusMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val fusedClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }

    val fetchLocation = {
        fusedClient.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    onCoordinatesChanged(loc.latitude, loc.longitude)
                    onStatusMessage("Location updated to current GPS position")
                } else {
                    onStatusMessage("GPS signal unavailable; tap on map to set pin")
                }
            }
            .addOnFailureListener {
                onStatusMessage("Could not fetch GPS; tap on map to set pin")
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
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
                Column {
                    Text(
                        text = "Pin Room Location on Map",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format(Locale.US, "Lat: %.4f, Lng: %.4f", latitude, longitude),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        val fineGranted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val coarseGranted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (fineGranted || coarseGranted) {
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
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Use GPS", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                if (hasValidMapsApiKey()) {
                    val latLng = LatLng(latitude, longitude)
                    val cameraState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(latLng, 14f)
                    }
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraState,
                        onMapClick = { clicked ->
                            onCoordinatesChanged(clicked.latitude, clicked.longitude)
                        }
                    ) {
                        Marker(
                            state = MarkerState(position = latLng),
                            title = "Selected Room Pin"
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
                text = "Tap anywhere on the Mancherial map to adjust the room pin.",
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
    // Bounding box around Mancherial district town
    val minLat = 18.855
    val maxLat = 18.910
    val minLng = 79.375
    val maxLng = 79.485

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEDE9FE))
            .then(
                if (interactive) {
                    Modifier.pointerInput(Unit) {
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
