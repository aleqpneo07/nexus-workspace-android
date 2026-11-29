package dev.quintero.nexus.feature.cardio

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.quintero.nexus.core.design.ArcReactorCyan
import dev.quintero.nexus.core.design.CardioOrangeSoft
import dev.quintero.nexus.core.design.DoomEmerald
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.StarkGold
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polyline
import java.io.File

private object OsmRuntimeInitializer {
    @Volatile
    private var initialized = false

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            val baseDir = File(appCtx.cacheDir, "osmdroid").apply { mkdirs() }
            val tileDir = File(baseDir, "tiles").apply { mkdirs() }
            Configuration.getInstance().apply {
                userAgentValue = appCtx.packageName
                osmdroidBasePath = baseDir
                osmdroidTileCache = tileDir
            }
            initialized = true
        }
    }
}

/**
 * Interactive Dark-Mode OpenStreetMap view (Stark x Doom nocturnal street filter)
 * with glowing Strava-style route polyline, Start/Finish pins, and live GPS tracking dot.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun CardioDarkOsmMap(
    points: List<CardioTrackPointDto>,
    currentLat: Double?,
    currentLon: Double?,
    followCurrentLocation: Boolean,
    fitRouteBounds: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    remember(context) {
        OsmRuntimeInitializer.ensureInitialized(context)
        true
    }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.5
            maxZoomLevel = 20.5
            controller.setZoom(16.2)

            // Default fallback center (Huelva / Iberian Peninsula) until GPS fix arrives
            controller.setCenter(GeoPoint(37.2614, -6.9447))

            // Nocturnal dark slate filter for standard OSM tiles
            val nocturnalMatrix = ColorMatrix(
                floatArrayOf(
                    -0.82f, 0f, 0f, 0f, 224f,
                    0f, -0.80f, 0f, 0f, 228f,
                    0f, 0f, -0.73f, 0f, 238f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(nocturnalMatrix))
            overlayManager.tilesOverlay.loadingBackgroundColor = android.graphics.Color.parseColor("#0D0F14")
            overlayManager.tilesOverlay.loadingLineColor = android.graphics.Color.parseColor("#1E2536")

            // Prevent parent LazyColumn/BottomSheet from stealing map pan/pinch gestures
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Box(modifier = modifier.background(NightBgDeep)) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                view.overlays.clear()

                val geoPoints = points.map { GeoPoint(it.lat, it.lon) }

                if (geoPoints.size >= 2) {
                    // Outer neon glow
                    val glowLine = Polyline(view).apply {
                        setPoints(geoPoints)
                        outlinePaint.color = android.graphics.Color.argb(85, 255, 122, 69)
                        outlinePaint.strokeWidth = 18f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        outlinePaint.isAntiAlias = true
                    }
                    // Inner crisp Strava-orange core
                    val coreLine = Polyline(view).apply {
                        setPoints(geoPoints)
                        outlinePaint.color = android.graphics.Color.rgb(255, 122, 69)
                        outlinePaint.strokeWidth = 8.5f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        outlinePaint.isAntiAlias = true
                    }
                    view.overlays.add(glowLine)
                    view.overlays.add(coreLine)
                }

                // Custom Canvas Tactical Pin Overlay for Start, Finish, and Current GPS dot
                val pinsOverlay = object : Overlay() {
                    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 4f
                        color = android.graphics.Color.WHITE
                    }

                    override fun draw(canvas: android.graphics.Canvas, osmv: MapView, shadow: Boolean) {
                        if (shadow) return
                        val proj = osmv.projection
                        val screenPt = android.graphics.Point()

                        if (geoPoints.isNotEmpty()) {
                            // Start marker (Doom Emerald)
                            proj.toPixels(geoPoints.first(), screenPt)
                            fillPaint.color = android.graphics.Color.rgb(42, 214, 122)
                            canvas.drawCircle(screenPt.x.toFloat(), screenPt.y.toFloat(), 11f, fillPaint)
                            canvas.drawCircle(screenPt.x.toFloat(), screenPt.y.toFloat(), 11f, strokePaint)

                            if (geoPoints.size >= 2 && !followCurrentLocation) {
                                // Finish marker (Stark Gold)
                                proj.toPixels(geoPoints.last(), screenPt)
                                fillPaint.color = android.graphics.Color.rgb(240, 185, 73)
                                canvas.drawCircle(screenPt.x.toFloat(), screenPt.y.toFloat(), 12f, fillPaint)
                                canvas.drawCircle(screenPt.x.toFloat(), screenPt.y.toFloat(), 12f, strokePaint)
                            }
                        }

                        if (currentLat != null && currentLon != null) {
                            proj.toPixels(GeoPoint(currentLat, currentLon), screenPt)
                            fillPaint.color = android.graphics.Color.argb(70, 56, 189, 248)
                            canvas.drawCircle(screenPt.x.toFloat(), screenPt.y.toFloat(), 24f, fillPaint)
                            fillPaint.color = android.graphics.Color.rgb(56, 189, 248)
                            canvas.drawCircle(screenPt.x.toFloat(), screenPt.y.toFloat(), 11f, fillPaint)
                            canvas.drawCircle(screenPt.x.toFloat(), screenPt.y.toFloat(), 11f, strokePaint)
                        }
                    }
                }
                view.overlays.add(pinsOverlay)

                if (fitRouteBounds && geoPoints.size >= 2) {
                    val minLat = geoPoints.minOf { it.latitude }
                    val maxLat = geoPoints.maxOf { it.latitude }
                    val minLon = geoPoints.minOf { it.longitude }
                    val maxLon = geoPoints.maxOf { it.longitude }
                    if ((maxLat - minLat) > 0.00025 || (maxLon - minLon) > 0.00025) {
                        val box = BoundingBox(maxLat, maxLon, minLat, minLon)
                        view.post {
                            runCatching { view.zoomToBoundingBox(box, false, 68) }
                        }
                    } else {
                        view.controller.setCenter(geoPoints.first())
                        view.controller.setZoom(17.0)
                    }
                } else if (followCurrentLocation && currentLat != null && currentLon != null) {
                    view.controller.animateTo(GeoPoint(currentLat, currentLon))
                    if (view.zoomLevelDouble < 15.0) {
                        view.controller.setZoom(16.8)
                    }
                } else if (currentLat != null && currentLon != null && geoPoints.isEmpty()) {
                    view.controller.setCenter(GeoPoint(currentLat, currentLon))
                }

                view.invalidate()
            }
        )
    }
}

/**
 * Lightweight vector polyline preview rendered directly on Strava-style feed cards (60fps scrolling).
 */
