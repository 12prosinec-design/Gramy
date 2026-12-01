package sk.gramy.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneId

/** Graf glykémie za deň: cieľové pásmo, krivka zo senzora a značky jedál. */
@Composable
fun GlucoseChart(
    date: LocalDate,
    readings: List<CgmReading>,
    mealTimesMin: List<Int>,
    settings: Settings,
) {
    val zone = ZoneId.systemDefault()
    val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val dayMs = 24 * 3600_000f
    val yMin = 2f
    val yMax = maxOf(15f, (readings.maxOfOrNull { it.mmol }?.toFloat() ?: 0f) + 1f)

    val band = GoodGreen.copy(alpha = 0.15f)
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val meal = WarnOrange

    Column {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            fun y(v: Double) = size.height * (1f - ((v.toFloat() - yMin) / (yMax - yMin)))
            fun x(t: Long) = size.width * ((t - dayStart) / dayMs)

            // cieľové pásmo
            val top = y(settings.glucoseHigh)
            val bottom = y(settings.glucoseLow)
            drawRect(band, topLeft = Offset(0f, top), size = Size(size.width, bottom - top))
            drawLine(grid, Offset(0f, top), Offset(size.width, top))
            drawLine(grid, Offset(0f, bottom), Offset(size.width, bottom))
            for (h in listOf(6, 12, 18)) {
                val gx = size.width * h / 24f
                drawLine(grid, Offset(gx, 0f), Offset(gx, size.height))
            }

            // jedlá
            mealTimesMin.forEach { m ->
                val mx = size.width * m / (24f * 60f)
                drawLine(meal, Offset(mx, 0f), Offset(mx, size.height), strokeWidth = 3f)
            }

            // krivka – preruší sa pri výpadku dlhšom ako 20 min
            val path = Path()
            var prev: CgmReading? = null
            readings.forEach { r ->
                val px = x(r.time)
                val py = y(r.mmol)
                if (prev == null || r.time - prev!!.time > 20 * 60_000L) path.moveTo(px, py) else path.lineTo(px, py)
                prev = r
            }
            drawPath(path, line, style = Stroke(width = 5f))

            // popisky hraníc
            val paint = android.graphics.Paint().apply {
                textSize = 28f
                isAntiAlias = true
                color = android.graphics.Color.GRAY
            }
            drawContext.canvas.nativeCanvas.drawText(settings.glucoseHigh.f(1), 6f, top - 6f, paint)
            drawContext.canvas.nativeCanvas.drawText(settings.glucoseLow.f(1), 6f, bottom + 30f, paint)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("0:00", "6:00", "12:00", "18:00", "24:00").forEach {
                Text(it, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
