package com.example.core

import com.example.data.ActiveNavRoute
import com.example.data.GpxTrailRecord
import com.example.data.NavManeuverStep
import com.example.data.NavRouteProfile
import com.example.data.RideSession
import com.example.data.TrailTrackPoint
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import javax.xml.parsers.DocumentBuilderFactory
import org.json.JSONArray
import org.json.JSONObject
import org.w3c.dom.Element

data class ParsedTrailResult(
  val name: String,
  val sourceFormat: String,
  val trackPoints: List<TrailTrackPoint>,
  val waypoints: List<TrailTrackPoint>,
  val turnSteps: List<NavManeuverStep>,
  val distanceKm: Double,
  val elevationGainM: Double,
  val maxGradePct: Double,
)

data class OfflineRecoveryState(
  val offTrail: Boolean,
  val crossTrackDistanceM: Double,
  val nearestLat: Double,
  val nearestLng: Double,
  val bearingToTrailDeg: Double,
  val cardinalDirection: String,
  val nearestTrackIndex: Int,
)

object OfflineTrailEngine {

  private const val EARTH_RADIUS_M = 6_371_000.0

  fun parseTrailStream(
    inputStream: InputStream,
    fileName: String = "Imported Trail.gpx",
  ): Result<ParsedTrailResult> =
    runCatching {
      val bytes = inputStream.readBytes()
      require(bytes.isNotEmpty()) { "Selected trail file is empty." }
      val factory =
        DocumentBuilderFactory.newInstance().apply {
          isNamespaceAware = false
          runCatching {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
          }
          isExpandEntityReferences = false
        }
      val doc = factory.newDocumentBuilder().parse(bytes.inputStream())
      doc.documentElement.normalize()
      val rootTag = doc.documentElement.tagName.lowercase(Locale.US)

      val cleanBaseName =
        fileName.substringAfterLast('/').substringBeforeLast('.').trim().ifBlank { "Imported Trail" }.take(75)

      if (rootTag.contains("kml")) {
        parseKmlDocument(doc.documentElement, cleanBaseName)
      } else {
        parseGpxDocument(doc.documentElement, cleanBaseName)
      }
    }

  private fun parseGpxDocument(root: Element, fallbackName: String): ParsedTrailResult {
    var trailName = ""
    val metaNodes = root.getElementsByTagName("name")
    if (metaNodes.length > 0) {
      trailName = metaNodes.item(0)?.textContent?.trim().orEmpty()
    }
    val rawTrackPoints = mutableListOf<TrailTrackPoint>()
    val trkpts = root.getElementsByTagName("trkpt")
    for (i in 0 until trkpts.length) {
      val el = trkpts.item(i) as? Element ?: continue
      val lat = el.getAttribute("lat").toDoubleOrNull() ?: continue
      val lng = el.getAttribute("lon").toDoubleOrNull() ?: continue
      val ele = firstChildText(el, "ele")?.toDoubleOrNull() ?: 0.0
      val ptName = firstChildText(el, "name").orEmpty().trim()
      rawTrackPoints.add(TrailTrackPoint(lat = lat, lng = lng, eleM = ele, label = ptName))
    }

    if (rawTrackPoints.size < 2) {
      val rtepts = root.getElementsByTagName("rtept")
      for (i in 0 until rtepts.length) {
        val el = rtepts.item(i) as? Element ?: continue
        val lat = el.getAttribute("lat").toDoubleOrNull() ?: continue
        val lng = el.getAttribute("lon").toDoubleOrNull() ?: continue
        val ele = firstChildText(el, "ele")?.toDoubleOrNull() ?: 0.0
        val ptName = firstChildText(el, "name").orEmpty().trim()
        rawTrackPoints.add(TrailTrackPoint(lat = lat, lng = lng, eleM = ele, label = ptName))
      }
    }

    val waypoints = mutableListOf<TrailTrackPoint>()
    val wpts = root.getElementsByTagName("wpt")
    for (i in 0 until wpts.length) {
      val el = wpts.item(i) as? Element ?: continue
      val lat = el.getAttribute("lat").toDoubleOrNull() ?: continue
      val lng = el.getAttribute("lon").toDoubleOrNull() ?: continue
      val ele = firstChildText(el, "ele")?.toDoubleOrNull() ?: 0.0
      val ptName = firstChildText(el, "name").orEmpty().trim().ifBlank { "Waypoint ${i + 1}" }
      waypoints.add(TrailTrackPoint(lat = lat, lng = lng, eleM = ele, label = ptName))
    }

    val finalTrack = if (rawTrackPoints.size >= 2) rawTrackPoints else waypoints
    require(finalTrack.size >= 2) { "GPX file must contain at least 2 valid track or route points." }
    return finalizeParsedTrail(
      name = trailName.ifBlank { fallbackName }.take(80),
      sourceFormat = "GPX",
      rawTrack = finalTrack,
      waypoints = waypoints,
    )
  }

