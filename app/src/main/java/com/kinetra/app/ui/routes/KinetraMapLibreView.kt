package com.kinetra.app.ui.routes

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.route.MapStyleConfig
import com.kinetra.app.tracking.route.RouteGeometryParser
import com.kinetra.app.ui.theme.KinetraBurgundy
import com.kinetra.app.ui.theme.KinetraTheme
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.*
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

private const val SRC_ALT_ROUTES = "kinetra-alt-routes-src"
private const val LYR_ALT_ROUTES = "kinetra-alt-routes-lyr"

private const val SRC_PLANNED_ROUTE = "kinetra-planned-route-src"
private const val LYR_PLANNED_ROUTE = "kinetra-planned-route-lyr"

private const val SRC_TRAVELLED_ROUTE = "kinetra-travelled-route-src"
private const val LYR_TRAVELLED_ROUTE = "kinetra-travelled-route-lyr"

private const val SRC_MARKERS = "kinetra-markers-src"
private const val LYR_MARKERS = "kinetra-markers-lyr"

private const val SRC_USER_MARKER = "kinetra-user-marker-src"
private const val LYR_USER_MARKER = "kinetra-user-marker-lyr"
private const val IMG_ATHLETE_STICKMAN = "kinetra-athlete-stickman"

/**
 * Reusable interactive MapLibre Native map supporting:
 * - Planned routes (dashed/solid)
 * - Unselected alternative routes
 * - Actual travelled GPS trail
 * - Interactive tap-to-pick waypoints
 * - Theme-reactive OpenFreeMap vector styles with OSM attribution
 */
