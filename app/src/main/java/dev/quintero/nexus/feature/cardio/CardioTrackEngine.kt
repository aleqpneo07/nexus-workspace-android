package dev.quintero.nexus.feature.cardio

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.ArrayDeque
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class RawGpsSample(
    val lat: Double,
    val lon: Double,
    val altitudeMeters: Double? = null,
    val accuracyMeters: Float = 5f,
    val timestampMillis: Long,
    val reportedSpeedMps: Float? = null,
    val heartRateBpm: Int = 0
)

data class GpxImportSummary(
    val title: String,
    val sportType: CardioSportType,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val movingDurationMs: Long,
    val elapsedDurationMs: Long,
    val distanceMeters: Double,
    val elevationGainMeters: Double,
    val elevationLossMeters: Double,
    val maxSpeedMps: Double,
    val avgHeartRateBpm: Int,
    val maxHeartRateBpm: Int,
    val points: List<CardioTrackPointDto>,
    val splits: List<CardioSplitDto>
)

data class CardioPersonalRecords(
    val fastest1KmSec: Int? = null,
    val fastest1KmTitle: String = "",
    val fastest5KmMs: Long? = null,
    val fastest5KmTitle: String = "",
    val fastest10KmMs: Long? = null,
    val fastest10KmTitle: String = "",
    val longestDistanceMeters: Double = 0.0,
    val longestDistanceTitle: String = "",
    val maxElevationGainMeters: Double = 0.0,
    val maxElevationTitle: String = "",
    val bestDailySteps: Int = 0,
    val bestDailyStepsDateIso: String = ""
)

/**
 * OpenTracks-inspired (Apache-2.0 algorithms) stateful GPS session accumulator.
 * Handles horizontal accuracy gating, stationary drift suppression, speed spike rejection,
 * 5-point moving-average altitude hysteresis, auto-pause, rolling pace, and interpolated 1 km splits.
 */