  private fun parseKmlDocument(root: Element, fallbackName: String): ParsedTrailResult {
    var trailName = ""
    val nameNodes = root.getElementsByTagName("name")
    if (nameNodes.length > 0) {
      trailName = nameNodes.item(0)?.textContent?.trim().orEmpty()
    }

    val trackPoints = mutableListOf<TrailTrackPoint>()
    val waypoints = mutableListOf<TrailTrackPoint>()

    val placemarks = root.getElementsByTagName("Placemark")
    for (i in 0 until placemarks.length) {
      val pm = placemarks.item(i) as? Element ?: continue
      val pmName = firstChildText(pm, "name").orEmpty().trim()
      val coordNodes = pm.getElementsByTagName("coordinates")
      for (cIdx in 0 until coordNodes.length) {
        val rawCoords = coordNodes.item(cIdx)?.textContent.orEmpty().trim()
        val parsed = parseKmlCoordinateTupleList(rawCoords, pmName)
        if (parsed.size == 1) {
          waypoints.add(parsed.first().copy(label = pmName.ifBlank { "Pin ${waypoints.size + 1}" }))
        } else if (parsed.size >= 2 && trackPoints.size < parsed.size) {
          if (trackPoints.isEmpty()) trackPoints.addAll(parsed) else trackPoints.addAll(parsed)
        }
      }
    }

    if (trackPoints.size < 2) {
      val allCoords = root.getElementsByTagName("coordinates")
      for (i in 0 until allCoords.length) {
        val parsed = parseKmlCoordinateTupleList(allCoords.item(i)?.textContent.orEmpty(), "")
        if (parsed.size >= 2) {
          trackPoints.addAll(parsed)
        }
      }
    }

    val finalTrack = if (trackPoints.size >= 2) trackPoints else waypoints
    require(finalTrack.size >= 2) { "KML file must contain a LineString path with at least 2 coordinates." }
    return finalizeParsedTrail(
      name = trailName.ifBlank { fallbackName }.take(80),
      sourceFormat = "KML",
      rawTrack = finalTrack,
      waypoints = waypoints,
    )
  }

  private fun parseKmlCoordinateTupleList(raw: String, label: String): List<TrailTrackPoint> =
    raw
      .trim()
      .split(Regex("\\s+"))
      .mapNotNull { token ->
        val parts = token.trim().split(',')
        if (parts.size < 2) return@mapNotNull null
        val lng = parts[0].toDoubleOrNull() ?: return@mapNotNull null
        val lat = parts[1].toDoubleOrNull() ?: return@mapNotNull null
        val ele = if (parts.size >= 3) parts[2].toDoubleOrNull() ?: 0.0 else 0.0
        TrailTrackPoint(lat = lat, lng = lng, eleM = ele, label = label)
      }

  private fun firstChildText(parent: Element, tagName: String): String? {
    val list = parent.getElementsByTagName(tagName)
    return if (list.length > 0) list.item(0)?.textContent else null
  }

  fun finalizeParsedTrail(
    name: String,
    sourceFormat: String,
    rawTrack: List<TrailTrackPoint>,
    waypoints: List<TrailTrackPoint> = emptyList(),
  ): ParsedTrailResult {
    val deduped = mutableListOf<TrailTrackPoint>()
    rawTrack.forEach { pt ->
      val prev = deduped.lastOrNull()
      if (prev == null || haversineMeters(prev.lat, prev.lng, pt.lat, pt.lng) >= 2.5) {
        deduped.add(pt)
      }
    }
    val track = if (deduped.size >= 2) deduped else rawTrack.take(2)
    val metrics = computeElevationAndDistance(track)
    val cues = generateTurnCues(track, waypoints)
    return ParsedTrailResult(
      name = name.trim().take(80).ifBlank { "Offline Trail" },
      sourceFormat = if (sourceFormat in listOf("GPX", "KML", "RECORDED_RIDE")) sourceFormat else "GPX",
      trackPoints = track,
      waypoints = waypoints,
      turnSteps = cues,
      distanceKm = metrics.first,
      elevationGainM = metrics.second,
      maxGradePct = metrics.third,
    )
  }

