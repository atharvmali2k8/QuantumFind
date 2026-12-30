package com.example.ui.components

import android.annotation.SuppressLint
import android.util.Log
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import com.example.model.formatZoneWithSubLocation
import com.example.ui.theme.QfAiTeal
import com.example.ui.theme.QfAiTealBorder
import com.example.ui.theme.QfElectricAmber
import com.example.ui.theme.QfObsidian
import com.example.ui.theme.QfSurfaceWhite
import com.example.ui.theme.QfUrgentRed
import com.example.ui.theme.QfZincTextSecondary
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.math.cos
import kotlin.math.sin

private const val TAG = "SwvsmCampusMap"
private const val DEFAULT_MAP_ZOOM = 16
private const val COMPACT_MAP_HEIGHT_DP = 240
private const val EXPANDED_MAP_HEIGHT_DP = 420
private const val LEAFLET_BASE_URL = "https://quantumfind.app/"
private const val DESKTOP_CHROME_UA =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

private class MapSyncState(
    var lastMode: String? = null,
    var lastReportsJson: String? = null,
)

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun SwvsmCampusMap(
    items: List<LostItemEntity>,
    highPriorityCount: Int,
    campusWideCount: Int,
    modifier: Modifier = Modifier,
) {
    val isInPreview = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var isSatellite by rememberSaveable { mutableStateOf(true) }
    var isPageReady by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val mapHeight = if (isExpanded) EXPANDED_MAP_HEIGHT_DP.dp else COMPACT_MAP_HEIGHT_DP.dp

    val reportsJson = remember(items) { buildReportsJson(items) }
    val layerMode = if (isSatellite) "satellite" else "street"

    val activeCount = items.size
    val statusLabel = when (activeCount) {
        0 -> "SWVSM Live • 0 Active"
        1 -> "SWVSM Live • 1 Report"
        else -> "SWVSM Live • $activeCount Reports"
    }

    LaunchedEffect(webViewRef, isPageReady, isExpanded) {
        if (isPageReady) {
            webViewRef?.evaluateJavascript(
                "setTimeout(function() { if (window.map) window.map.invalidateSize(); }, 250);",
                null,
            )
        }
    }

    if (!isInPreview) {
        DisposableEffect(lifecycleOwner, webViewRef) {
            val view = webViewRef ?: return@DisposableEffect onDispose { }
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
                // Only detach the lifecycle observer here. Destroying or pausing the WebView in
                // onDispose can kill a still-attached AndroidView during LazyColumn deactivation.
                lifecycleOwner.lifecycle.removeObserver(observer)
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
            .background(if (isSatellite) Color(0xFF1E293B) else Color(0xFFEEF3F7))
            .testTag("swvsm_campus_map"),
    ) {
        if (isInPreview) {
            CampusMapPreviewCanvas(
                isSatellite = isSatellite,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        tag = MapSyncState()
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadsImagesAutomatically = true
                        settings.blockNetworkImage = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.userAgentString = DESKTOP_CHROME_UA
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false

                        // Prevent parent LazyColumn from stealing touch pan / pinch-to-zoom gestures.
                        setOnTouchListener { v, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN,
                                MotionEvent.ACTION_MOVE,
                                MotionEvent.ACTION_POINTER_DOWN,
                                -> {
                                    v.parent?.requestDisallowInterceptTouchEvent(true)
                                }

                                MotionEvent.ACTION_UP,
                                MotionEvent.ACTION_CANCEL,
                                -> {
                                    v.parent?.requestDisallowInterceptTouchEvent(false)
                                }
                            }
                            false
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                                if (consoleMessage.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                    Log.e(
                                        TAG,
                                        "WebView JS error: ${consoleMessage.message()} (${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})",
                                    )
                                }
                                return super.onConsoleMessage(consoleMessage)
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                Log.d(TAG, "onPageFinished: $url")
                                isPageReady = true
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?,
                            ) {
                                super.onReceivedError(view, request, error)
                                Log.w(
                                    TAG,
                                    "WebView resource error (${request?.url}): ${error?.errorCode} ${error?.description}",
                                )
                            }
                        }

                        val html = buildLeafletHtml(
                            centerLat = CampusZones.campusCenter.latitude,
                            centerLng = CampusZones.campusCenter.longitude,
                            startSatellite = isSatellite,
                        )
                        // Load HTML ONLY ONCE in factory so recompositions never wipe or reload the map.
                        Log.d(TAG, "Creating WebView and loading Leaflet HTML")
                        loadDataWithBaseURL(
                            LEAFLET_BASE_URL,
                            html,
                            "text/html",
                            "UTF-8",
                            null,
                        )
                        webViewRef = this
                    }
                },
                update = { webView ->
                    if (!isPageReady) return@AndroidView
                    val syncState = webView.tag as? MapSyncState ?: MapSyncState().also { webView.tag = it }
                    if (syncState.lastMode != layerMode) {
                        syncState.lastMode = layerMode
                        webView.evaluateJavascript(
                            "window.setMapLayer && window.setMapLayer('$layerMode');",
                            null,
                        )
                    }
                    if (syncState.lastReportsJson != reportsJson) {
                        syncState.lastReportsJson = reportsJson
                        webView.evaluateJavascript(
                            "window.updateMarkers && window.updateMarkers($reportsJson);",
                            null,
                        )
                    }
                },
                onRelease = { webView ->
                    // Compose calls onRelease only after the AndroidView is detached and retired.
                    Log.d(TAG, "WebView onRelease")
                    webView.stopLoading()
                    webView.onPause()
                    webView.destroy()
                    if (webViewRef === webView) {
                        webViewRef = null
                    }
                    isPageReady = false
                },
            )
        }

        // Top overlay row: live status pill + Satellite / Map toggle chip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = QfObsidian.copy(alpha = 0.88f),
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

            // Compact Satellite / Map toggle chip
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { isSatellite = !isSatellite }
                    .testTag("map_layer_toggle"),
                shape = RoundedCornerShape(8.dp),
                color = QfSurfaceWhite.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, QfObsidian.copy(alpha = 0.16f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (isSatellite) Icons.Filled.Map else Icons.Filled.SatelliteAlt,
                        contentDescription = if (isSatellite) "Switch to street map" else "Switch to satellite",
                        tint = QfAiTeal,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (isSatellite) "Satellite / Map" else "Map / Satellite",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = QfObsidian,
                        maxLines = 1,
                    )
                }
            }
        }

        // Bottom overlay row: recenter & expand controls + attribution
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
                            webViewRef?.evaluateJavascript("window.qfRecenter && window.qfRecenter();", null)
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
                    text = if (isSatellite) "© Esri, Maxar" else "© Esri, HERE, Garmin",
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