class CardioLiveSessionAccumulator(
    var sportType: CardioSportType = CardioSportType.RUNNING,
    var autoPauseEnabled: Boolean = true
) {
    private val acceptedPoints = ArrayList<CardioTrackPointDto>(512)
    private val completedSplits = ArrayList<CardioSplitDto>(32)
    private val altitudeWindow = ArrayDeque<Double>(5)
    private val recentPaceWindow = ArrayDeque<Pair<Long, Double>>(24) // (timestampMillis, cumulativeMeters)

    var startTimeMillis: Long = 0L
        private set
    var lastFixMillis: Long = 0L
        private set
    var movingDurationMs: Long = 0L
        private set
    var manualPausedDurationMs: Long = 0L
        private set
    var distanceMeters: Double = 0.0
        private set
    var elevationGainMeters: Double = 0.0
        private set
    var elevationLossMeters: Double = 0.0
        private set
    var maxSpeedMps: Double = 0.0
        private set
    var isManuallyPaused: Boolean = false
        private set
    var isAutoPaused: Boolean = false
        private set
    var latestAccuracyMeters: Float = 0f
        private set

    private var pauseStartedAtMillis: Long = 0L
    private var lastMovementMillis: Long = 0L
    private var referenceSmoothedEle: Double? = null

    // Split tracking state
    private var nextSplitTargetMeters: Double = 1000.0
    private var splitStartMovingMs: Long = 0L
    private var splitStartEleMeters: Double? = null
    private var splitHrSum: Long = 0L
    private var splitHrCount: Int = 0

    private var totalHrSum: Long = 0L
    private var totalHrCount: Int = 0
    var maxHeartRateBpm: Int = 0
        private set

    fun start(nowMillis: Long) {
        if (startTimeMillis == 0L) {
            startTimeMillis = nowMillis
            lastMovementMillis = nowMillis
        }
    }

    fun pauseManual(nowMillis: Long) {
        if (!isManuallyPaused) {
            isManuallyPaused = true
            isAutoPaused = false
            pauseStartedAtMillis = nowMillis
        }
    }

    fun resumeManual(nowMillis: Long) {
        if (isManuallyPaused) {
            if (pauseStartedAtMillis > 0L && nowMillis > pauseStartedAtMillis) {
                manualPausedDurationMs += (nowMillis - pauseStartedAtMillis)
            }
            isManuallyPaused = false
            pauseStartedAtMillis = 0L
            lastMovementMillis = nowMillis
            // Break segment continuity so distance isn't drawn straight across a paused teleport
            lastAcceptedForSegment = null
        }
    }

    private var lastAcceptedForSegment: CardioTrackPointDto? = null

    /**
     * Feeds a new GPS fix. Returns any newly completed 1 km split (for voice/haptic cues), or null.
     */
    fun onLocationSample(sample: RawGpsSample): CardioSplitDto? {
        latestAccuracyMeters = sample.accuracyMeters
        if (startTimeMillis == 0L) {
            start(sample.timestampMillis)
        }
        if (isManuallyPaused) return null

        // 1. Accuracy gate (stricter once locked, slightly permissive for very first fix)
        val maxAllowedAcc = if (acceptedPoints.isEmpty()) 55f else 38f
        if (sample.accuracyMeters > maxAllowedAcc) {
            checkAutoPauseTimeout(sample.timestampMillis)
            return null
        }

        val smoothedEle = sample.altitudeMeters?.let { rawEle ->
            if (altitudeWindow.size >= 5) altitudeWindow.removeFirst()
            altitudeWindow.addLast(rawEle)
            altitudeWindow.average()
        }

        if (sample.heartRateBpm > 0) {
            totalHrSum += sample.heartRateBpm
            totalHrCount++
            if (sample.heartRateBpm > maxHeartRateBpm) maxHeartRateBpm = sample.heartRateBpm
            splitHrSum += sample.heartRateBpm
            splitHrCount++
        }

        val prev = lastAcceptedForSegment
        if (prev == null) {
            val firstPt = CardioTrackPointDto(
                lat = sample.lat,
                lon = sample.lon,
                ele = smoothedEle,
                epochMillis = sample.timestampMillis,
                speedMps = sample.reportedSpeedMps ?: 0f,
                heartRateBpm = sample.heartRateBpm
            )
            acceptedPoints.add(firstPt)
            lastAcceptedForSegment = firstPt
            lastFixMillis = sample.timestampMillis
            lastMovementMillis = sample.timestampMillis
            if (referenceSmoothedEle == null && smoothedEle != null) {
                referenceSmoothedEle = smoothedEle
                splitStartEleMeters = smoothedEle
            }
            recentPaceWindow.addLast(sample.timestampMillis to distanceMeters)
            return null
        }

        val dtMs = sample.timestampMillis - prev.epochMillis
        if (dtMs <= 200L) return null

        val deltaMeters = CardioTrackEngine.haversineMeters(prev.lat, prev.lon, sample.lat, sample.lon)
        val dtSec = dtMs / 1000.0
        val impliedSpeedMps = deltaMeters / dtSec

        // 2. Reject impossible GPS speed spikes (multipath / canyon teleports)
        if (impliedSpeedMps > sportType.maxRealisticSpeedMps) {
            return null
        }

        // 3. Minimum horizontal movement threshold to suppress stationary starburst drift
        val minMoveThreshold = max(3.2, (sample.accuracyMeters * 0.30).toDouble().coerceAtMost(10.0))
        if (deltaMeters < minMoveThreshold) {
            checkAutoPauseTimeout(sample.timestampMillis)
            return null
        }

        // Valid movement detected
        val effectiveSpeedMps = if (sample.reportedSpeedMps != null && sample.reportedSpeedMps > 0.2f) {
            (impliedSpeedMps * 0.65 + sample.reportedSpeedMps * 0.35)
        } else {
            impliedSpeedMps
        }

        if (effectiveSpeedMps >= 0.45) {
            isAutoPaused = false
            lastMovementMillis = sample.timestampMillis
            // Cap single-step moving time gap to 45s in case GPS temporarily lost signal in a tunnel
            val creditedMovingMs = dtMs.coerceAtMost(45_000L)
            movingDurationMs += creditedMovingMs
        } else {
            checkAutoPauseTimeout(sample.timestampMillis)
            if (!autoPauseEnabled) {
                movingDurationMs += dtMs.coerceAtMost(15_000L)
            }
        }

        if (effectiveSpeedMps > maxSpeedMps) {
            maxSpeedMps = effectiveSpeedMps
        }

        // 4. Elevation hysteresis (3.0m deadband)
        if (smoothedEle != null) {
            val ref = referenceSmoothedEle
            if (ref == null) {
                referenceSmoothedEle = smoothedEle
                if (splitStartEleMeters == null) splitStartEleMeters = smoothedEle
            } else {
                val diff = smoothedEle - ref
                if (diff >= 3.0) {
                    elevationGainMeters += diff
                    referenceSmoothedEle = smoothedEle
                } else if (diff <= -3.0) {
                    elevationLossMeters += -diff
                    referenceSmoothedEle = smoothedEle
                }
            }
        }

        val prevDist = distanceMeters
        val prevMoving = movingDurationMs - (if (effectiveSpeedMps >= 0.45) dtMs.coerceAtMost(45_000L) else 0L)
        distanceMeters += deltaMeters

        val pt = CardioTrackPointDto(
            lat = sample.lat,
            lon = sample.lon,
            ele = smoothedEle,
            epochMillis = sample.timestampMillis,
            speedMps = effectiveSpeedMps.toFloat(),
            heartRateBpm = sample.heartRateBpm
        )
        acceptedPoints.add(pt)
        lastAcceptedForSegment = pt
        lastFixMillis = sample.timestampMillis

        recentPaceWindow.addLast(sample.timestampMillis to distanceMeters)
        while (recentPaceWindow.size > 2 &&
            sample.timestampMillis - recentPaceWindow.first().first > 22_000L
        ) {
            recentPaceWindow.removeFirst()
        }

        // 5. Check 1 km split boundary (with linear interpolation for sub-second split precision)
        var latestNewSplit: CardioSplitDto? = null
        while (distanceMeters >= nextSplitTargetMeters) {
            val fraction = if (deltaMeters > 0.01) {
                ((nextSplitTargetMeters - prevDist) / deltaMeters).coerceIn(0.0, 1.0)
            } else 1.0
            val movingAtSplit = prevMoving + ((movingDurationMs - prevMoving) * fraction).toLong()
            val splitDur = (movingAtSplit - splitStartMovingMs).coerceAtLeast(1_000L)
            val currentEle = smoothedEle ?: splitStartEleMeters ?: 0.0
            val eleDelta = currentEle - (splitStartEleMeters ?: currentEle)
            val splitHr = if (splitHrCount > 0) (splitHrSum / splitHrCount).toInt() else 0

            val split = CardioSplitDto(
                kmIndex = completedSplits.size + 1,
                durationMs = splitDur,
                distanceMeters = 1000.0,
                elevationDeltaMeters = eleDelta,
                avgHeartRateBpm = splitHr
            )
            completedSplits.add(split)
            latestNewSplit = split

            splitStartMovingMs = movingAtSplit
            splitStartEleMeters = currentEle
            splitHrSum = 0L
            splitHrCount = 0
            nextSplitTargetMeters += 1000.0
        }

        return latestNewSplit
    }

    fun onTimerTick(nowMillis: Long) {
        if (!isManuallyPaused && startTimeMillis > 0L) {
            checkAutoPauseTimeout(nowMillis)
        }
    }

    private fun checkAutoPauseTimeout(nowMillis: Long) {
        if (autoPauseEnabled && lastMovementMillis > 0L && nowMillis - lastMovementMillis >= 6_500L) {
            isAutoPaused = true
        }
    }

    fun currentElapsedMs(nowMillis: Long): Long {
        if (startTimeMillis == 0L) return 0L
        val activePause = if (isManuallyPaused && pauseStartedAtMillis > 0L) {
            (nowMillis - pauseStartedAtMillis).coerceAtLeast(0L)
        } else 0L
        return (nowMillis - startTimeMillis - manualPausedDurationMs - activePause).coerceAtLeast(movingDurationMs)
    }

    fun currentRollingSpeedMps(): Double {
        if (isManuallyPaused || isAutoPaused || recentPaceWindow.size < 2) return 0.0
        val first = recentPaceWindow.first()
        val last = recentPaceWindow.last()
        val dtSec = (last.first - first.first) / 1000.0
        val dMeters = last.second - first.second
        return if (dtSec >= 2.0 && dMeters >= 5.0) dMeters / dtSec else 0.0
    }

    fun avgHeartRateBpm(): Int = if (totalHrCount > 0) (totalHrSum / totalHrCount).toInt() else 0

    fun snapshotPoints(): List<CardioTrackPointDto> = acceptedPoints.toList()

    fun snapshotSplits(includePartialFinal: Boolean = false): List<CardioSplitDto> {
        val list = completedSplits.toMutableList()
        if (includePartialFinal) {
            val remainderMeters = distanceMeters - (completedSplits.size * 1000.0)
            if (remainderMeters >= 120.0) {
                val remDur = (movingDurationMs - splitStartMovingMs).coerceAtLeast(1_000L)
                val lastEle = acceptedPoints.lastOrNull()?.ele ?: splitStartEleMeters ?: 0.0
                val eleDelta = lastEle - (splitStartEleMeters ?: lastEle)
                val splitHr = if (splitHrCount > 0) (splitHrSum / splitHrCount).toInt() else 0
                list.add(
                    CardioSplitDto(
                        kmIndex = completedSplits.size + 1,
                        durationMs = remDur,
                        distanceMeters = remainderMeters,
                        elevationDeltaMeters = eleDelta,
                        avgHeartRateBpm = splitHr
                    )
                )
            }
        }
        return list
    }
}

