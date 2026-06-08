package com.example.lab12_maps

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.TileOverlay
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.google.android.gms.maps.StreetViewPanoramaView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@SuppressLint("MissingPermission")
@Composable
fun MapScreen() {
    val miContexto = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(miContexto) }
    val locationPermissionState = rememberPermissionState(android.Manifest.permission.ACCESS_FINE_LOCATION)

    // Estados de UI y Mapa
    var tipoMapaActual by remember { mutableStateOf(MapType.NORMAL) }
    var traficoActivado by remember { mutableStateOf(false) }
    var mapaCalorActivado by remember { mutableStateOf(false) }
    var modoOscuroActivado by remember { mutableStateOf(false) }

    // Estados de Búsqueda y Selección
    var textoBusqueda by remember { mutableStateOf("") }
    var ubicacionTocada by remember { mutableStateOf<LatLng?>(null) }
    var direccionTocada by remember { mutableStateOf("") }
    var mostrarStreetView by remember { mutableStateOf(false) }

    val geocoder = remember { Geocoder(miContexto, Locale.getDefault()) }

    val arequipaLocation = LatLng(-16.4040102, -71.559611)
    val cameraPositionState = rememberCameraPositionState {
        position = com.google.android.gms.maps.model.CameraPosition.fromLatLngZoom(arequipaLocation, 12f)
    }

    LaunchedEffect(Unit) {
        cameraPositionState.animate(
            update = CameraUpdateFactory.newLatLngZoom(LatLng(-16.2520984, -71.6836503), 12f),
            durationMs = 3000
        )
    }

    // DATOS DEL LABORATORIO (Marcadores restaurados)
    val locations = listOf(
        LatLng(-16.433415, -71.5442652) to "JLByR",
        LatLng(-16.4205151, -71.4945209) to "Paucarpata",
        LatLng(-16.3524187, -71.5675994) to "Zamacola"
    )

    val puntosDeCalor = remember {
        listOf(
            LatLng(-16.3988, -71.5369), LatLng(-16.3989, -71.5368), LatLng(-16.3987, -71.5371),
            LatLng(-16.3992, -71.5365), LatLng(-16.3985, -71.5363), LatLng(-16.3990, -71.5370)
        )
    }

    val plazaDeArmasPolygon = listOf(LatLng(-16.398866, -71.536961), LatLng(-16.398744, -71.536529), LatLng(-16.399178, -71.536289), LatLng(-16.399299, -71.536721))
    val rutaCaminataCentro = listOf(LatLng(-16.398866, -71.536961), LatLng(-16.397000, -71.536500), LatLng(-16.395500, -71.535000))

    val nightStyleJson = """
        [
          { "elementType": "geometry", "stylers": [{ "color": "#242f3e" }] },
          { "elementType": "labels.text.fill", "stylers": [{ "color": "#746855" }] },
          { "elementType": "water", "elementType": "geometry", "stylers": [{ "color": "#17263c" }] }
        ]
    """.trimIndent()

    Box(modifier = Modifier.fillMaxSize()) {
        val propiedadesDelMapa = remember(tipoMapaActual, locationPermissionState.status.isGranted, traficoActivado, modoOscuroActivado) {
            MapProperties(
                mapType = tipoMapaActual,
                isMyLocationEnabled = locationPermissionState.status.isGranted,
                isTrafficEnabled = traficoActivado,
                mapStyleOptions = if (modoOscuroActivado) MapStyleOptions(nightStyleJson) else null
            )
        }

        // CAPA DEL MAPA
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = propiedadesDelMapa,
            // CONTROLES DE ZOOM RESTAURADOS
            uiSettings = MapUiSettings(zoomControlsEnabled = true, compassEnabled = true, mapToolbarEnabled = false),

            // GEOCÓDIGO INVERSO: Tocar cualquier lugar del mapa
            onMapClick = { latLng ->
                ubicacionTocada = latLng
                direccionTocada = "Buscando dirección..."
                coroutineScope.launch(Dispatchers.IO) {
                    try {
                        val direcciones = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
                        if (!direcciones.isNullOrEmpty()) {
                            direccionTocada = direcciones[0].getAddressLine(0) ?: "Dirección sin nombre"
                        } else {
                            direccionTocada = "Coordenada: ${latLng.latitude}, ${latLng.longitude}"
                        }
                    } catch (e: Exception) {
                        direccionTocada = "Ubicación seleccionada"
                    }
                }
            },

            // PLACES API NATIVA: Tocar negocios/parques reales
            onPOIClick = { poi ->
                ubicacionTocada = poi.latLng
                direccionTocada = "🏪 Lugar: ${poi.name}"
                coroutineScope.launch {
                    cameraPositionState.animate(CameraUpdateFactory.newLatLng(poi.latLng))
                }
            }
        ) {
            if (mapaCalorActivado) {
                val provider = remember { HeatmapTileProvider.Builder().data(puntosDeCalor).radius(40).build() }
                TileOverlay(tileProvider = provider)
            }

            // Marcador dinámico (Selección)
            ubicacionTocada?.let { latLng ->
                Marker(state = rememberMarkerState(position = latLng), title = "Selección")
            }

            // Marcadores del Laboratorio restaurados
            locations.forEach { (latLng, nombre) ->
                Marker(state = rememberMarkerState(position = latLng), title = nombre, snippet = "Distrito")
            }

            val customIcon = remember {
                val originalBitmap = BitmapFactory.decodeResource(miContexto.resources, R.drawable.monta_a)
                val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, 120, 120, false)
                BitmapDescriptorFactory.fromBitmap(scaledBitmap)
            }

            Marker(state = rememberMarkerState(position = arequipaLocation), icon = customIcon, title = "Arequipa, Perú")
            Polygon(points = plazaDeArmasPolygon, strokeColor = Color.Red, fillColor = Color.Blue.copy(alpha = 0.3f), strokeWidth = 5f)
            Polyline(points = rutaCaminataCentro, color = Color.Magenta, width = 6f)
        }

        // ==========================================
        // UI SUPERIOR: BUSCADOR DE LUGARES Y FILTROS
        // ==========================================
        Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = 40.dp, start = 16.dp, end = 16.dp)) {

            // BARRA DE BÚSQUEDA (Geocoding / Places)
            OutlinedTextField(
                value = textoBusqueda,
                onValueChange = { textoBusqueda = it },
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)),
                placeholder = { Text("Buscar lugar (Ej: Yanahuara)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        coroutineScope.launch(Dispatchers.IO) {
                            try {
                                val resultados = geocoder.getFromLocationName(textoBusqueda, 1)
                                if (!resultados.isNullOrEmpty()) {
                                    val ubicacion = LatLng(resultados[0].latitude, resultados[0].longitude)
                                    ubicacionTocada = ubicacion
                                    direccionTocada = resultados[0].getAddressLine(0) ?: textoBusqueda
                                    launch(Dispatchers.Main) {
                                        cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(ubicacion, 15f))
                                    }
                                }
                            } catch (e: Exception) { /* Ignorar error de red */ }
                        }
                    }
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // FILTROS TIPO DE MAPA (Los 4 tipos restaurados)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                var menuExpandidoUI by remember { mutableStateOf(false) }
                Box {
                    ElevatedFilterChip(
                        selected = tipoMapaActual != MapType.NORMAL,
                        onClick = { menuExpandidoUI = true },
                        label = { Text("Mapa: ${tipoMapaActual.name}") }
                    )
                    DropdownMenu(expanded = menuExpandidoUI, onDismissRequest = { menuExpandidoUI = false }) {
                        DropdownMenuItem(text = { Text("Normal") }, onClick = { tipoMapaActual = MapType.NORMAL; menuExpandidoUI = false })
                        DropdownMenuItem(text = { Text("Satélite") }, onClick = { tipoMapaActual = MapType.SATELLITE; menuExpandidoUI = false })
                        DropdownMenuItem(text = { Text("Híbrido") }, onClick = { tipoMapaActual = MapType.HYBRID; menuExpandidoUI = false })
                        DropdownMenuItem(text = { Text("Terreno") }, onClick = { tipoMapaActual = MapType.TERRAIN; menuExpandidoUI = false })
                    }
                }
                ElevatedFilterChip(selected = modoOscuroActivado, onClick = { modoOscuroActivado = !modoOscuroActivado }, label = { Text("Oscuro") })
                ElevatedFilterChip(selected = traficoActivado, onClick = { traficoActivado = !traficoActivado }, label = { Text("Tráfico") })
                ElevatedFilterChip(selected = mapaCalorActivado, onClick = { mapaCalorActivado = !mapaCalorActivado }, label = { Text("Calor") })
            }
        }

        // ==========================================
        // UI: BOTÓN MI UBICACIÓN
        // ==========================================
        FloatingActionButton(
            onClick = {
                if (locationPermissionState.status.isGranted) {
                    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                        location?.let {
                            cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 15f))
                        }
                    }
                } else {
                    locationPermissionState.launchPermissionRequest()
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                bottom = if (ubicacionTocada != null) 180.dp else 120.dp,
                end = 16.dp
            ),
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(Icons.Default.LocationOn, contentDescription = "Mi Ubicación")
        }

        // ==========================================
        // UI: PANEL INFERIOR DINÁMICO (Aparece al buscar/tocar)
        // ==========================================
        AnimatedVisibility(
            visible = ubicacionTocada != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(8.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = Color.Red)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = direccionTocada, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { mostrarStreetView = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4))
                        ) {
                            Text("Ver en 360° (Street View)")
                        }
                        OutlinedButton(onClick = { ubicacionTocada = null }) { Text("Cerrar") }
                    }
                }
            }
        }

        // ==========================================
        // DIÁLOGO DE STREET VIEW
        // ==========================================
        if (mostrarStreetView && ubicacionTocada != null) {
            AlertDialog(
                onDismissRequest = { mostrarStreetView = false },
                confirmButton = { Button(onClick = { mostrarStreetView = false }) { Text("Volver") } },
                title = { Text("Google Street View") },
                text = {
                    Box(modifier = Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(8.dp))) {
                        AndroidView(
                            factory = { context ->
                                StreetViewPanoramaView(context).apply {
                                    onCreate(null)
                                    onResume()
                                    getStreetViewPanoramaAsync { panorama ->
                                        panorama.setPosition(ubicacionTocada!!)
                                        panorama.isStreetNamesEnabled = true
                                        panorama.isUserNavigationEnabled = true
                                    }
                                }
                            }
                        )
                    }
                }
            )
        }
    }
}