@Composable
fun KinetraMapLibreView(
    modifier: Modifier = Modifier,
    plannedPoints: List<GpsPoint> = emptyList(),
    alternativeRoutesPoints: List<List<GpsPoint>> = emptyList(),
    travelledPoints: List<GpsPoint> = emptyList(),
    markers: List<Pair<String, GpsPoint>> = emptyList(),
    centerHint: GpsPoint? = null,
    isPlannedDashed: Boolean = false,
    showZoomControls: Boolean = true,
    onMapTap: ((Double, Double) -> Unit)? = null,
    onLocateClick: (() -> Unit)? = null
) {
    val isDark = KinetraTheme.colors.isDark
    val accentColorArgb = KinetraTheme.colors.accentPrimary.toArgb()
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val isPreview = LocalInspectionMode.current

    if (isPreview) {
        Box(
            modifier = modifier.background(Color(0xFF161820)),
            contentAlignment = Alignment.Center
        ) {
            Text("Interactive MapLibre View", color = Color.White, fontSize = 12.sp)
        }
        return
    }

    remember(context) {
        runCatching { MapLibre.getInstance(context.applicationContext) }
        true
    }

    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf<Style?>(null) }

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val currentOnTap by rememberUpdatedState(onMapTap)

    LaunchedEffect(mapView, isDark) {
        mapView.getMapAsync { map ->
            mapInstance = map
            map.uiSettings.isAttributionEnabled = false // Custom compact KINETRA attribution overlay displayed below
            map.uiSettings.isLogoEnabled = false
            map.uiSettings.isCompassEnabled = true

            val styleUrl = MapStyleConfig.styleForTheme(isDark)
            map.setStyle(Style.Builder().fromUri(styleUrl)) { loadedStyle ->
                ensureMapLayers(loadedStyle, isPlannedDashed, accentColorArgb, density)
                styleReady = loadedStyle
            }

            map.addOnMapClickListener { latLng ->
                currentOnTap?.invoke(latLng.latitude, latLng.longitude)
                currentOnTap != null
            }
        }
    }

    // Update GeoJSON sources, stick-man theme tint, & bounds reactively
    LaunchedEffect(styleReady, plannedPoints, alternativeRoutesPoints, travelledPoints, markers, isPlannedDashed, accentColorArgb) {
        val style = styleReady ?: return@LaunchedEffect
        ensureMapLayers(style, isPlannedDashed, accentColorArgb, density)

        // Alternative routes JSON
        val altFirst = alternativeRoutesPoints.firstOrNull().orEmpty()
        style.getSourceAs<GeoJsonSource>(SRC_ALT_ROUTES)?.setGeoJson(
            if (altFirst.size >= 2) RouteGeometryParser.toGeoJsonLineFeatureCollection(altFirst)
            else RouteGeometryParser.toGeoJsonLineFeatureCollection(emptyList())
        )

        // Primary planned route
        style.getSourceAs<GeoJsonSource>(SRC_PLANNED_ROUTE)?.setGeoJson(
            if (plannedPoints.size >= 2) RouteGeometryParser.toGeoJsonLineFeatureCollection(plannedPoints)
            else RouteGeometryParser.toGeoJsonLineFeatureCollection(emptyList())
        )

        // Actual travelled GPS route
        style.getSourceAs<GeoJsonSource>(SRC_TRAVELLED_ROUTE)?.setGeoJson(
            if (travelledPoints.size >= 2) RouteGeometryParser.toGeoJsonLineFeatureCollection(travelledPoints)
            else RouteGeometryParser.toGeoJsonLineFeatureCollection(emptyList())
        )

        // Split non-user waypoints vs standalone athlete stick-man marker
        val (userMarkers, otherMarkers) = markers.partition { it.first == "user" }
        style.getSourceAs<GeoJsonSource>(SRC_MARKERS)?.setGeoJson(
            RouteGeometryParser.toMarkerFeatureCollection(otherMarkers)
        )
        style.getSourceAs<GeoJsonSource>(SRC_USER_MARKER)?.setGeoJson(
            RouteGeometryParser.toMarkerFeatureCollection(userMarkers)
        )

        // Fit camera cleanly to active points
        val fitPts = (plannedPoints + travelledPoints + markers.map { it.second })
        if (fitPts.size >= 2) {
            val boundsBuilder = LatLngBounds.Builder()
            fitPts.forEach { boundsBuilder.include(LatLng(it.latitude, it.longitude)) }
            runCatching {
                mapInstance?.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 90), 500)
            }
        } else if (fitPts.size == 1) {
            val single = fitPts.first()
            mapInstance?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(single.latitude, single.longitude), 14.5), 400)
        }
    }

    LaunchedEffect(centerHint, mapInstance) {
        val center = centerHint ?: return@LaunchedEffect
        val map = mapInstance ?: return@LaunchedEffect
        if (plannedPoints.isEmpty() && travelledPoints.isEmpty() && markers.isEmpty()) {
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(center.latitude, center.longitude))
                .zoom(14.0)
                .build()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        // Zoom & My Location Controls
        if (showZoomControls) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onLocateClick != null) {
                    MapControlButton(
                        icon = Icons.Filled.MyLocation,
                        contentDescription = "Center on location",
                        tint = KinetraBurgundy,
                        onClick = onLocateClick
                    )
                }
                MapControlButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "Zoom in",
                    tint = Color.White,
                    onClick = {
                        mapInstance?.let { m ->
                            m.animateCamera(CameraUpdateFactory.zoomTo((m.cameraPosition.zoom + 1.0).coerceAtMost(19.0)), 250)
                        }
                    }
                )
                MapControlButton(
                    icon = Icons.Filled.Remove,
                    contentDescription = "Zoom out",
                    tint = Color.White,
                    onClick = {
                        mapInstance?.let { m ->
                            m.animateCamera(CameraUpdateFactory.zoomTo((m.cameraPosition.zoom - 1.0).coerceAtLeast(2.0)), 250)
                        }
                    }
                )
            }
        }

        // Required OpenStreetMap + OpenFreeMap Copyright Attribution
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F1015).copy(alpha = 0.78f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = MapStyleConfig.ATTRIBUTION_TEXT,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0xFF161820).copy(alpha = 0.9f))
            .border(1.dp, Color(0xFF2D3140), CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun ensureMapLayers(
    style: Style,
    isPlannedDashed: Boolean,
    accentColorArgb: Int,
    density: Float
) {
    style.addImage(IMG_ATHLETE_STICKMAN, createStickManMarkerBitmap(accentColorArgb, density))

    if (style.getSource(SRC_ALT_ROUTES) == null) {
        style.addSource(GeoJsonSource(SRC_ALT_ROUTES))
        style.addLayer(
            LineLayer(LYR_ALT_ROUTES, SRC_ALT_ROUTES).withProperties(
                lineColor(AndroidColor.parseColor("#8E8E93")),
                lineWidth(4.0f),
                lineOpacity(0.55f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    if (style.getSource(SRC_PLANNED_ROUTE) == null) {
        style.addSource(GeoJsonSource(SRC_PLANNED_ROUTE))
        val plannedLayer = LineLayer(LYR_PLANNED_ROUTE, SRC_PLANNED_ROUTE).withProperties(
            lineColor(AndroidColor.parseColor(if (isPlannedDashed) "#FFC107" else "#85002B")),
            lineWidth(if (isPlannedDashed) 4.0f else 5.0f),
            lineOpacity(0.92f),
            lineCap(Property.LINE_CAP_ROUND),
            lineJoin(Property.LINE_JOIN_ROUND)
        )
        if (isPlannedDashed) {
            plannedLayer.setProperties(lineDasharray(arrayOf(2.0f, 1.5f)))
        }
        style.addLayer(plannedLayer)
    }

    if (style.getSource(SRC_TRAVELLED_ROUTE) == null) {
        style.addSource(GeoJsonSource(SRC_TRAVELLED_ROUTE))
        style.addLayer(
            LineLayer(LYR_TRAVELLED_ROUTE, SRC_TRAVELLED_ROUTE).withProperties(
                lineColor(AndroidColor.parseColor("#85002B")),
                lineWidth(5.5f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    if (style.getSource(SRC_MARKERS) == null) {
        style.addSource(GeoJsonSource(SRC_MARKERS))
        style.addLayer(
            CircleLayer(LYR_MARKERS, SRC_MARKERS).withProperties(
                circleRadius(7.5f),
                circleStrokeWidth(2.2f),
                circleStrokeColor(AndroidColor.WHITE),
                circleColor(
                    match(
                        get("kind"),
                        literal("#85002B"),
                        stop("start", "#2EA067"),
                        stop("end", "#85002B"),
                        stop("waypoint", "#FFC107")
                    )
                )
            )
        )
    }

    if (style.getSource(SRC_USER_MARKER) == null) {
        style.addSource(GeoJsonSource(SRC_USER_MARKER))
        style.addLayer(
            SymbolLayer(LYR_USER_MARKER, SRC_USER_MARKER).withProperties(
                iconImage(IMG_ATHLETE_STICKMAN),
                iconSize(1.0f),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
                iconAnchor(Property.ICON_ANCHOR_BOTTOM)
            )
        )
    }
}

/**
 * Renders a small, clean standalone stick-man figure in the active theme's primary/accent color
 * with no enclosing pin, circle, ring, or glow.
 */
internal fun createStickManMarkerBitmap(colorArgb: Int, density: Float): Bitmap {
    val safeDensity = density.coerceIn(1.0f, 4.0f)
    val w = (22f * safeDensity).toInt().coerceAtLeast(16)
    val h = (28f * safeDensity).toInt().coerceAtLeast(20)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = Paint.Style.STROKE
        strokeWidth = 2.4f * safeDensity
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = Paint.Style.FILL
    }

    // Head
    canvas.drawCircle(w * 0.50f, h * 0.20f, w * 0.14f, headPaint)
    // Torso
    canvas.drawLine(w * 0.50f, h * 0.32f, w * 0.50f, h * 0.62f, paint)
    // Arms
    canvas.drawLine(w * 0.22f, h * 0.48f, w * 0.50f, h * 0.40f, paint)
    canvas.drawLine(w * 0.50f, h * 0.40f, w * 0.78f, h * 0.46f, paint)
    // Legs
    canvas.drawLine(w * 0.50f, h * 0.62f, w * 0.26f, h * 0.90f, paint)
    canvas.drawLine(w * 0.50f, h * 0.62f, w * 0.74f, h * 0.90f, paint)

    return bitmap
}