private fun buildReportsJson(items: List<LostItemEntity>): String {
    val zonedItems = items.filter { !it.isCampusWide && !it.campusZone.isNullOrBlank() }
    val seenPerZone = mutableMapOf<String, Int>()

    return buildJsonArray {
        zonedItems.forEach { item ->
            val zoneKey = item.campusZone!!.trim()
            val base = CampusZones.coordinatesFor(zoneKey)
            val duplicateIndex = seenPerZone.getOrDefault(zoneKey, 0)
            seenPerZone[zoneKey] = duplicateIndex + 1

            val lat: Double
            val lng: Double
            if (duplicateIndex == 0) {
                lat = base.latitude
                lng = base.longitude
            } else {
                val angle = duplicateIndex * 2.1
                val delta = 0.00014 * ((duplicateIndex + 1) / 2)
                lat = base.latitude + (sin(angle) * delta)
                lng = base.longitude + (cos(angle) * delta)
            }

            add(
                buildJsonObject {
                    put("name", item.name)
                    put("location", formatZoneWithSubLocation(item.campusZone, item.exactSubLocation))
                    put("lat", lat)
                    put("lng", lng)
                    put("radius", (item.radiusMeters ?: 200).coerceIn(50, 500))
                    put("urgent", item.urgencyEnum == UrgencyLevel.HIGH)
                },
            )
        }
    }.toString()
}