  fun computeElevationAndDistance(points: List<TrailTrackPoint>): Triple<Double, Double, Double> {
    if (points.size < 2) return Triple(0.0, 0.0, 0.0)
    var totalDistM = 0.0
    var gainM = 0.0
    var maxGradePct = 0.0
    var lastEleRef = points.first().eleM

    for (i in 1 until points.size) {
      val a = points[i - 1]
      val b = points[i]
      val segM = haversineMeters(a.lat, a.lng, b.lat, b.lng)
      totalDistM += segM
      if (b.eleM != 0.0 || a.eleM != 0.0) {
        val eleDeltaFromRef = b.eleM - lastEleRef
        if (eleDeltaFromRef >= 1.6) {
          gainM += eleDeltaFromRef
          lastEleRef = b.eleM
        } else if (eleDeltaFromRef <= -1.6) {
          lastEleRef = b.eleM
        }
        if (segM >= 12.0) {
          val grade = (abs(b.eleM - a.eleM) / segM) * 100.0
          if (grade in 0.5..65.0) {
            maxGradePct = max(maxGradePct, grade)
          }
        }
      }
    }
    return Triple(
      (totalDistM / 1000.0).coerceIn(0.0, 2000.0),
      gainM.coerceIn(0.0, 25000.0),
      maxGradePct.coerceIn(0.0, 100.0),
    )
  }

  fun generateTurnCues(
    points: List<TrailTrackPoint>,
    waypoints: List<TrailTrackPoint> = emptyList(),
  ): List<NavManeuverStep> {
    if (points.size < 2) return emptyList()
    val cues = mutableListOf<NavManeuverStep>()
    val first = points.first()
    val initBrg = bearingDeg(first.lat, first.lng, points[1].lat, points[1].lng)
    val startLabel = waypoints.firstOrNull { haversineMeters(first.lat, first.lng, it.lat, it.lng) < 80.0 }?.label
    cues.add(
      NavManeuverStep(
        instruction =
          if (!startLabel.isNullOrBlank()) "Start on $startLabel (${cardinalForBearing(initBrg)})"
          else "Head ${cardinalForBearing(initBrg)} on trail",
        streetName = startLabel.orEmpty(),
        distanceM = 0.0,
        durationSec = 0.0,
        maneuverType = "straight",
        lat = first.lat,
        lng = first.lng,
      )
    )

    var accumSinceLastCueM = 0.0
    var i = 1
    while (i < points.lastIndex) {
      val prev = points[i - 1]
      val curr = points[i]
      val segInM = haversineMeters(prev.lat, prev.lng, curr.lat, curr.lng)
      accumSinceLastCueM += segInM

      // Look ahead at least ~18m so GPS jitter doesn't create phantom turns
      var lookIdx = i + 1
      var segOutM = haversineMeters(curr.lat, curr.lng, points[lookIdx].lat, points[lookIdx].lng)
      while (lookIdx < points.lastIndex && segOutM < 18.0) {
        lookIdx++
        segOutM = haversineMeters(curr.lat, curr.lng, points[lookIdx].lat, points[lookIdx].lng)
      }
      val next = points[lookIdx]

      if (segInM >= 8.0 && segOutM >= 12.0 && accumSinceLastCueM >= 25.0) {
        val brgIn = bearingDeg(prev.lat, prev.lng, curr.lat, curr.lng)
        val brgOut = bearingDeg(curr.lat, curr.lng, next.lat, next.lng)
        val delta = signedAngleDelta(brgIn, brgOut)
        val absDelta = abs(delta)

        val nearbyWpt =
          waypoints.firstOrNull { w -> haversineMeters(curr.lat, curr.lng, w.lat, w.lng) <= 55.0 }
        val pointLabel = curr.label.ifBlank { nearbyWpt?.label.orEmpty() }

        if (absDelta >= 26.0 || pointLabel.isNotBlank()) {
          val (type, verb) =
            when {
              absDelta >= 142.0 -> "uturn" to "Make a U-turn"
              delta <= -105.0 -> "sharp_left" to "Sharp left"
              delta <= -42.0 -> "left" to "Turn left"
              delta <= -24.0 -> "slight_left" to "Bear left"
              delta >= 105.0 -> "sharp_right" to "Sharp right"
              delta >= 42.0 -> "right" to "Turn right"
              delta >= 24.0 -> "slight_right" to "Bear right"
              else -> "straight" to "Pass waypoint"
            }
          val instr =
            if (pointLabel.isNotBlank()) "$verb at $pointLabel"
            else "$verb (${cardinalForBearing(brgOut)})"
          cues.add(
            NavManeuverStep(
              instruction = instr,
              streetName = pointLabel,
              distanceM = accumSinceLastCueM,
              durationSec = accumSinceLastCueM / 6.0,
              maneuverType = type,
              lat = curr.lat,
              lng = curr.lng,
            )
          )
          accumSinceLastCueM = 0.0
        }
      }
      i = if (accumSinceLastCueM == 0.0) lookIdx else i + 1
    }

    val last = points.last()
    val tailM = haversineMeters(points[points.lastIndex - 1].lat, points[points.lastIndex - 1].lng, last.lat, last.lng) + accumSinceLastCueM
    cues.add(
      NavManeuverStep(
        instruction = "Arrive at trail finish",
        streetName = last.label,
        distanceM = tailM.coerceAtLeast(0.0),
        durationSec = tailM / 6.0,
        maneuverType = "arrive",
        lat = last.lat,
        lng = last.lng,
      )
    )
    return cues
  }

