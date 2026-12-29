package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.LostItemEntity
import com.example.model.CampusZones
import com.example.model.UrgencyLevel
import com.example.model.formatAlertScope
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfAiTealBorder
import com.example.ui.theme.QfElectricAmber
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfUrgentRed
import com.example.ui.theme.QfZincTextSecondary
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

private const val DEFAULT_MAP_ZOOM = 16.5
private const val MIN_MAP_ZOOM = 14.0
private const val MAX_MAP_ZOOM = 20.0
private const val COMPACT_MAP_HEIGHT_DP = 260
private const val EXPANDED_MAP_HEIGHT_DP = 460

private val SWVSM_CAMPUS_CENTER = GeoPoint(
    CampusZones.campusCenter.latitude,
    CampusZones.campusCenter.longitude,
)

/**
 * Configures osmdroid's user agent and app-private tile cache before any MapView loads tiles.
 */
fun configureOsmdroid(context: Context) {
    val appContext = context.applicationContext
    val config = Configuration.getInstance()
    val basePath = File(appContext.cacheDir, "osmdroid")
    val tileCache = File(basePath, "tiles")
    if (!tileCache.exists()) {
        tileCache.mkdirs()
    }
    config.osmdroidBasePath = basePath
    config.osmdroidTileCache = tileCache
    config.userAgentValue = appContext.packageName
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun SwvsmCampusMap(
    items: List<LostItemEntity>,
    highPriorityCount: Int,
    campusWideCount: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val mapHeight by animateDpAsState(
        targetValue = if (isExpanded) EXPANDED_MAP_HEIGHT_DP.dp else COMPACT_MAP_HEIGHT_DP.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "campus_map_height",
    )

    val activeCount = items.size
    val statusLabel = when (activeCount) {
        0 -> "SWVSM Live Map • 0 Active Reports"
        1 -> "SWVSM Live Map • 1 Active Report"
        else -> "SWVSM Live Map • $activeCount Active Reports"
    }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    if (!isInPreview) {
        DisposableEffect(lifecycleOwner, mapViewRef) {
            val view = mapViewRef ?: return@DisposableEffect onDispose { }
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> view.onResume()
                    Lifecycle.Event.ON_PAUSE -> view.onPause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                view.onResume()
            }
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                view.onPause()
                view.onDetach()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(mapHeight)
            .neoShadow(offset = 2.dp, color = QfObsidian, cornerRadius = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, QfObsidian.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .background(Color(0xFFE9EEF3))
            .testTag("swvsm_campus_map"),
    ) {
        if (isInPreview) {
            CampusMapPreviewCanvas(modifier = Modifier.fillMaxSize())
        } else {
            val standardPin = remember(context) { createPinDrawable(context, urgent = false) }
            val urgentPin = remember(context) { createPinDrawable(context, urgent = true) }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    configureOsmdroid(ctx)
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        isTilesScaledToDpi = true
                        isHorizontalMapRepetitionEnabled = false
                        isVerticalMapRepetitionEnabled = false
                        minZoomLevel = MIN_MAP_ZOOM
                        maxZoomLevel = MAX_MAP_ZOOM
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        controller.setZoom(DEFAULT_MAP_ZOOM)
                        controller.setCenter(SWVSM_CAMPUS_CENTER)

                        // Prevent parent LazyColumn from stealing touch pan / pinch-to-zoom gestures.
                        setOnTouchListener { v, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN,
                                MotionEvent.ACTION_MOVE,
                                MotionEvent.ACTION_POINTER_DOWN -> {
                                    v.parent?.requestDisallowInterceptTouchEvent(true)
                                }

                                MotionEvent.ACTION_UP,
                                MotionEvent.ACTION_CANCEL -> {
                                    v.parent?.requestDisallowInterceptTouchEvent(false)
                                }
                            }
                            false
                        }
                        mapViewRef = this
                    }
                },
                update = { mapView ->
                    updateReportOverlays(
                        mapView = mapView,
                        items = items,
                        standardPin = standardPin,
                        urgentPin = urgentPin,
                    )
                },
            )
        }

        // Top overlay: live status pill (+ compact urgent/wide breakdown when reports exist)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = QfObsidian.copy(alpha = 0.90f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Radar,
                        contentDescription = null,
                        tint = QfAiTealBorder,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp,
                        ),
                        color = QfSurfaceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (activeCount > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusStatChip(
                        label = "URGENT",
                        value = highPriorityCount.toString(),
                        accentColor = QfUrgentRed,
                    )
                    if (campusWideCount > 0) {
                        StatusStatChip(
                            label = "WIDE",
                            value = campusWideCount.toString(),
                            accentColor = QfElectricAmber,
                        )
                    }
                }
            }
        }

        // Bottom overlay row: recenter & expand controls + OSM attribution
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable {
                            mapViewRef?.controller?.animateTo(
                                SWVSM_CAMPUS_CENTER,
                                DEFAULT_MAP_ZOOM,
                                400L,
                            )
                        }
                        .testTag("map_recenter_button"),
                    shape = CircleShape,
                    color = QfSurfaceWhite.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, QfObsidian.copy(alpha = 0.14f)),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "Recenter on SWVSM campus",
                            tint = QfObsidian,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { isExpanded = !isExpanded }
                        .testTag("map_expand_toggle"),
                    shape = RoundedCornerShape(8.dp),
                    color = QfSurfaceWhite.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, QfObsidian.copy(alpha = 0.14f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isExpanded) {
                                Icons.Filled.CloseFullscreen
                            } else {
                                Icons.Filled.OpenInFull
                            },
                            contentDescription = if (isExpanded) "Collapse map" else "Expand map",
                            tint = QfObsidian,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (isExpanded) "Collapse" else "Expand Map",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = QfObsidian,
                            maxLines = 1,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = QfSurfaceWhite.copy(alpha = 0.88f),
            ) {
                Text(
                    text = "© OpenStreetMap",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = QfZincTextSecondary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
        }
    }
}

