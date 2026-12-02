package app.ventas365.market

import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.ventas365.data.Supabase
import app.ventas365.ui.theme.BrandGreen
import app.ventas365.ui.theme.InkMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint as MapPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.roundToInt

/** Ruta por calles (OSRM, el mismo servidor que la web) y su duración en minutos. */
private data class StreetRoute(val points: List<MapPoint>, val minutes: Int)

private suspend fun fetchStreetRoute(from: MapPoint, to: MapPoint): StreetRoute? = withContext(Dispatchers.IO) {
    runCatching {
        val url = "https://router.project-osrm.org/route/v1/driving/${from.longitude},${from.latitude};${to.longitude},${to.latitude}?overview=full&geometries=geojson"
        val body = Supabase.http.newCall(Request.Builder().url(url).header("User-Agent", "Ventas365-Android").build()).execute().use { it.body?.string() } ?: return@runCatching null
        val route = (Supabase.json.parseToJsonElement(body) as JsonObject)["routes"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@runCatching null
        val coordinates = route["geometry"]?.jsonObject?.get("coordinates") as? JsonArray ?: return@runCatching null
        val points = coordinates.map { pair -> pair.jsonArray.let { MapPoint(it[1].jsonPrimitive.double, it[0].jsonPrimitive.double) } }
        StreetRoute(points, ((route["duration"]?.jsonPrimitive?.double ?: 0.0) / 60).roundToInt())
    }.getOrNull()
}

private fun dot(color: Int, size: Int = 34) = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor(color)
    setStroke(6, AndroidColor.WHITE)
    setSize(size, size)
}

/**
 * Mapa en vivo del pedido (OpenStreetMap): la tienda, el domiciliario y el
 * destino, con la ruta por calles del domiciliario al destino y el tiempo de
 * llegada. Se actualiza cada vez que llega una ubicación nueva.
 */
@Composable
fun LiveDeliveryMap(courier: GeoPoint?, store: GeoPoint?, destination: DeliveryDestination?, language: app.ventas365.AppLanguage) {
    val es = language == app.ventas365.AppLanguage.ES
    val courierPoint = courier?.let { MapPoint(it.lat, it.lng) }
    val storePoint = store?.let { MapPoint(it.lat, it.lng) }
    val destinationPoint = destination?.lat?.let { lat -> destination.lng?.let { MapPoint(lat, it) } }
    var route by remember { mutableStateOf<StreetRoute?>(null) }
    LaunchedEffect(courier?.lat, courier?.lng, destinationPoint?.latitude) {
        val from = courierPoint ?: storePoint
        route = if (from != null && destinationPoint != null) fetchStreetRoute(from, destinationPoint) else null
    }
    if (courierPoint == null && destinationPoint == null) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        route?.takeIf { courierPoint != null }?.let {
            Text(
                if (es) "Llega en unos ${maxOf(1, it.minutes)} min" else "Arrives in about ${maxOf(1, it.minutes)} min",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = BrandGreen,
            )
        }
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(16.dp)),
            factory = { context ->
                Configuration.getInstance().userAgentValue = context.packageName
                MapView(context).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                    controller.setZoom(15.0)
                }
            },
            update = { map ->
                map.overlays.clear()
                route?.let { street ->
                    map.overlays.add(Polyline(map).apply {
                        setPoints(street.points)
                        outlinePaint.color = AndroidColor.rgb(0x1A, 0x7F, 0x4B)
                        outlinePaint.strokeWidth = 10f
                    })
                }
                fun marker(point: MapPoint, color: Int, title: String) = Marker(map).apply {
                    position = point
                    icon = dot(color)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    this.title = title
                }
                storePoint?.let { map.overlays.add(marker(it, AndroidColor.rgb(0x6B, 0x67, 0x76), if (es) "Tienda" else "Store")) }
                destinationPoint?.let { map.overlays.add(marker(it, AndroidColor.rgb(0xFF, 0x6A, 0x00), if (es) "Tu dirección" else "Your address")) }
                courierPoint?.let { map.overlays.add(marker(it, AndroidColor.rgb(0x1A, 0x7F, 0x4B), if (es) "Domiciliario" else "Courier")) }
                val points = listOfNotNull(courierPoint, destinationPoint, storePoint)
                if (points.size >= 2) {
                    map.post { runCatching { map.zoomToBoundingBox(BoundingBox.fromGeoPoints(points).increaseByScale(1.5f), false) } }
                } else {
                    points.firstOrNull()?.let { map.controller.setCenter(it) }
                }
                map.invalidate()
            },
        )
        Text(
            if (es) "Mapa: © colaboradores de OpenStreetMap" else "Map: © OpenStreetMap contributors",
            fontSize = 11.sp,
            color = InkMuted,
        )
    }
}