object CardioTrackEngine {

    private const val EARTH_RADIUS_METERS = 6_371_008.8

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val pointsListType =
        Types.newParameterizedType(List::class.java, CardioTrackPointDto::class.java)
    private val splitsListType =
        Types.newParameterizedType(List::class.java, CardioSplitDto::class.java)

    private val pointsAdapter = moshi.adapter<List<CardioTrackPointDto>>(pointsListType)
    private val splitsAdapter = moshi.adapter<List<CardioSplitDto>>(splitsListType)

    fun encodePointsJson(points: List<CardioTrackPointDto>): String {
        val compact = if (points.size > 2_000) simplifyTrackPoints(points, epsilonMeters = 1.8) else points
        return pointsAdapter.toJson(compact)
    }

    fun decodePointsJson(json: String): List<CardioTrackPointDto> =
        if (json.isBlank() || json == "[]") emptyList()
        else runCatching { pointsAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    fun encodeSplitsJson(splits: List<CardioSplitDto>): String = splitsAdapter.toJson(splits)

    fun decodeSplitsJson(json: String): List<CardioSplitDto> =
        if (json.isBlank() || json == "[]") emptyList()
        else runCatching { splitsAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val sinLat = sin(dLat / 2.0)
        val sinLon = sin(dLon / 2.0)
        val a = sinLat * sinLat + cos(rLat1) * cos(rLat2) * sinLon * sinLon
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_METERS * c
    }

    /**
     * Ramer-Douglas-Peucker polyline simplification in local metric projection so large GPX routes stay fast.
     */
    fun simplifyTrackPoints(
        points: List<CardioTrackPointDto>,
        epsilonMeters: Double = 1.8
    ): List<CardioTrackPointDto> {
        if (points.size <= 3) return points
        val keep = BooleanArray(points.size)
        keep[0] = true
        keep[points.lastIndex] = true

        val stack = ArrayDeque<Pair<Int, Int>>()
        stack.push(0 to points.lastIndex)

        while (stack.isNotEmpty()) {
            val (startIdx, endIdx) = stack.pop()
            if (endIdx - startIdx <= 1) continue

            val pStart = points[startIdx]
            val pEnd = points[endIdx]
            var maxDist = 0.0
            var index = startIdx

            for (i in (startIdx + 1) until endIdx) {
                val d = perpendicularDistanceMeters(points[i], pStart, pEnd)
                if (d > maxDist) {
                    maxDist = d
                    index = i
                }
            }

            if (maxDist > epsilonMeters) {
                keep[index] = true
                stack.push(startIdx to index)
                stack.push(index to endIdx)
            }
        }

        val result = ArrayList<CardioTrackPointDto>(points.size / 2)
        for (i in points.indices) {
            if (keep[i]) result.add(points[i])
        }
        return result
    }

    private fun perpendicularDistanceMeters(
        pt: CardioTrackPointDto,
        lineStart: CardioTrackPointDto,
        lineEnd: CardioTrackPointDto
    ): Double {
        val cosLat = cos(Math.toRadians(lineStart.lat))
        val mPerDegLat = 111_132.0
        val mPerDegLon = 111_320.0 * cosLat

        val x = (pt.lon - lineStart.lon) * mPerDegLon
        val y = (pt.lat - lineStart.lat) * mPerDegLat
        val dx = (lineEnd.lon - lineStart.lon) * mPerDegLon
        val dy = (lineEnd.lat - lineStart.lat) * mPerDegLat

        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-6) return hypot(x, y)
        val t = ((x * dx + y * dy) / lenSq).coerceIn(0.0, 1.0)
        val projX = t * dx
        val projY = t * dy
        return hypot(x - projX, y - projY)
    }

