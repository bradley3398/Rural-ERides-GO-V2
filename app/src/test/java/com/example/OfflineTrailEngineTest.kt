package com.example

import com.example.core.OfflineTrailEngine
import com.example.data.NavRouteProfile
import com.example.data.RideSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfflineTrailEngineTest {

  private val sampleGpx =
    """
    <?xml version="1.0" encoding="UTF-8"?>
    <gpx version="1.1" creator="TestSuite">
      <metadata><name>Hudson Ridge Loop</name></metadata>
      <wpt lat="42.1000" lon="-73.8000"><name>Trailhead Barn</name></wpt>
      <wpt lat="42.1045" lon="-73.7960"><name>Creek Turn</name></wpt>
      <trk>
        <name>Hudson Ridge Loop</name>
        <trkseg>
          <trkpt lat="42.1000" lon="-73.8000"><ele>100.0</ele></trkpt>
          <trkpt lat="42.1022" lon="-73.8000"><ele>118.0</ele></trkpt>
          <trkpt lat="42.1045" lon="-73.8000"><ele>132.0</ele></trkpt>
          <trkpt lat="42.1045" lon="-73.7960"><ele>145.0</ele></trkpt>
          <trkpt lat="42.1045" lon="-73.7920"><ele>150.0</ele></trkpt>
        </trkseg>
      </trk>
    </gpx>
    """.trimIndent()

  private val sampleKml =
    """
    <?xml version="1.0" encoding="UTF-8"?>
    <kml xmlns="http://www.opengis.net/kml/2.2">
      <Document>
        <name>Pine Valley Spur</name>
        <Placemark>
          <name>North Gate</name>
          <Point><coordinates>-73.8000,42.1000,120</coordinates></Point>
        </Placemark>
        <Placemark>
          <name>Main Gravel Spur</name>
          <LineString>
            <coordinates>
              -73.8000,42.1000,120 -73.7970,42.1000,130 -73.7940,42.1025,148
            </coordinates>
          </LineString>
        </Placemark>
      </Document>
    </kml>
    """.trimIndent()

  @Test
  fun `parses GPX track with distance elevation gain and turn cues`() {
    val parsed =
      OfflineTrailEngine.parseTrailStream(sampleGpx.byteInputStream(), "hudson_ridge.gpx").getOrThrow()

    assertEquals("Hudson Ridge Loop", parsed.name)
    assertEquals("GPX", parsed.sourceFormat)
    assertEquals(5, parsed.trackPoints.size)
    assertEquals(2, parsed.waypoints.size)
    assertTrue("Expected positive distance km", parsed.distanceKm > 1.0)
    assertTrue("Expected positive elevation gain", parsed.elevationGainM >= 45.0)
    assertTrue("Expected non-zero max grade %", parsed.maxGradePct > 0.0)
    assertTrue("Expected turn cues generated for 90deg turn", parsed.turnSteps.size >= 3)
    assertTrue(parsed.turnSteps.any { it.maneuverType.contains("right", ignoreCase = true) })
  }

  @Test
  fun `parses KML LineString and Point placemarks accurately`() {
    val parsed =
      OfflineTrailEngine.parseTrailStream(sampleKml.byteInputStream(), "pine_valley.kml").getOrThrow()

    assertEquals("Pine Valley Spur", parsed.name)
    assertEquals("KML", parsed.sourceFormat)
    assertEquals(3, parsed.trackPoints.size)
    assertEquals(1, parsed.waypoints.size)
    assertTrue(parsed.distanceKm > 0.5)
    assertTrue(parsed.elevationGainM >= 25.0)
  }

  @Test
  fun `evaluates cross-track compass recovery cleanly on and off trail`() {
    val polyline =
      listOf(
        42.1000 to -73.8000,
        42.1000 to -73.7900,
      )

    val onTrail =
      OfflineTrailEngine.evaluateCrossTrackRecovery(
        riderLat = 42.10008,
        riderLng = -73.7950,
        polyline = polyline,
        offTrailThresholdM = 45.0,
      )
    assertFalse("Rider within ~10m should stay on trail", onTrail.offTrail)
    assertTrue(onTrail.crossTrackDistanceM < 20.0)

    val northOfTrail =
      OfflineTrailEngine.evaluateCrossTrackRecovery(
        riderLat = 42.1012, // ~133m north of trail
        riderLng = -73.7950,
        polyline = polyline,
        offTrailThresholdM = 45.0,
      )
    assertTrue("Rider >45m north should trigger off-trail recovery", northOfTrail.offTrail)
    assertTrue(northOfTrail.crossTrackDistanceM > 100.0)
    assertEquals("S", northOfTrail.cardinalDirection)
  }

  @Test
  fun `builds offline route and roundtrips GPX export cleanly`() {
    val parsed =
      OfflineTrailEngine.parseTrailStream(sampleGpx.byteInputStream(), "hudson.gpx").getOrThrow()
    val record = OfflineTrailEngine.toRecord(userId = "u1", parsed = parsed, id = "tr1", offlineCached = true)
    val route =
      OfflineTrailEngine.buildOfflineNavRoute(
        record = record,
        profile = NavRouteProfile.GRAVEL_TRAIL,
        vehicleWh = 2000L,
      )
    assertTrue(route.providerSource.startsWith("Offline GPX"))
    assertEquals(5, route.polylinePoints.size)
    assertTrue(route.steps.size >= 3)

    val xml = OfflineTrailEngine.exportGpxXml(record)
    val reParsed = OfflineTrailEngine.parseTrailStream(xml.byteInputStream(), "reexport.gpx").getOrThrow()
    assertEquals(record.name, reParsed.name)
    assertEquals(5, reParsed.trackPoints.size)
    assertEquals(2, reParsed.waypoints.size)
  }

  @Test
  fun `converts recorded RideSession into offline trail`() {
    val ride =
      RideSession(
        id = "ride_abc",
        userId = "u1",
        title = "Meadow Run",
        polylinePoints = listOf("42.1000,-73.8000", "42.1020,-73.8000", "42.1020,-73.7970"),
      )
    val rec = OfflineTrailEngine.fromRecordedRide("u1", ride).getOrThrow()
    assertEquals("Meadow Run", rec.name)
    assertEquals("RECORDED_RIDE", rec.sourceFormat)
    assertEquals(3, rec.pointCount)
    assertTrue(rec.distanceKm > 0.3)
  }
}