  fun evaluateCrossTrackRecovery(
    riderLat: Double,
    riderLng: Double,
    polyline: List<Pair<Double, Double>>,
    offTrailThresholdM: Double = 45.0,
  ): OfflineRecoveryState {
    if (polyline.isEmpty()) {
      return OfflineRecoveryState(false, 0.0, riderLat, riderLng, 0.0, "N", 0)
    }
    if (polyline.size == 1) {
      val pt = polyline.first()
      val d = haversineMeters(riderLat, riderLng, pt.first, pt.second)
      val brg = bearingDeg(riderLat, riderLng, pt.first, pt.second)
      return OfflineRecoveryState(d > offTrailThresholdM, d, pt.first, pt.second, brg, cardinalForBearing(brg), 0)
    }

    var bestDist = Double.MAX_VALUE
    var bestLat = polyline.first().first
    var bestLng = polyline.first().second
    var bestIdx = 0

    for (i in 0 until polyline.lastIndex) {
      val (aLat, aLng) = polyline[i]
      val (bLat, bLng) = polyline[i + 1]
      val (projLat, projLng, distM) = projectPointOntoSegment(riderLat, riderLng, aLat, aLng, bLat, bLng)
      if (distM < bestDist) {
        bestDist = distM
        bestLat = projLat
        bestLng = projLng
        bestIdx = i
      }
    }
    val recoverBrg = bearingDeg(riderLat, riderLng, bestLat, bestLng)
    return OfflineRecoveryState(
      offTrail = bestDist > offTrailThresholdM,
      crossTrackDistanceM = bestDist,
      nearestLat = bestLat,
      nearestLng = bestLng,
      bearingToTrailDeg = recoverBrg,
      cardinalDirection = cardinalForBearing(recoverBrg),
      nearestTrackIndex = bestIdx,
    )
  }

  fun projectPointOntoSegment(
    pLat: Double,
    pLng: Double,
    aLat: Double,
    aLng: Double,
    bLat: Double,
    bLng: Double,
  ): Triple<Double, Double, Double> {
    val midLatRad = Math.toRadians((aLat + bLat) * 0.5)
    val metersPerDegLat = 111_132.92
    val metersPerDegLng = (111_412.84 * cos(midLatRad)).coerceAtLeast(1.0)

    val ax = 0.0
    val ay = 0.0
    val bx = (bLng - aLng) * metersPerDegLng
    val by = (bLat - aLat) * metersPerDegLat
    val px = (pLng - aLng) * metersPerDegLng
    val py = (pLat - aLat) * metersPerDegLat

    val dx = bx - ax
    val dy = by - ay
    val lenSq = dx * dx + dy * dy
    val t =
      if (lenSq <= 1e-6) 0.0
      else ((px * dx + py * dy) / lenSq).coerceIn(0.0, 1.0)

    val projLat = aLat + t * (bLat - aLat)
    val projLng = aLng + t * (bLng - aLng)
    val distM = haversineMeters(pLat, pLng, projLat, projLng)
    return Triple(projLat, projLng, distM)
  }