    /**
     * Estimates active calories burned using speed-adjusted METs and body weight.
     */
    fun estimateCaloriesKcal(
        sport: CardioSportType,
        movingDurationMs: Long,
        distanceMeters: Double,
        weightKg: Double
    ): Int {
        if (movingDurationMs <= 0L || distanceMeters < 20.0) return 0
        val hours = movingDurationMs / 3_600_000.0
        val speedKmh = (distanceMeters / 1000.0) / hours.coerceAtLeast(0.001)
        val safeWeight = weightKg.coerceIn(35.0, 220.0)

        val met = when (sport) {
            CardioSportType.RUNNING -> when {
                speedKmh < 7.5 -> 7.0
                speedKmh < 9.5 -> 9.0
                speedKmh < 11.5 -> 11.0
                speedKmh < 13.5 -> 12.8
                else -> 14.5
            }
            CardioSportType.WALKING -> when {
                speedKmh < 4.0 -> 3.0
                speedKmh < 5.5 -> 3.8
                else -> 4.8
            }
            CardioSportType.HIKING -> 5.8
            CardioSportType.CYCLING -> when {
                speedKmh < 16.0 -> 5.5
                speedKmh < 22.0 -> 7.8
                speedKmh < 28.0 -> 10.0
                else -> 12.0
            }
        }
        return (met * safeWeight * hours).roundToInt().coerceAtLeast(1)
    }

