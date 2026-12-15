package com.kinetra.app.tracking.route

import com.kinetra.app.tracking.engine.TrackingEngine
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

/**
 * Pure Kotlin/JVM parser & GeoJSON converter for routes, elevation samples,
 * and OpenRouteService GeoJSON payloads.
 */
object RouteGeometryParser {

    /**
     * Parses an OpenRouteService `/geojson` FeatureCollection response directly.
     */
    fun parseOrsGeoJsonCollection(
        geoJson: String,
        activityType: ActivityType,
        startPoint: RouteWaypoint?,
        destinationPoint: RouteWaypoint?,
        isCircular: Boolean
    ): List<PlannedRoute> {
        val root = JSONObject(geoJson)
        val features = root.optJSONArray("features") ?: return emptyList()
        val parsed = mutableListOf<PlannedRoute>()

        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            val props = feature.optJSONObject("properties") ?: JSONObject()
            val summary = props.optJSONObject("summary") ?: JSONObject()
            val geometry = feature.optJSONObject("geometry") ?: continue
            val coords = geometry.optJSONArray("coordinates") ?: continue

            val points = mutableListOf<GpsPoint>()
            for (cIdx in 0 until coords.length()) {
                val pair = coords.optJSONArray(cIdx) ?: continue
                if (pair.length() < 2) continue
                val lon = pair.optDouble(0)
                val lat = pair.optDouble(1)
                val hasEle = pair.length() >= 3 && !pair.isNull(2)
                val ele = if (hasEle) pair.optDouble(2) else 0.0
                points.add(
                    GpsPoint(
                        latitude = lat,
                        longitude = lon,
                        altitude = ele,
                        hasAltitude = hasEle
                    )
                )
            }
            if (points.size < 2) continue

            val instructions = mutableListOf<RouteInstruction>()
            val segments = props.optJSONArray("segments")
            if (segments != null) {
                for (sIdx in 0 until segments.length()) {
                    val seg = segments.optJSONObject(sIdx) ?: continue
                    val steps = seg.optJSONArray("steps") ?: continue
                    for (stIdx in 0 until steps.length()) {
                        val step = steps.optJSONObject(stIdx) ?: continue
                        val wpArr = step.optJSONArray("way_points")
                        val wpIndex = wpArr?.optInt(0, 0) ?: 0
                        val pt = points.getOrNull(wpIndex) ?: points.first()
                        instructions.add(
                            RouteInstruction(
                                instruction = step.optString("instruction"),
                                streetName = step.optString("name"),
                                distanceMeters = step.optDouble("distance", 0.0),
                                durationSeconds = step.optDouble("duration", 0.0).toInt(),
                                type = step.optInt("type", 0),
                                waypointIndex = wpIndex,
                                latitude = pt.latitude,
                                longitude = pt.longitude
                            )
                        )
                    }
                }
            }

            val dist = summary.optDouble("distance", RouteProgressCalculator.calculatePathLengthMeters(points))
            val dur = summary.optDouble("duration", 0.0).toLong()
            val ascent = if (props.has("ascent") && !props.isNull("ascent")) props.optDouble("ascent") else null
            val descent = if (props.has("descent") && !props.isNull("descent")) props.optDouble("descent") else null

            val label = when {
                isCircular -> "Circular Loop"
                i == 0 -> "Recommended Route"
                else -> "Alternative Route $i"
            }

            parsed.add(
                PlannedRoute(
                    id = "rt_${UUID.randomUUID().toString().take(8)}",
                    name = destinationPoint?.name?.takeIf { it.isNotBlank() && !isCircular }?.let {
                        "${startPoint?.name ?: "Start"} → $it"
                    } ?: "${activityType.displayName} ${String.format(Locale.US, "%.1f", dist / 1000.0)} km",
                    activityType = activityType,
                    waypoints = points,
                    totalDistanceMeters = dist,
                    estimatedDurationSeconds = dur,
                    elevationGainMeters = ascent,
                    elevationLossMeters = descent,
                    startPoint = startPoint,
                    destinationPoint = destinationPoint,
                    instructions = instructions,
                    optionLabel = label,
                    isCircular = isCircular
                )
            )
        }
        return parsed
    }

    /**
     * Converts polyline GpsPoints into a valid GeoJSON LineString FeatureCollection string for MapLibre.
     */
    fun toGeoJsonLineFeatureCollection(points: List<GpsPoint>): String {
        val coordArray = JSONArray()
        for (pt in points) {
            coordArray.put(JSONArray().apply {
                put(pt.longitude)
                put(pt.latitude)
            })
        }
        val geometry = JSONObject().apply {
            put("type", "LineString")
            put("coordinates", coordArray)
        }
        val feature = JSONObject().apply {
            put("type", "Feature")
            put("geometry", geometry)
            put("properties", JSONObject())
        }
        return JSONObject().apply {
            put("type", "FeatureCollection")
            put("features", JSONArray().put(feature))
        }.toString()
    }

    /**
     * Builds a GeoJSON FeatureCollection of Point markers (`kind`: `start`, `end`, `waypoint`, `user`).
     */
    fun toMarkerFeatureCollection(markers: List<Pair<String, GpsPoint>>): String {
        val features = JSONArray()
        for ((kind, pt) in markers) {
            val geom = JSONObject().apply {
                put("type", "Point")
                put("coordinates", JSONArray().put(pt.longitude).put(pt.latitude))
            }
            val props = JSONObject().apply {
                put("kind", kind)
            }
            features.put(JSONObject().apply {
                put("type", "Feature")
                put("geometry", geom)
                put("properties", props)
            })
        }
        return JSONObject().apply {
            put("type", "FeatureCollection")
            put("features", features)
        }.toString()
    }

    /**
     * Extracts elevation graph samples ONLY when genuine altitude metadata exists.
     */
    fun extractElevationSamples(points: List<GpsPoint>, maxSamples: Int = 40): List<ElevationPoint> {
        val valid = points.filter { it.hasAltitude }
        if (valid.size < 2) return emptyList()

        val result = mutableListOf<ElevationPoint>()
        var cumulativeKm = 0.0
        val step = (points.size / maxSamples).coerceAtLeast(1)

        for (i in points.indices) {
            if (i > 0) {
                cumulativeKm += TrackingEngine.haversineDistanceMeters(points[i - 1], points[i]) / 1000.0
            }
            if ((i % step == 0 || i == points.lastIndex) && points[i].hasAltitude) {
                result.add(ElevationPoint(cumulativeKm.toFloat(), points[i].altitude.toFloat()))
            }
        }
        return if (result.size >= 2) result else emptyList()
    }

    /**
     * Computes GPS-accuracy-aware off-route threshold in meters to prevent urban canyon false alarms.
     */
    fun computeEffectiveOffRouteThresholdMeters(gpsAccuracyMeters: Float?): Double {
        val accuracy = (gpsAccuracyMeters ?: 15f).coerceIn(5f, 45f)
        return maxOf(RouteProgressCalculator.OFF_ROUTE_THRESHOLD_METERS, accuracy * 1.8)
    }
}