private fun updateReportOverlays(
    mapView: MapView,
    items: List<LostItemEntity>,
    standardPin: Drawable,
    urgentPin: Drawable,
) {
    val zonedItems = items.filter { !it.isCampusWide && !it.campusZone.isNullOrBlank() }
    val overlayKey = zonedItems.map {
        "${it.id}:${it.campusZone}:${it.radiusMeters}:${it.urgency}:${it.name}:${it.identifiableTrait}"
    }
    if (mapView.tag == overlayKey) return
    mapView.tag = overlayKey

    mapView.overlays.clear()

    val seenPerZone = mutableMapOf<String, Int>()
    val circles = mutableListOf<Polygon>()
    val markers = mutableListOf<Marker>()

    zonedItems.forEach { item ->
        val zoneKey = item.campusZone!!.trim()
        val base = CampusZones.coordinatesFor(zoneKey)
        val duplicateIndex = seenPerZone.getOrDefault(zoneKey, 0)
        seenPerZone[zoneKey] = duplicateIndex + 1

        // Slight radial jitter when multiple reports share the same campus zone.
        val point = if (duplicateIndex == 0) {
            GeoPoint(base.latitude, base.longitude)
        } else {
            val angle = duplicateIndex * 2.1
            val delta = 0.00014 * ((duplicateIndex + 1) / 2)
            GeoPoint(
                base.latitude + sin(angle) * delta,
                base.longitude + cos(angle) * delta,
            )
        }

        val radiusMeters = (item.radiusMeters ?: 200).coerceIn(50, 500).toDouble()

        circles.add(
            Polygon(mapView).apply {
                points = Polygon.pointsAsCircle(point, radiusMeters)
                fillPaint.color = AndroidColor.argb(46, 15, 118, 110) // translucent teal fill
                outlinePaint.color = AndroidColor.argb(200, 15, 118, 110) // crisp teal outline
                outlinePaint.strokeWidth = 3f
                title = item.name
                snippet = formatAlertScope(item.isCampusWide, item.campusZone, item.radiusMeters)
            }
        )

        val isUrgent = item.urgencyEnum == UrgencyLevel.HIGH
        markers.add(
            Marker(mapView).apply {
                position = point
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = if (isUrgent) urgentPin else standardPin
                title = item.name
                snippet = "$zoneKey • Within ${radiusMeters.toInt()}m • ${item.identifiableTrait}"
            }
        )
    }

    // Draw all radius circles underneath all pins so pins stay crisp and tappable.
    mapView.overlays.addAll(circles)
    mapView.overlays.addAll(markers)
    mapView.invalidate()
}

private fun createPinDrawable(context: Context, urgent: Boolean): Drawable {
    val density = context.resources.displayMetrics.density
    val widthPx = (30f * density).toInt()
    val heightPx = (38f * density).toInt()
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)

    val cx = widthPx / 2f
    val circleRadius = widthPx * 0.42f
    val circleCy = circleRadius + 2f * density
    val tipY = heightPx - 2f * density

    val fillColor = if (urgent) {
        AndroidColor.rgb(220, 38, 38) // QfUrgentRed
    } else {
        AndroidColor.rgb(15, 118, 110) // QfAiTeal
    }

    val pinPath = Path().apply {
        addCircle(cx, circleCy, circleRadius, Path.Direction.CW)
        moveTo(cx - circleRadius * 0.65f, circleCy + circleRadius * 0.55f)
        lineTo(cx, tipY)
        lineTo(cx + circleRadius * 0.65f, circleCy + circleRadius * 0.55f)
        close()
    }

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        strokeJoin = Paint.Join.ROUND
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    val innerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }

    canvas.drawPath(pinPath, fillPaint)
    canvas.drawPath(pinPath, borderPaint)
    canvas.drawCircle(cx, circleCy, circleRadius * 0.34f, innerDotPaint)

    return BitmapDrawable(context.resources, bitmap)
}

@Composable
private fun CampusMapPreviewCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.background(Color(0xFFEEF3F7))) {
        val step = 36.dp.toPx()
        var x = 0f
        while (x <= size.width) {
            drawLine(
                color = Color(0xFFDCE5EC),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f,
            )
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(
                color = Color(0xFFDCE5EC),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
            y += step
        }
        // Subtle stylized campus roads & central SWVSM radar ring for preview only
        drawLine(
            color = Color.White,
            start = Offset(0f, size.height * 0.56f),
            end = Offset(size.width, size.height * 0.44f),
            strokeWidth = 10.dp.toPx(),
        )
        drawLine(
            color = Color.White,
            start = Offset(size.width * 0.38f, 0f),
            end = Offset(size.width * 0.58f, size.height),
            strokeWidth = 8.dp.toPx(),
        )
        drawCircle(
            color = QfAiTeal.copy(alpha = 0.14f),
            radius = size.minDimension * 0.28f,
            center = Offset(size.width * 0.5f, size.height * 0.52f),
        )
        drawCircle(
            color = QfAiTeal,
            radius = 6.dp.toPx(),
            center = Offset(size.width * 0.5f, size.height * 0.52f),
        )
    }
}