    /**
     * Estimates steps from distance & cadence heuristics when recording GPS directly on phone.
     */
    fun estimateStepsFromDistance(sport: CardioSportType, distanceMeters: Double): Int {
        if (sport == CardioSportType.CYCLING || distanceMeters <= 0.0) return 0
        val strideMeters = when (sport) {
            CardioSportType.RUNNING -> 0.96
            CardioSportType.WALKING -> 0.74
            CardioSportType.HIKING -> 0.70
            CardioSportType.CYCLING -> 0.0
        }
        return if (strideMeters > 0.0) (distanceMeters / strideMeters).roundToInt() else 0
    }

    fun defaultActivityTitle(sport: CardioSportType, startTimeMillis: Long): String {
        val hour = Instant.ofEpochMilli(startTimeMillis)
            .atZone(ZoneId.systemDefault())
            .hour
        val period = when (hour) {
            in 5..11 -> "matinal"
            in 12..15 -> "de mediodía"
            in 16..20 -> "vespertina"
            else -> "nocturna"
        }
        return "${sport.defaultTitlePrefixEs} $period"
    }

    /**
     * Exports a CardioActivityEntity and its track points to standard GPX 1.1 XML
     * (compatible with Strava, OpenTracks, Garmin, Komoot, Wikiloc, Mi Fitness).
     */
    fun exportToGpx11(
        activity: CardioActivityEntity,
        points: List<CardioTrackPointDto> = decodePointsJson(activity.trackPointsJson)
    ): String {
        val sport = CardioSportType.fromName(activity.sportType)
        val startIso = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(activity.startTimeMillis))
        val escapedTitle = escapeXml(activity.title)
        val escapedDesc = escapeXml(activity.notes)