private fun buildLeafletHtml(
    centerLat: Double,
    centerLng: Double,
    startSatellite: Boolean,
): String = """
<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <link rel="icon" href="data:," />
  <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.min.css" />
  <style>
    html, body, #map { width: 100%; height: 100%; min-height: 240px; margin: 0; padding: 0; background: #0f172a; }
    body { font-family: -apple-system, Roboto, sans-serif; overflow: hidden; }
    .qf-error {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 100%;
      height: 100%;
      min-height: 240px;
      color: #FFFFFF;
      font-size: 14px;
      font-weight: 600;
      text-align: center;
      padding: 16px;
      box-sizing: border-box;
    }
    .qf-marker-wrap {
      display: flex;
      flex-direction: column;
      align-items: center;
      pointer-events: auto;
      transform: translate(-50%, -100%);
    }
    .qf-pill {
      background: rgba(255, 255, 255, 0.96);
      color: #0F172A;
      font-size: 10px;
      font-weight: 700;
      padding: 2px 6px;
      border-radius: 6px;
      border: 1.5px solid #0F766E;
      white-space: nowrap;
      max-width: 140px;
      overflow: hidden;
      text-overflow: ellipsis;
      box-shadow: 0 2px 6px rgba(15, 23, 42, 0.25);
      margin-bottom: 3px;
    }
    .qf-pill.urgent { border-color: #DC2626; }
    .qf-dot {
      width: 14px;
      height: 14px;
      border-radius: 50%;
      background: #0F766E;
      border: 2.5px solid #FFFFFF;
      box-shadow: 0 2px 6px rgba(15, 23, 42, 0.35);
    }
    .qf-dot.urgent { background: #DC2626; }
  </style>
</head>
<body>
  <div id="map"></div>
  <div id="debug" style="position:fixed;bottom:44px;left:10px;z-index:9999;background:rgba(0,0,0,0.75);color:#fff;font-size:11px;padding:4px 6px;border-radius:4px;max-width:calc(100% - 20px);word-break:break-all;">Loading map...</div>
  <script>
    var debugEl = document.getElementById('debug');
    function showDebug(msg) {
      if (!debugEl) return;
      debugEl.style.display = 'block';
      debugEl.textContent = msg;
    }
    function hideDebug() {
      if (!debugEl) return;
      debugEl.style.display = 'none';
    }
    window.onerror = function(message, source, lineno) {
      showDebug('JS Error: ' + message + (lineno ? ' (line ' + lineno + ')' : ''));
      return false;
    };
  </script>
  <script src="https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.min.js"></script>
  <script>
    if (typeof L === 'undefined') {
      showDebug('Map script failed to load (Leaflet CDN blocked/offline)');
      var mapEl = document.getElementById('map');
      if (mapEl) {
        mapEl.innerHTML = '<div class="qf-error">Map script failed to load</div>';
      }
    } else {
      var CENTER = [$centerLat, $centerLng];
      var DEFAULT_ZOOM = $DEFAULT_MAP_ZOOM;

      var map = L.map('map', {
        center: CENTER,
        zoom: DEFAULT_ZOOM,
        minZoom: 14,
        maxZoom: 19,
        zoomControl: false,
        attributionControl: false
      });
      window.map = map;

      var satelliteLayer = L.tileLayer(
        'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
        { maxZoom: 19 }
      );

      var streetLayer = L.tileLayer(
        'https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}',
        { maxNativeZoom: 18, maxZoom: 19 }
      );

      var activeLayer = ${if (startSatellite) "satelliteLayer" else "streetLayer"};

      function attachTileDiagnostics(layer) {
        layer._qfLoaded = false;
        layer.on('tileload', function() {
          layer._qfLoaded = true;
          if (layer === activeLayer) {
            hideDebug();
          }
        });
        layer.on('tileerror', function(e) {
          if (layer === activeLayer) {
            var url = (e && e.tile && e.tile.src) ? e.tile.src : 'unknown';
            showDebug('Tile blocked/failed: ' + url);
          }
        });
      }

      attachTileDiagnostics(satelliteLayer);
      attachTileDiagnostics(streetLayer);
      activeLayer.addTo(map);

      var reportLayer = L.layerGroup().addTo(map);

      function esc(s) {
        return String(s || '')
          .replace(/&/g, '&amp;')
          .replace(/</g, '&lt;')
          .replace(/>/g, '&gt;')
          .replace(/"/g, '&quot;');
      }

      window.setMapLayer = function(mode) {
        var isSat = mode === 'satellite';
        var next = isSat ? satelliteLayer : streetLayer;
        if (activeLayer !== next) {
          map.removeLayer(activeLayer);
          activeLayer = next;
          next.addTo(map);
          if (next._qfLoaded) {
            hideDebug();
          } else {
            showDebug('Loading ' + mode + ' tiles...');
          }
        }
        document.body.style.background = isSat ? '#0f172a' : '#EEF3F7';
      };

      window.qfRecenter = function() {
        map.flyTo(CENTER, DEFAULT_ZOOM, { duration: 0.45 });
      };

      window.qfInvalidate = function() {
        map.invalidateSize();
      };

      window.updateMarkers = function(reports) {
        reportLayer.clearLayers();
        if (!Array.isArray(reports)) return;

        reports.forEach(function(r) {
          var fillColor = r.urgent ? '#DC2626' : '#14B8A6';
          var strokeColor = r.urgent ? '#EF4444' : '#5EEAD4';

          L.circle([r.lat, r.lng], {
            radius: r.radius || 200,
            color: strokeColor,
            weight: 2,
            fillColor: fillColor,
            fillOpacity: r.urgent ? 0.18 : 0.22
          }).addTo(reportLayer);

          var icon = L.divIcon({
            className: '',
            html: '<div class="qf-marker-wrap">' +
                  '<div class="qf-pill' + (r.urgent ? ' urgent' : '') + '">' + esc(r.name) + '</div>' +
                  '<div class="qf-dot' + (r.urgent ? ' urgent' : '') + '"></div>' +
                  '</div>',
            iconSize: [0, 0],
            iconAnchor: [0, 0]
          });

          L.marker([r.lat, r.lng], { icon: icon })
            .bindPopup(
              '<strong>' + esc(r.name) + '</strong><br/>' +
              esc(r.location) + '<br/>' +
              'Within ' + (r.radius || 200) + 'm'
            )
            .addTo(reportLayer);
        });
      };

      setTimeout(function() {
        map.invalidateSize();
      }, 400);
    }
  </script>
</body>
</html>
""".trimIndent()