  fun toRecord(
    userId: String,
    parsed: ParsedTrailResult,
    id: String = "",
    offlineCached: Boolean = false,
  ): GpxTrailRecord {
    val compactTrack = downsamplePoints(parsed.trackPoints, maxPoints = 1400)
    return GpxTrailRecord(
      id = id,
      userId = userId,
      name = parsed.name.take(80),
      sourceFormat = parsed.sourceFormat,
      distanceKm = parsed.distanceKm,
      elevationGainM = parsed.elevationGainM,
      maxGradePct = parsed.maxGradePct,
      pointCount = compactTrack.size.coerceAtLeast(2),
      waypointsJson = serializeTrackPoints(parsed.waypoints.take(150)).take(48_000),
      polylineJson = serializeTrackPoints(compactTrack).take(240_000),
      turnCount = parsed.turnSteps.size,
      offlineCached = offlineCached,
    )
  }

  fun fromRecordedRide(userId: String, ride: RideSession): Result<GpxTrailRecord> =
    runCatching {
      val pts =
        ride.polylinePoints.mapIndexedNotNull { idx, raw ->
          val parts = raw.split(',')
          val lat = parts.getOrNull(0)?.trim()?.toDoubleOrNull() ?: return@mapIndexedNotNull null
          val lng = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: return@mapIndexedNotNull null
          val ele = parts.getOrNull(2)?.trim()?.toDoubleOrNull() ?: 0.0
          TrailTrackPoint(lat = lat, lng = lng, eleM = ele, label = if (idx == 0) "Launch" else "")
        }
      require(pts.size >= 2) { "This ride session needs at least 2 GPS points to save as a trail." }
      val parsed =
        finalizeParsedTrail(
          name = ride.title.ifBlank { "Recorded Trail ${ride.id.take(6)}" },
          sourceFormat = "RECORDED_RIDE",
          rawTrack = pts,
        )
      toRecord(userId = userId, parsed = parsed, offlineCached = true)
    }

  fun buildOfflineNavRoute(
    record: GpxTrailRecord,
    profile: NavRouteProfile = NavRouteProfile.GRAVEL_TRAIL,
    vehicleWh: Long = 1500L,
  ): ActiveNavRoute {
    val track = parseTrackPointsJson(record.polylineJson)
    val waypoints = parseTrackPointsJson(record.waypointsJson)
    val cues = generateTurnCues(track, waypoints)
    val polyPairs = track.map { it.lat to it.lng }
    val dest = polyPairs.lastOrNull() ?: (0.0 to 0.0)
    val estAvgKmh =
      when (profile) {
        NavRouteProfile.FAST_STREET -> 36.0
        NavRouteProfile.PEV_BIKE_LANE -> 28.0
        NavRouteProfile.GRAVEL_TRAIL -> 22.0
        NavRouteProfile.FOOT_WALK -> 12.0
      }
    val durSec = ((record.distanceKm / estAvgKmh) * 3600.0).toLong().coerceAtLeast(60L)
    val whNeeded = (record.distanceKm * 21.0 + record.elevationGainM * 1.4).coerceAtLeast(25.0)
    val safePackWh = vehicleWh.coerceAtLeast(400L).toDouble()
    val estBattPct = ((whNeeded / safePackWh) * 100.0).toInt().coerceIn(2, 100)
    return ActiveNavRoute(
      destinationName = record.name,
      destLat = dest.first,
      destLng = dest.second,
      profile = profile,
      totalDistanceKm = record.distanceKm,
      totalDurationSec = durSec,
      elevationGainM = record.elevationGainM,
      polylinePoints = polyPairs,
      steps = cues,
      providerSource = "Offline GPX (${record.sourceFormat})",
      estimatedBatteryPctNeeded = estBattPct,
    )
  }