        return buildString(points.size * 110 + 512) {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine(
                """<gpx version="1.1" creator="Nexus Prime Cardio" """ +
                    """xmlns="http://www.topografix.com/GPX/1/1" """ +
                    """xmlns:gpxtpx="http://www.garmin.com/xmlschemas/TrackPointExtension/v1">"""
            )
            appendLine("  <metadata>")
            appendLine("    <name>$escapedTitle</name>")
            if (escapedDesc.isNotBlank()) {
                appendLine("    <desc>$escapedDesc</desc>")
            }
            appendLine("    <time>$startIso</time>")
            appendLine("  </metadata>")
            appendLine("  <trk>")
            appendLine("    <name>$escapedTitle</name>")
            appendLine("    <type>${sport.gpxType}</type>")
            appendLine("    <trkseg>")
            for (pt in points) {
                val latStr = String.format(Locale.US, "%.6f", pt.lat)
                val lonStr = String.format(Locale.US, "%.6f", pt.lon)
                append("      <trkpt lat=\"$latStr\" lon=\"$lonStr\">")
                if (pt.ele != null) {
                    append("<ele>${String.format(Locale.US, "%.1f", pt.ele)}</ele>")
                }
                if (pt.epochMillis > 0L) {
                    val tIso = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(pt.epochMillis))
                    append("<time>$tIso</time>")
                }
                if (pt.heartRateBpm > 0) {
                    append("<extensions><gpxtpx:TrackPointExtension><gpxtpx:hr>${pt.heartRateBpm}</gpxtpx:hr></gpxtpx:TrackPointExtension></extensions>")
                }
                appendLine("</trkpt>")
            }
            appendLine("    </trkseg>")
            appendLine("  </trk>")
            append("</gpx>")
        }
    }

    /**
     * Parses a GPX 1.0/1.1 XML file (from Strava, OpenTracks, Mi Fitness, Garmin, etc.)
     * and reconstructs smoothed distance, elevation, splits, and pace metrics.
     */
    fun parseGpxXml(rawXml: String, fallbackSport: CardioSportType = CardioSportType.RUNNING): Result<GpxImportSummary> =
        runCatching {
            val nameMatch = Regex("""<name>\s*(?:<!\[CDATA\[)?(.*?)(?:]]>\s*)?</name>""", RegexOption.DOT_MATCHES_ALL)
                .find(rawXml)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val typeMatch = Regex("""<type>\s*(.*?)\s*</type>""", RegexOption.IGNORE_CASE)
                .find(rawXml)?.groupValues?.getOrNull(1)?.trim().orEmpty()

            val detectedSport = when {
                typeMatch.contains("walk", ignoreCase = true) || typeMatch.contains("camin", ignoreCase = true) -> CardioSportType.WALKING
                typeMatch.contains("cycl", ignoreCase = true) || typeMatch.contains("bik", ignoreCase = true) || typeMatch.contains("ride", ignoreCase = true) -> CardioSportType.CYCLING
                typeMatch.contains("hik", ignoreCase = true) || typeMatch.contains("trail", ignoreCase = true) -> CardioSportType.HIKING
                typeMatch.contains("run", ignoreCase = true) || typeMatch.contains("carr", ignoreCase = true) -> CardioSportType.RUNNING
                else -> fallbackSport
            }

            val ptRegex = Regex(
                """<(?:trkpt|rtept)\b([^>]*)>(.*?)</(?:trkpt|rtept)>|<(?:trkpt|rtept)\b([^>]*)/?>""",
                setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
            )
            val latRegex = Regex("""lat\s*=\s*["']([-+]?[0-9]*\.?[0-9]+)["']""", RegexOption.IGNORE_CASE)
            val lonRegex = Regex("""lon\s*=\s*["']([-+]?[0-9]*\.?[0-9]+)["']""", RegexOption.IGNORE_CASE)
            val eleRegex = Regex("""<ele>\s*([-+]?[0-9]*\.?[0-9]+)\s*</ele>""", RegexOption.IGNORE_CASE)
            val timeRegex = Regex("""<time>\s*([^<]+?)\s*</time>""", RegexOption.IGNORE_CASE)
            val hrRegex = Regex("""<(?:gpxtpx:hr|ns3:hr|hr)>\s*([0-9]+)\s*</(?:gpxtpx:hr|ns3:hr|hr)>""", RegexOption.IGNORE_CASE)

            val accumulator = CardioLiveSessionAccumulator(
                sportType = detectedSport,
                autoPauseEnabled = true
            )

            var syntheticClock = System.currentTimeMillis() - 3_600_000L
            var parsedCount = 0

            for (match in ptRegex.findAll(rawXml)) {
                val attrs = match.groupValues[1].ifBlank { match.groupValues[3] }
                val body = match.groupValues[2]

                val lat = latRegex.find(attrs)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: continue
                val lon = lonRegex.find(attrs)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: continue
                val ele = eleRegex.find(body)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                val timeStr = timeRegex.find(body)?.groupValues?.getOrNull(1)?.trim()
                val hr = hrRegex.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

                val epochMs = if (!timeStr.isNullOrBlank()) {
                    runCatching { Instant.parse(timeStr).toEpochMilli() }.getOrElse {
                        syntheticClock += 4_000L
                        syntheticClock
                    }
                } else {
                    syntheticClock += 4_000L
                    syntheticClock
                }

                accumulator.onLocationSample(
                    RawGpsSample(
                        lat = lat,
                        lon = lon,
                        altitudeMeters = ele,
                        accuracyMeters = 4f,
                        timestampMillis = epochMs,
                        heartRateBpm = hr
                    )
                )
                parsedCount++
            }

            val pts = accumulator.snapshotPoints()
            if (parsedCount < 2 || pts.isEmpty()) {
                error("El archivo GPX no contiene suficientes coordenadas válidas.")
            }

            val startMs = pts.first().epochMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
            val endMs = pts.last().epochMillis.takeIf { it >= startMs } ?: startMs
            val elapsedMs = (endMs - startMs).coerceAtLeast(accumulator.movingDurationMs)
            val movingMs = accumulator.movingDurationMs.takeIf { it > 0L } ?: elapsedMs.coerceAtLeast(1_000L)

            GpxImportSummary(
                title = unescapeXml(nameMatch).ifBlank { defaultActivityTitle(detectedSport, startMs) },
                sportType = detectedSport,
                startTimeMillis = startMs,
                endTimeMillis = endMs,
                movingDurationMs = movingMs,
                elapsedDurationMs = elapsedMs,
                distanceMeters = accumulator.distanceMeters,
                elevationGainMeters = accumulator.elevationGainMeters,
                elevationLossMeters = accumulator.elevationLossMeters,
                maxSpeedMps = accumulator.maxSpeedMps,
                avgHeartRateBpm = accumulator.avgHeartRateBpm(),
                maxHeartRateBpm = accumulator.maxHeartRateBpm,
                points = pts,
                splits = accumulator.snapshotSplits(includePartialFinal = true)
            )
        }

    fun computePersonalRecords(
        activities: List<CardioActivityEntity>,
        dailySteps: List<CardioDailyStepsEntity>
    ): CardioPersonalRecords {
        var best1KmSec: Int? = null
        var best1KmTitle = ""
        var best5KmMs: Long? = null
        var best5KmTitle = ""
        var best10KmMs: Long? = null
        var best10KmTitle = ""
        var longestMeters = 0.0
        var longestTitle = ""
        var maxEleGain = 0.0
        var maxEleTitle = ""

        for (act in activities) {
            if (act.distanceMeters > longestMeters) {
                longestMeters = act.distanceMeters
                longestTitle = act.title
            }
            if (act.elevationGainMeters > maxEleGain) {
                maxEleGain = act.elevationGainMeters
                maxEleTitle = act.title
            }

            val sport = CardioSportType.fromName(act.sportType)
            if (sport == CardioSportType.RUNNING || sport == CardioSportType.WALKING) {
                val splits = decodeSplitsJson(act.splitsJson)
                for (sp in splits) {
                    if (sp.distanceMeters >= 980.0 && sp.durationMs > 90_000L) {
                        val sec = (sp.durationMs / 1000L).toInt()
                        if (best1KmSec == null || sec < best1KmSec) {
                            best1KmSec = sec
                            best1KmTitle = act.title
                        }
                    }
                }
                if (best1KmSec == null && act.distanceMeters >= 1000.0 && act.movingDurationMs > 0L) {
                    val avgSecPerKm = ((act.movingDurationMs / 1000.0) / (act.distanceMeters / 1000.0)).roundToInt()
                    if (avgSecPerKm > 90) {
                        best1KmSec = avgSecPerKm
                        best1KmTitle = act.title
                    }
                }

                if (act.distanceMeters >= 5_000.0 && act.movingDurationMs > 0L) {
                    val est5kMs = ((act.movingDurationMs.toDouble() / act.distanceMeters) * 5_000.0).toLong()
                    if (best5KmMs == null || est5kMs < best5KmMs) {
                        best5KmMs = est5kMs
                        best5KmTitle = act.title
                    }
                }

                if (act.distanceMeters >= 10_000.0 && act.movingDurationMs > 0L) {
                    val est10kMs = ((act.movingDurationMs.toDouble() / act.distanceMeters) * 10_000.0).toLong()
                    if (best10KmMs == null || est10kMs < best10KmMs) {
                        best10KmMs = est10kMs
                        best10KmTitle = act.title
                    }
                }
            }
        }

        val topStepDay = dailySteps.maxByOrNull { it.stepsCount }

        return CardioPersonalRecords(
            fastest1KmSec = best1KmSec,
            fastest1KmTitle = best1KmTitle,
            fastest5KmMs = best5KmMs,
            fastest5KmTitle = best5KmTitle,
            fastest10KmMs = best10KmMs,
            fastest10KmTitle = best10KmTitle,
            longestDistanceMeters = longestMeters,
            longestDistanceTitle = longestTitle,
            maxElevationGainMeters = maxEleGain,
            maxElevationTitle = maxEleTitle,
            bestDailySteps = topStepDay?.stepsCount ?: 0,
            bestDailyStepsDateIso = topStepDay?.dateIso.orEmpty()
        )
    }

    // --- Display Formatters ---

    fun formatDistanceKm(meters: Double): String {
        val km = (meters.coerceAtLeast(0.0)) / 1000.0
        return String.format(Locale.forLanguageTag("es-ES"), "%.2f km", km)
    }

    fun formatDistanceKmValueOnly(meters: Double): String {
        val km = (meters.coerceAtLeast(0.0)) / 1000.0
        return String.format(Locale.forLanguageTag("es-ES"), "%.2f", km)
    }

    fun formatSteps(steps: Int): String =
        String.format(Locale.forLanguageTag("es-ES"), "%,d", steps.coerceAtLeast(0))

    fun formatChrono(durationMs: Long): String {
        val totalSec = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
        val hours = totalSec / 3600
        val minutes = (totalSec % 3600) / 60
        val seconds = totalSec % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatPaceMinPerKm(durationMs: Long, distanceMeters: Double): String {
        if (distanceMeters < 15.0 || durationMs <= 0L) return "—:— /km"
        val secPerKm = ((durationMs / 1000.0) / (distanceMeters / 1000.0)).roundToInt()
        if (secPerKm <= 0 || secPerKm > 3_600) return "—:— /km"
        val min = secPerKm / 60
        val sec = secPerKm % 60
        return String.format(Locale.US, "%d:%02d /km", min, sec)
    }

    fun formatPaceFromSpeedMps(speedMps: Double): String {
        if (speedMps < 0.35) return "—:— /km"
        val secPerKm = (1000.0 / speedMps).roundToInt()
        if (secPerKm <= 0 || secPerKm > 3_600) return "—:— /km"
        val min = secPerKm / 60
        val sec = secPerKm % 60
        return String.format(Locale.US, "%d:%02d /km", min, sec)
    }

    fun formatPaceSecondsOnly(secPerKm: Int): String {
        val min = secPerKm / 60
        val sec = secPerKm % 60
        return String.format(Locale.US, "%d:%02d /km", min, sec)
    }

    fun formatSpeedKmh(durationMs: Long, distanceMeters: Double): String {
        if (durationMs <= 0L || distanceMeters < 5.0) return "0,0 km/h"
        val kmh = (distanceMeters / 1000.0) / (durationMs / 3_600_000.0)
        return String.format(Locale.forLanguageTag("es-ES"), "%.1f km/h", kmh)
    }

    fun epochToLocalDateIso(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate().toString()

    fun currentWeekMondayIso(todayIso: String): String {
        val date = runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() }
        val daysSinceMonday = date.dayOfWeek.value - 1
        return date.minusDays(daysSinceMonday.toLong()).toString()
    }

    private fun escapeXml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun unescapeXml(raw: String): String = raw
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
}