@Composable
private fun CampusMapPreviewCanvas(
    isSatellite: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = if (isSatellite) Color(0xFF2B3D32) else Color(0xFFEEF3F7)
    val grid = if (isSatellite) Color(0xFF3A5243) else Color(0xFFDCE5EC)
    val road = if (isSatellite) Color(0xFF5D6A62) else Color.White

    Canvas(modifier = modifier.background(bg)) {
        val step = 36.dp.toPx()
        var x = 0f
        while (x <= size.width) {
            drawLine(color = grid, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(color = grid, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
        drawLine(
            color = road,
            start = Offset(0f, size.height * 0.56f),
            end = Offset(size.width, size.height * 0.44f),
            strokeWidth = 8.dp.toPx(),
        )
        drawLine(
            color = road,
            start = Offset(size.width * 0.38f, 0f),
            end = Offset(size.width * 0.58f, size.height),
            strokeWidth = 6.dp.toPx(),
        )
        drawCircle(
            color = Color(0xFF14B8A6).copy(alpha = 0.25f),
            radius = size.minDimension * 0.26f,
            center = Offset(size.width * 0.5f, size.height * 0.52f),
        )
        drawCircle(
            color = Color(0xFF5EEAD4),
            radius = 6.dp.toPx(),
            center = Offset(size.width * 0.5f, size.height * 0.52f),
        )
    }
}