@Composable
fun CardioMiniRouteThumbnail(
    points: List<CardioTrackPointDto>,
    accentColor: Color = CardioOrangeSoft,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2 || size.width <= 4f || size.height <= 4f) return@Canvas

        val minLat = points.minOf { it.lat }
        val maxLat = points.maxOf { it.lat }
        val minLon = points.minOf { it.lon }
        val maxLon = points.maxOf { it.lon }

        val latSpan = (maxLat - minLat).coerceAtLeast(0.00015)
        val lonSpan = (maxLon - minLon).coerceAtLeast(0.00015)

        val pad = 10f
        val availW = (size.width - pad * 2f).coerceAtLeast(4f)
        val availH = (size.height - pad * 2f).coerceAtLeast(4f)

        val scaleX = availW / lonSpan
        val scaleY = availH / latSpan
        val scale = minOf(scaleX, scaleY)

        val usedW = (lonSpan * scale).toFloat()
        val usedH = (latSpan * scale).toFloat()
        val offsetX = (size.width - usedW) / 2f
        val offsetY = (size.height - usedH) / 2f

        fun toScreen(pt: CardioTrackPointDto): Offset {
            val x = offsetX + ((pt.lon - minLon) * scale).toFloat()
            val y = offsetY + ((maxLat - pt.lat) * scale).toFloat()
            return Offset(x, y)
        }

        val path = Path()
        val first = toScreen(points.first())
        path.moveTo(first.x, first.y)
        for (i in 1 until points.size) {
            val p = toScreen(points[i])
            path.lineTo(p.x, p.y)
        }

        // Glow + crisp line
        drawPath(
            path = path,
            color = accentColor.copy(alpha = 0.28f),
            style = Stroke(width = 7.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = accentColor,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val last = toScreen(points.last())
        drawCircle(color = DoomEmerald, radius = 4.2f, center = first)
        drawCircle(color = StarkGold, radius = 4.2f, center = last)
    }
}

/**
 * Elevation profile area chart rendered inside the Activity Detail sheet.
 */
@Composable
fun CardioElevationProfileChart(
    points: List<CardioTrackPointDto>,
    modifier: Modifier = Modifier
) {
    val elevations = remember(points) {
        points.mapNotNull { it.ele }
    }
    Canvas(modifier = modifier) {
        if (elevations.size < 3 || size.width <= 8f || size.height <= 8f) return@Canvas
        val minEle = elevations.minOrNull() ?: 0.0
        val maxEle = elevations.maxOrNull() ?: 0.0
        val span = (maxEle - minEle).coerceAtLeast(8.0)

        val padTop = 8f
        val padBottom = 8f
        val h = (size.height - padTop - padBottom).coerceAtLeast(4f)
        val stepX = size.width / (elevations.size - 1).toFloat()

        val linePath = Path()
        val fillPath = Path()

        elevations.forEachIndexed { idx, ele ->
            val x = idx * stepX
            val norm = ((ele - minEle) / span).toFloat().coerceIn(0f, 1f)
            val y = padTop + h * (1f - norm)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(ArcReactorCyan.copy(alpha = 0.35f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = ArcReactorCyan,
            style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