  fun exportGpxXml(record: GpxTrailRecord): String {
    val track = parseTrackPointsJson(record.polylineJson)
    val waypoints = parseTrackPointsJson(record.waypointsJson)
    val isoFormat =
      SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
      }
    val tsStr = isoFormat.format(Date())
    return buildString {
      append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
      append("<gpx version=\"1.1\" creator=\"Rural ERides GO\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
      append("  <metadata><name>${escapeXml(record.name)}</name><time>$tsStr</time></metadata>\n")
      waypoints.forEach { w ->
        append("  <wpt lat=\"${w.lat}\" lon=\"${w.lng}\">")
        if (w.eleM != 0.0) append("<ele>${"%.1f".format(Locale.US, w.eleM)}</ele>")
        if (w.label.isNotBlank()) append("<name>${escapeXml(w.label)}</name>")
        append("</wpt>\n")
      }
      append("  <trk>\n    <name>${escapeXml(record.name)}</name>\n    <trkseg>\n")
      track.forEach { pt ->
        append("      <trkpt lat=\"${pt.lat}\" lon=\"${pt.lng}\">")
        if (pt.eleM != 0.0) append("<ele>${"%.1f".format(Locale.US, pt.eleM)}</ele>")
        append("</trkpt>\n")
      }
      append("    </trkseg>\n  </trk>\n</gpx>\n")
    }
  }

  fun serializeTrackPoints(points: List<TrailTrackPoint>): String {
    val arr = JSONArray()
    points.forEach { p ->
      if (p.label.isNotBlank()) {
        arr.put(
          JSONObject().apply {
            put("lat", p.lat)
            put("lng", p.lng)
            put("ele", p.eleM)
            put("label", p.label)
          }
        )
      } else {
        arr.put(
          JSONArray().apply {
            put(p.lat)
            put(p.lng)
            put(p.eleM)
          }
        )
      }
    }
    return arr.toString()
  }

  fun parseTrackPointsJson(raw: String): List<TrailTrackPoint> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      (0 until arr.length()).mapNotNull { i ->
        val obj = arr.optJSONObject(i)
        if (obj != null) {
          TrailTrackPoint(
            lat = obj.optDouble("lat", 0.0),
            lng = obj.optDouble("lng", 0.0),
            eleM = obj.optDouble("ele", 0.0),
            label = obj.optString("label", ""),
          )
        } else {
          val sub = arr.optJSONArray(i) ?: return@mapNotNull null
          if (sub.length() < 2) return@mapNotNull null
          TrailTrackPoint(
            lat = sub.optDouble(0, 0.0),
            lng = sub.optDouble(1, 0.0),
            eleM = sub.optDouble(2, 0.0),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun downsamplePoints(points: List<TrailTrackPoint>, maxPoints: Int = 1400): List<TrailTrackPoint> {
    if (points.size <= maxPoints || maxPoints < 2) return points
    val step = (points.size - 1).toDouble() / (maxPoints - 1).toDouble()
    val out = ArrayList<TrailTrackPoint>(maxPoints)
    for (i in 0 until maxPoints - 1) {
      out.add(points[(i * step).toInt().coerceIn(0, points.lastIndex)])
    }
    out.add(points.last())
    return out
  }

  fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a =
      sin(dLat / 2.0) * sin(dLat / 2.0) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2.0) * sin(dLon / 2.0)
    val c = 2.0 * atan2(sqrt(a), sqrt(max(0.0, 1.0 - a)))
    return EARTH_RADIUS_M * c
  }

  fun bearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val phi1 = Math.toRadians(lat1)
    val phi2 = Math.toRadians(lat2)
    val dLon = Math.toRadians(lon2 - lon1)
    val y = sin(dLon) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
    return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
  }

  fun signedAngleDelta(fromDeg: Double, toDeg: Double): Double {
    var d = ((toDeg - fromDeg) % 360.0 + 360.0) % 360.0
    if (d > 180.0) d -= 360.0
    return d
  }

  fun cardinalForBearing(deg: Double): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val idx = (((deg % 360.0) + 360.0) % 360.0 / 45.0 + 0.5).toInt() % 8
    return dirs[idx]
  }

  private fun escapeXml(input: String): String =
    input
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
      .replace("'", "&apos;")
}
