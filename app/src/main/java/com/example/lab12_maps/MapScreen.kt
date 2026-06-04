package com.example.lab12_maps

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.gms.location.LocationServices
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polygon
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.android.gms.maps.model.BitmapDescriptorFactory

@OptIn(ExperimentalPermissionsApi::class)
@SuppressLint("MissingPermission")
@Composable
fun MapScreen() {
    val miContexto = LocalContext.current

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(miContexto) }

    val locationPermissionState = rememberPermissionState(
        android.Manifest.permission.ACCESS_FINE_LOCATION
    )

    var tipoMapaActual by remember { mutableStateOf(MapType.NORMAL) }
    var menuExpandido by remember { mutableStateOf(false) }

    val ArequipaLocation = LatLng(-16.4040102, -71.559611)
    val cameraPositionState = rememberCameraPositionState {
        position =
            com.google.android.gms.maps.model.CameraPosition.fromLatLngZoom(ArequipaLocation, 12f)
    }

    LaunchedEffect(Unit) {
        cameraPositionState.animate(
            update = CameraUpdateFactory.newLatLngZoom(LatLng(-16.2520984, -71.6836503), 12f),
            durationMs = 3000
        )
    }

    val locations = listOf(
        LatLng(-16.433415, -71.5442652),  // JLByR
        LatLng(-16.4205151, -71.4945209), // Paucarpata
        LatLng(-16.3524187, -71.5675994)  // Zamacola
    )

    val mallAventuraPolygon = listOf(
        LatLng(-16.416805, -71.514751),
        LatLng(-16.417383, -71.512604),
        LatLng(-16.419100, -71.513470),
        LatLng(-16.418460, -71.515320)
    )

    val parqueLambramaniPolygon = listOf(
        LatLng(-16.410183, -71.521876),
        LatLng(-16.410976, -71.522649),
        LatLng(-16.412151, -71.521401),
        LatLng(-16.411130, -71.520465)
    )

    val plazaDeArmasPolygon = listOf(
        LatLng(-16.398866, -71.536961),
        LatLng(-16.398744, -71.536529),
        LatLng(-16.399178, -71.536289),
        LatLng(-16.399299, -71.536721)
    )

    val rutaCentrosComerciales = listOf(
        LatLng(-16.411130, -71.521401),
        LatLng(-16.41000, -71.521000),
        LatLng(-16.417383, -71.513470)
    )

    val rutaCaminataCentro = listOf(
        LatLng(-16.398866, -71.536961),
        LatLng(-16.397000, -71.536500),
        LatLng(-16.395500, -71.535000)
    )

    Box(modifier = Modifier.fillMaxSize()) {

        val propiedadesDelMapa = remember(tipoMapaActual, locationPermissionState.status.isGranted) {
            MapProperties(
                mapType = tipoMapaActual,
                isMyLocationEnabled = locationPermissionState.status.isGranted
            )
        }

        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = propiedadesDelMapa
        ) {
            val customIcon = remember {
                val originalBitmap = BitmapFactory.decodeResource(miContexto.resources, R.drawable.monta_a)
                val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, 120, 120, false)
                BitmapDescriptorFactory.fromBitmap(scaledBitmap)
            }

            Marker(
                state = rememberMarkerState(position = ArequipaLocation),
                icon = customIcon,
                title = "Arequipa, Perú"
            )

            locations.forEach { location ->
                Marker(
                    state = rememberMarkerState(position = location),
                    title = "Ubicación",
                    snippet = "Punto de interés"
                )
            }

            Polygon(
                points = plazaDeArmasPolygon,
                strokeColor = Color.Red,
                fillColor = Color.Blue,
                strokeWidth = 5f
            )
            Polygon(
                points = parqueLambramaniPolygon,
                strokeColor = Color.Red,
                fillColor = Color.Blue,
                strokeWidth = 5f
            )
            Polygon(
                points = mallAventuraPolygon,
                strokeColor = Color.Red,
                fillColor = Color.Blue,
                strokeWidth = 5f
            )

            Polyline(
                points = rutaCentrosComerciales,
                color = Color.Green,
                width = 8f
            )
            Polyline(
                points = rutaCaminataCentro,
                color = Color.Magenta,
                width = 6f
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
        ) {
            Button(
                onClick = { menuExpandido = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0052CC))
            ) {
                Text(text = "Tipo de Mapa", color = Color.White)
            }

            DropdownMenu(
                expanded = menuExpandido,
                onDismissRequest = { menuExpandido = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Normal") },
                    onClick = { tipoMapaActual = MapType.NORMAL; menuExpandido = false }
                )
                DropdownMenuItem(
                    text = { Text("Satélite") },
                    onClick = { tipoMapaActual = MapType.SATELLITE; menuExpandido = false }
                )
                DropdownMenuItem(
                    text = { Text("Híbrido") },
                    onClick = { tipoMapaActual = MapType.HYBRID; menuExpandido = false }
                )
                DropdownMenuItem(
                    text = { Text("Terreno") },
                    onClick = { tipoMapaActual = MapType.TERRAIN; menuExpandido = false }
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
        ) {
            FloatingActionButton(
                containerColor = Color(0xFF00A86B),
                contentColor = Color.White,
                onClick = {
                    if (locationPermissionState.status.isGranted) {
                        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                            if (location != null) {
                                val miUbicacion = LatLng(location.latitude, location.longitude)
                                cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(miUbicacion, 15f))
                            }
                        }
                    } else {
                        locationPermissionState.launchPermissionRequest()
                    }
                }
            ) {
                Text(
                    text = if (locationPermissionState.status.isGranted) "Mi Ubicación" else "Conceder Permiso",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}