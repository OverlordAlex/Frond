package com.itsabugnotafeature.planttracker.ui.speciesexplorer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class MapRegion(
    val id: String,
    val polygons: List<List<Pair<Float, Float>>>,
    val labelPos: Pair<Float, Float>
)

@Composable
fun WorldMap(
    regionCounts: Map<String, Int>,
    selectedRegion: String?,
    onRegionClick: (String?) -> Unit,
    highlightedRegions: Set<String> = emptySet(),
    modifier: Modifier = Modifier
) {
    val colorActive = MaterialTheme.colorScheme.primaryContainer
    val colorSelected = MaterialTheme.colorScheme.tertiary
    val colorHighlighted = MaterialTheme.colorScheme.primary
    val colorEmpty = MaterialTheme.colorScheme.surfaceVariant
    val colorStroke = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    val colorSelectedStroke = MaterialTheme.colorScheme.tertiary
    val colorHighlightedStroke = MaterialTheme.colorScheme.primary
    val colorBadge = MaterialTheme.colorScheme.onPrimary
    val colorBadgeBg = MaterialTheme.colorScheme.primary
    val colorSelectedBadgeBg = MaterialTheme.colorScheme.tertiary
    val colorSelectedBadge = MaterialTheme.colorScheme.onTertiary
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .pointerInput(regionCounts, selectedRegion) {
                detectTapGestures { offset ->
                    val normX = offset.x / size.width
                    val normY = offset.y / size.height

                    val tapped = REGIONS.findLast { region ->
                        regionCounts.containsKey(region.id) &&
                            region.polygons.any { polygon ->
                                isPointInPolygon(normX, normY, polygon)
                            }
                    }
                    onRegionClick(
                        if (tapped != null && tapped.id != selectedRegion) tapped.id
                        else null
                    )
                }
            }
    ) {
        val w = size.width
        val h = size.height

        REGIONS.forEach { region ->
            val count = regionCounts[region.id]
            val isSelected = region.id == selectedRegion
            val isHighlighted = region.id in highlightedRegions
            val hasPlants = count != null && count > 0

            val fillColor = when {
                isHighlighted -> colorHighlighted.copy(alpha = 0.5f)
                isSelected -> colorSelected.copy(alpha = 0.4f)
                hasPlants -> colorActive
                else -> colorEmpty
            }
            val strokeColor = when {
                isHighlighted -> colorHighlightedStroke
                isSelected -> colorSelectedStroke
                else -> colorStroke
            }
            val strokeWidth = when {
                isHighlighted -> 3f
                isSelected -> 2.5f
                else -> 1f
            }

            region.polygons.forEach { points ->
                val path = Path().apply {
                    if (points.isEmpty()) return@apply
                    moveTo(points[0].first * w, points[0].second * h)
                    for (i in 1 until points.size) {
                        lineTo(points[i].first * w, points[i].second * h)
                    }
                    close()
                }
                drawPath(path, fillColor, style = Fill)
                drawPath(path, strokeColor, style = Stroke(width = strokeWidth))
            }

            if (hasPlants) {
                drawCountBadge(
                    textMeasurer = textMeasurer,
                    count = count!!,
                    x = region.labelPos.first * w,
                    y = region.labelPos.second * h,
                    bgColor = if (isSelected) colorSelectedBadgeBg else colorBadgeBg,
                    textColor = if (isSelected) colorSelectedBadge else colorBadge
                )
            }
        }
    }
}

private fun DrawScope.drawCountBadge(
    textMeasurer: TextMeasurer,
    count: Int,
    x: Float,
    y: Float,
    bgColor: Color,
    textColor: Color
) {
    val text = count.toString()
    val style = TextStyle(
        color = textColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
    )
    val measured = textMeasurer.measure(text, style)
    val badgeRadius = (measured.size.width / 2f + 8f).coerceAtLeast(12f)

    drawCircle(bgColor, radius = badgeRadius, center = Offset(x, y))
    drawText(
        textMeasurer = textMeasurer,
        text = text,
        style = style,
        topLeft = Offset(
            x - measured.size.width / 2f,
            y - measured.size.height / 2f
        )
    )
}

private fun isPointInPolygon(
    x: Float, y: Float,
    points: List<Pair<Float, Float>>
): Boolean {
    var inside = false
    var j = points.size - 1
    for (i in points.indices) {
        val xi = points[i].first
        val yi = points[i].second
        val xj = points[j].first
        val yj = points[j].second
        if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
            inside = !inside
        }
        j = i
    }
    return inside
}

// ---------------------------------------------------------------------------
// Continent polygon data extracted from Wikimedia Commons Continents.svg
// (public domain, derived from CIA World Factbook)
// Points are normalized to 0..1 in both axes.
// ---------------------------------------------------------------------------

private val AFRICA_POLYGONS = listOf(
    listOf(0.4976f to 0.2739f, 0.4771f to 0.2781f, 0.4693f to 0.2861f, 0.4624f to 0.2854f, 0.4590f to 0.2816f, 0.4497f to 0.3010f, 0.4464f to 0.3211f, 0.4381f to 0.3320f, 0.4273f to 0.3661f, 0.4287f to 0.3927f, 0.4244f to 0.4116f, 0.4279f to 0.4340f, 0.4291f to 0.4301f, 0.4370f to 0.4557f, 0.4489f to 0.4736f, 0.4625f to 0.4709f, 0.4672f to 0.4728f, 0.4765f to 0.4647f, 0.4836f to 0.4633f, 0.4889f to 0.4757f, 0.4965f to 0.4745f, 0.4986f to 0.4788f, 0.4967f to 0.5072f, 0.5065f to 0.5386f, 0.5103f to 0.5696f, 0.5052f to 0.6144f, 0.5214f to 0.6962f, 0.5218f to 0.7120f, 0.5262f to 0.7159f, 0.5409f to 0.7113f, 0.5479f to 0.7043f, 0.5598f to 0.6783f, 0.5619f to 0.6597f, 0.5686f to 0.6515f, 0.5676f to 0.6271f, 0.5848f to 0.5927f, 0.5809f to 0.5329f, 0.5844f to 0.5186f, 0.6041f to 0.4782f, 0.6144f to 0.4376f, 0.6125f to 0.4284f, 0.5958f to 0.4377f, 0.5904f to 0.4306f, 0.5919f to 0.4259f, 0.5825f to 0.4047f, 0.5816f to 0.4072f, 0.5754f to 0.3861f, 0.5591f to 0.3096f, 0.5545f to 0.3087f, 0.5508f to 0.3120f, 0.5317f to 0.2995f, 0.5274f to 0.3027f, 0.5244f to 0.3158f, 0.5160f to 0.3096f, 0.5113f to 0.3010f, 0.5011f to 0.2949f, 0.5029f to 0.2745f, 0.4976f to 0.2739f),
    listOf(0.6075f to 0.5771f, 0.6034f to 0.5919f, 0.5944f to 0.6013f, 0.5929f to 0.6093f, 0.5935f to 0.6249f, 0.5901f to 0.6399f, 0.5946f to 0.6592f, 0.6005f to 0.6545f, 0.6088f to 0.5972f, 0.6103f to 0.6007f, 0.6112f to 0.5969f, 0.6075f to 0.5771f),
)
private val AFRICA_LABEL = 0.5156f to 0.4447f

private val ASIA_POLYGONS = listOf(
    listOf(0.6660f to 0.0474f, 0.6649f to 0.0524f, 0.6545f to 0.0538f, 0.6408f to 0.0605f, 0.6434f to 0.0651f, 0.6331f to 0.0663f, 0.6407f to 0.0750f, 0.6305f to 0.0711f, 0.6283f to 0.0749f, 0.6302f to 0.0778f, 0.6230f to 0.0686f, 0.6284f to 0.0892f, 0.6327f to 0.0891f, 0.6291f to 0.1033f, 0.6264f to 0.1017f, 0.6290f to 0.0926f, 0.6215f to 0.0714f, 0.6165f to 0.0668f, 0.6116f to 0.0784f, 0.6141f to 0.0869f, 0.6191f to 0.0917f, 0.6125f to 0.0891f, 0.6135f to 0.0980f, 0.6049f to 0.1075f, 0.6125f to 0.1552f, 0.6080f to 0.1637f, 0.6116f to 0.1722f, 0.6168f to 0.1677f, 0.6178f to 0.1786f, 0.6237f to 0.1892f, 0.6195f to 0.1936f, 0.6048f to 0.1879f, 0.5964f to 0.1918f, 0.6001f to 0.2105f, 0.6058f to 0.2167f, 0.6064f to 0.2246f, 0.6025f to 0.2243f, 0.6000f to 0.2290f, 0.6069f to 0.2405f, 0.6134f to 0.2747f, 0.6087f to 0.2770f, 0.6016f to 0.2711f, 0.6030f to 0.2547f, 0.5874f to 0.2383f, 0.5830f to 0.2384f, 0.5749f to 0.2318f, 0.5797f to 0.2427f, 0.5782f to 0.2492f, 0.5713f to 0.2500f, 0.5625f to 0.2439f, 0.5492f to 0.2490f, 0.5473f to 0.2535f, 0.5401f to 0.2551f, 0.5422f to 0.2672f, 0.5452f to 0.2772f, 0.5511f to 0.2801f, 0.5542f to 0.2761f, 0.5595f to 0.2808f, 0.5679f to 0.2766f, 0.5649f to 0.3074f, 0.5597f to 0.3116f, 0.5604f to 0.3203f, 0.5649f to 0.3321f, 0.5675f to 0.3305f, 0.5762f to 0.3551f, 0.5789f to 0.3730f, 0.5891f to 0.3985f, 0.5895f to 0.4014f, 0.5856f to 0.3973f, 0.5922f to 0.4239f, 0.6059f to 0.4164f, 0.6177f to 0.4006f, 0.6232f to 0.3978f, 0.6303f to 0.3858f, 0.6354f to 0.3644f, 0.6273f to 0.3541f, 0.6246f to 0.3401f, 0.6178f to 0.3535f, 0.6120f to 0.3525f, 0.6117f to 0.3419f, 0.6095f to 0.3470f, 0.6010f to 0.3210f, 0.6041f to 0.3171f, 0.6182f to 0.3398f, 0.6252f to 0.3358f, 0.6290f to 0.3450f, 0.6388f to 0.3480f, 0.6525f to 0.3470f, 0.6556f to 0.3556f, 0.6632f to 0.3622f, 0.6597f to 0.3648f, 0.6654f to 0.3754f, 0.6695f to 0.3655f, 0.6733f to 0.4003f, 0.6858f to 0.4521f, 0.6919f to 0.4461f, 0.6929f to 0.4058f, 0.7085f to 0.3785f, 0.7097f to 0.3705f, 0.7189f to 0.3676f, 0.7204f to 0.3631f, 0.7303f to 0.3904f, 0.7306f to 0.4043f, 0.7342f to 0.4054f, 0.7386f to 0.3991f, 0.7437f to 0.4238f, 0.7438f to 0.4532f, 0.7494f to 0.4639f, 0.7531f to 0.4849f, 0.7612f to 0.4989f, 0.7585f to 0.4716f, 0.7505f to 0.4573f, 0.7484f to 0.4417f, 0.7466f to 0.4442f, 0.7480f to 0.4211f, 0.7496f to 0.4196f, 0.7503f to 0.4248f, 0.7550f to 0.4287f, 0.7592f to 0.4407f, 0.7599f to 0.4381f, 0.7621f to 0.4406f, 0.7621f to 0.4499f, 0.7727f to 0.4329f, 0.7738f to 0.4238f, 0.7615f to 0.3805f, 0.7659f to 0.3710f, 0.7707f to 0.3705f, 0.7725f to 0.3783f, 0.7737f to 0.3713f, 0.7792f to 0.3695f, 0.7808f to 0.3629f, 0.7825f to 0.3663f, 0.7883f to 0.3613f, 0.7959f to 0.3458f, 0.7982f to 0.3291f, 0.7984f to 0.3144f, 0.7978f to 0.3175f, 0.7947f to 0.3160f, 0.7956f to 0.3059f, 0.7856f to 0.2874f, 0.7915f to 0.2727f, 0.7859f to 0.2700f, 0.7827f to 0.2734f, 0.7768f to 0.2625f, 0.7832f to 0.2518f, 0.7857f to 0.2540f, 0.7858f to 0.2647f, 0.7895f to 0.2590f, 0.7945f to 0.2594f, 0.7957f to 0.2691f, 0.8015f to 0.2728f, 0.8042f to 0.2908f, 0.8104f to 0.2882f, 0.8094f to 0.2752f, 0.8009f to 0.2588f, 0.8060f to 0.2381f, 0.8109f to 0.2399f, 0.8141f to 0.2328f, 0.8163f to 0.2058f, 0.8119f to 0.1852f, 0.8265f to 0.2218f, 0.8263f to 0.2168f, 0.8293f to 0.2192f, 0.8225f to 0.2009f, 0.8270f to 0.2034f, 0.8100f to 0.1717f, 0.8111f to 0.1828f, 0.8035f to 0.1720f, 0.8001f to 0.1707f, 0.7989f to 0.1753f, 0.7959f to 0.1658f, 0.7932f to 0.1668f, 0.7962f to 0.1678f, 0.7962f to 0.1732f, 0.7909f to 0.1681f, 0.7953f to 0.1440f, 0.8089f to 0.1425f, 0.8097f to 0.1400f, 0.8154f to 0.1445f, 0.8230f to 0.1433f, 0.8200f to 0.1380f, 0.8208f to 0.1296f, 0.8267f to 0.1286f, 0.8307f to 0.1352f, 0.8337f to 0.1242f, 0.8364f to 0.1312f, 0.8316f to 0.1505f, 0.8335f to 0.1592f, 0.8507f to 0.1910f, 0.8511f to 0.1595f, 0.8430f to 0.1496f, 0.8405f to 0.1390f, 0.8437f to 0.1368f, 0.8465f to 0.1391f, 0.8500f to 0.1357f, 0.8550f to 0.1386f, 0.8589f to 0.1264f, 0.8658f to 0.1252f, 0.8568f to 0.1133f, 0.8580f to 0.1094f, 0.8549f to 0.1050f, 0.8752f to 0.1149f, 0.8753f to 0.1067f, 0.8707f to 0.1020f, 0.8332f to 0.0855f, 0.8190f to 0.0831f, 0.8224f to 0.0900f, 0.8157f to 0.0856f, 0.8182f to 0.0846f, 0.8012f to 0.0858f, 0.7919f to 0.0791f, 0.7801f to 0.0791f, 0.7711f to 0.0734f, 0.7523f to 0.0697f, 0.7498f to 0.0727f, 0.7534f to 0.0766f, 0.7387f to 0.0745f, 0.7388f to 0.0799f, 0.7246f to 0.0666f, 0.7165f to 0.0649f, 0.7169f to 0.0688f, 0.7077f to 0.0682f, 0.6968f to 0.0658f, 0.6941f to 0.0618f, 0.6852f to 0.0680f, 0.6925f to 0.0589f, 0.6888f to 0.0527f, 0.6766f to 0.0523f, 0.6754f to 0.0482f, 0.6660f to 0.0474f),
    listOf(0.7957f to 0.4569f, 0.7917f to 0.4712f, 0.7807f to 0.4851f, 0.7797f to 0.4920f, 0.7760f to 0.4895f, 0.7741f to 0.4952f, 0.7776f to 0.5200f, 0.7823f to 0.5242f, 0.7857f to 0.5214f, 0.7902f to 0.5277f, 0.7932f to 0.5245f, 0.7942f to 0.5270f, 0.7983f to 0.4999f, 0.8018f to 0.4971f, 0.7984f to 0.4778f, 0.8025f to 0.4697f, 0.7957f to 0.4569f),
    listOf(0.7360f to 0.4677f, 0.7529f to 0.5199f, 0.7609f to 0.5367f, 0.7649f to 0.5389f, 0.7632f to 0.5439f, 0.7711f to 0.5501f, 0.7954f to 0.5580f, 0.8180f to 0.5533f, 0.8119f to 0.5517f, 0.8103f to 0.5545f, 0.8029f to 0.5549f, 0.7983f to 0.5514f, 0.7921f to 0.5557f, 0.7912f to 0.5519f, 0.7847f to 0.5485f, 0.7875f to 0.5445f, 0.7791f to 0.5410f, 0.7774f to 0.5440f, 0.7735f to 0.5435f, 0.7653f to 0.5383f, 0.7663f to 0.5210f, 0.7691f to 0.5193f, 0.7660f to 0.5113f, 0.7633f to 0.5160f, 0.7591f to 0.5064f, 0.7592f to 0.4968f, 0.7507f to 0.4877f, 0.7425f to 0.4703f, 0.7360f to 0.4677f),
    listOf(0.8315f to 0.2480f, 0.8321f to 0.2728f, 0.8295f to 0.2758f, 0.8281f to 0.2721f, 0.8276f to 0.2837f, 0.8201f to 0.2841f, 0.8140f to 0.2980f, 0.8200f to 0.3120f, 0.8213f to 0.2980f, 0.8244f to 0.3016f, 0.8275f to 0.2920f, 0.8306f to 0.2967f, 0.8312f to 0.2886f, 0.8353f to 0.2898f, 0.8359f to 0.2863f, 0.8370f to 0.2897f, 0.8376f to 0.2863f, 0.8403f to 0.2864f, 0.8383f to 0.2600f, 0.8315f to 0.2480f),
    listOf(0.8172f to 0.4939f, 0.8152f to 0.4965f, 0.8073f to 0.4939f, 0.8046f to 0.4985f, 0.8011f to 0.5190f, 0.8030f to 0.5369f, 0.8055f to 0.5356f, 0.8073f to 0.5189f, 0.8089f to 0.5318f, 0.8118f to 0.5296f, 0.8117f to 0.5370f, 0.8130f to 0.5353f, 0.8096f to 0.5143f, 0.8142f to 0.5060f, 0.8068f to 0.5099f, 0.8052f to 0.5030f, 0.8071f to 0.4995f, 0.8172f to 0.5000f, 0.8190f to 0.4913f, 0.8172f to 0.4939f),
    listOf(0.8019f to 0.3883f, 0.8007f to 0.4029f, 0.8047f to 0.4179f, 0.8026f to 0.4177f, 0.8061f to 0.4270f, 0.8057f to 0.4187f, 0.8098f to 0.4214f, 0.8099f to 0.4183f, 0.8140f to 0.4300f, 0.8140f to 0.4154f, 0.8067f to 0.4134f, 0.8067f to 0.3890f, 0.8019f to 0.3883f),
    listOf(0.8144f to 0.4259f, 0.8187f to 0.4456f, 0.8166f to 0.4450f, 0.8154f to 0.4511f, 0.8135f to 0.4486f, 0.8101f to 0.4525f, 0.8093f to 0.4590f, 0.8144f to 0.4549f, 0.8195f to 0.4694f, 0.8220f to 0.4525f, 0.8205f to 0.4401f, 0.8175f to 0.4396f, 0.8179f to 0.4264f, 0.8144f to 0.4259f),
    listOf(0.8260f to 0.2240f, 0.8293f to 0.2361f, 0.8269f to 0.2365f, 0.8269f to 0.2437f, 0.8301f to 0.2483f, 0.8318f to 0.2459f, 0.8291f to 0.2413f, 0.8368f to 0.2446f, 0.8405f to 0.2301f, 0.8382f to 0.2335f, 0.8378f to 0.2302f, 0.8361f to 0.2321f, 0.8260f to 0.2240f),
    listOf(0.6425f to 0.0320f, 0.6397f to 0.0351f, 0.6410f to 0.0393f, 0.6573f to 0.0422f, 0.6561f to 0.0377f, 0.6425f to 0.0320f),
    listOf(0.6928f to 0.4423f, 0.6953f to 0.4657f, 0.6988f to 0.4590f, 0.6928f to 0.4423f),
)
private val ASIA_LABEL = 0.7118f to 0.2375f

private val OCEANIA_POLYGONS = listOf(
    listOf(0.8645f to 0.5686f, 0.8568f to 0.6099f, 0.8442f to 0.5931f, 0.8465f to 0.5873f, 0.8486f to 0.5900f, 0.8487f to 0.5743f, 0.8444f to 0.5768f, 0.8361f to 0.5700f, 0.8372f to 0.5761f, 0.8316f to 0.5788f, 0.8277f to 0.5928f, 0.8244f to 0.5938f, 0.8216f to 0.5866f, 0.8177f to 0.5876f, 0.8023f to 0.6221f, 0.7888f to 0.6298f, 0.7828f to 0.6398f, 0.7822f to 0.6361f, 0.7800f to 0.6629f, 0.7772f to 0.6595f, 0.7793f to 0.6824f, 0.7789f to 0.7007f, 0.7750f to 0.7121f, 0.7771f to 0.7160f, 0.7817f to 0.7178f, 0.7886f to 0.7113f, 0.7981f to 0.7111f, 0.8059f to 0.7008f, 0.8215f to 0.6965f, 0.8274f to 0.7020f, 0.8291f to 0.7177f, 0.8369f to 0.7045f, 0.8308f to 0.7187f, 0.8355f to 0.7133f, 0.8368f to 0.7354f, 0.8429f to 0.7406f, 0.8467f to 0.7380f, 0.8497f to 0.7428f, 0.8620f to 0.7321f, 0.8762f to 0.7014f, 0.8834f to 0.6788f, 0.8865f to 0.6556f, 0.8848f to 0.6567f, 0.8813f to 0.6462f, 0.8813f to 0.6388f, 0.8788f to 0.6385f, 0.8783f to 0.6264f, 0.8722f to 0.6183f, 0.8707f to 0.5891f, 0.8675f to 0.5902f, 0.8686f to 0.5760f, 0.8678f to 0.5824f, 0.8645f to 0.5686f),
    listOf(0.8376f to 0.5053f, 0.8337f to 0.5072f, 0.8380f to 0.5152f, 0.8428f to 0.5163f, 0.8376f to 0.5196f, 0.8402f to 0.5272f, 0.8421f to 0.5286f, 0.8428f to 0.5255f, 0.8541f to 0.5362f, 0.8556f to 0.5462f, 0.8525f to 0.5534f, 0.8585f to 0.5525f, 0.8621f to 0.5590f, 0.8671f to 0.5589f, 0.8669f to 0.5628f, 0.8726f to 0.5499f, 0.8797f to 0.5643f, 0.8893f to 0.5671f, 0.8826f to 0.5568f, 0.8790f to 0.5452f, 0.8812f to 0.5407f, 0.8762f to 0.5351f, 0.8767f to 0.5298f, 0.8542f to 0.5112f, 0.8463f to 0.5221f, 0.8438f to 0.5063f, 0.8376f to 0.5053f),
    listOf(0.8426f to 0.7522f, 0.8417f to 0.7696f, 0.8466f to 0.7669f, 0.8515f to 0.7532f, 0.8458f to 0.7541f, 0.8437f to 0.7495f, 0.8426f to 0.7522f),
)
private val OCEANIA_LABEL = 0.8345f to 0.6490f

private val EUROPE_POLYGONS = listOf(
    listOf(0.5305f to 0.0788f, 0.5179f to 0.0834f, 0.5139f to 0.0906f, 0.5121f to 0.0882f, 0.5066f to 0.0938f, 0.5111f to 0.0937f, 0.5037f to 0.1100f, 0.4894f to 0.1267f, 0.4907f to 0.1468f, 0.4952f to 0.1495f, 0.5014f to 0.1413f, 0.5064f to 0.1581f, 0.5007f to 0.1630f, 0.5011f to 0.1505f, 0.4963f to 0.1561f, 0.4965f to 0.1740f, 0.4893f to 0.1757f, 0.4790f to 0.1959f, 0.4754f to 0.1998f, 0.4713f to 0.1978f, 0.4716f to 0.2037f, 0.4647f to 0.2044f, 0.4721f to 0.2197f, 0.4709f to 0.2348f, 0.4561f to 0.2335f, 0.4522f to 0.2368f, 0.4510f to 0.2744f, 0.4560f to 0.2741f, 0.4595f to 0.2810f, 0.4719f to 0.2715f, 0.4744f to 0.2582f, 0.4825f to 0.2457f, 0.4839f to 0.2368f, 0.4910f to 0.2380f, 0.4967f to 0.2304f, 0.5006f to 0.2339f, 0.5006f to 0.2402f, 0.5148f to 0.2584f, 0.5141f to 0.2669f, 0.5064f to 0.2697f, 0.5133f to 0.2767f, 0.5186f to 0.2624f, 0.5177f to 0.2551f, 0.5212f to 0.2580f, 0.5217f to 0.2548f, 0.5066f to 0.2310f, 0.5085f to 0.2223f, 0.5167f to 0.2390f, 0.5241f to 0.2459f, 0.5268f to 0.2677f, 0.5339f to 0.2803f, 0.5334f to 0.2720f, 0.5351f to 0.2731f, 0.5366f to 0.2684f, 0.5395f to 0.2714f, 0.5325f to 0.2546f, 0.5352f to 0.2576f, 0.5368f to 0.2516f, 0.5426f to 0.2539f, 0.5481f to 0.2499f, 0.5451f to 0.2403f, 0.5517f to 0.2173f, 0.5579f to 0.2204f, 0.5559f to 0.2243f, 0.5587f to 0.2295f, 0.5659f to 0.2246f, 0.5729f to 0.2324f, 0.5874f to 0.2383f, 0.5950f to 0.2492f, 0.6027f to 0.2538f, 0.5919f to 0.2294f, 0.6017f to 0.2137f, 0.5966f to 0.1909f, 0.6077f to 0.1881f, 0.6195f to 0.1936f, 0.6237f to 0.1892f, 0.6178f to 0.1786f, 0.6168f to 0.1677f, 0.6116f to 0.1722f, 0.6080f to 0.1637f, 0.6125f to 0.1552f, 0.6049f to 0.1075f, 0.6145f to 0.0939f, 0.6112f to 0.0883f, 0.5969f to 0.0819f, 0.6024f to 0.0901f, 0.6008f to 0.0926f, 0.5987f to 0.0878f, 0.5905f to 0.0928f, 0.5880f to 0.0896f, 0.5759f to 0.1007f, 0.5723f to 0.0982f, 0.5741f to 0.0936f, 0.5681f to 0.0913f, 0.5709f to 0.1035f, 0.5671f to 0.1017f, 0.5621f to 0.1083f, 0.5629f to 0.1124f, 0.5566f to 0.1100f, 0.5576f to 0.1163f, 0.5490f to 0.1026f, 0.5613f to 0.1049f, 0.5645f to 0.1012f, 0.5629f to 0.0957f, 0.5459f to 0.0853f, 0.5399f to 0.0848f, 0.5421f to 0.0824f, 0.5386f to 0.0801f, 0.5333f to 0.0813f, 0.5305f to 0.0788f),
    listOf(0.5310f to 0.1076f, 0.5320f to 0.1100f, 0.5239f to 0.1198f, 0.5251f to 0.1357f, 0.5289f to 0.1394f, 0.5397f to 0.1358f, 0.5420f to 0.1389f, 0.5324f to 0.1410f, 0.5302f to 0.1458f, 0.5273f to 0.1443f, 0.5274f to 0.1505f, 0.5303f to 0.1473f, 0.5322f to 0.1535f, 0.5313f to 0.1554f, 0.5274f to 0.1514f, 0.5222f to 0.1697f, 0.5168f to 0.1682f, 0.5103f to 0.1722f, 0.5085f to 0.1687f, 0.5028f to 0.1721f, 0.5064f to 0.1622f, 0.5096f to 0.1649f, 0.5152f to 0.1597f, 0.5157f to 0.1468f, 0.5202f to 0.1403f, 0.5167f to 0.1258f, 0.5257f to 0.1084f, 0.5310f to 0.1076f),
    listOf(0.4705f to 0.1428f, 0.4626f to 0.1519f, 0.4614f to 0.1583f, 0.4694f to 0.1731f, 0.4641f to 0.1850f, 0.4679f to 0.1883f, 0.4629f to 0.1963f, 0.4799f to 0.1888f, 0.4807f to 0.1803f, 0.4770f to 0.1794f, 0.4713f to 0.1604f, 0.4736f to 0.1522f, 0.4688f to 0.1504f, 0.4705f to 0.1428f),
    listOf(0.6032f to 0.0501f, 0.5856f to 0.0583f, 0.5807f to 0.0748f, 0.5868f to 0.0808f, 0.5940f to 0.0809f, 0.5883f to 0.0719f, 0.5955f to 0.0590f, 0.6076f to 0.0520f, 0.6032f to 0.0501f),
    listOf(0.4315f to 0.1033f, 0.4279f to 0.1082f, 0.4318f to 0.1085f, 0.4282f to 0.1114f, 0.4318f to 0.1131f, 0.4309f to 0.1174f, 0.4390f to 0.1194f, 0.4502f to 0.1113f, 0.4492f to 0.1029f, 0.4370f to 0.1045f, 0.4351f to 0.1078f, 0.4315f to 0.1033f),
    listOf(0.5136f to 0.0360f, 0.5103f to 0.0366f, 0.5105f to 0.0397f, 0.5013f to 0.0377f, 0.5033f to 0.0435f, 0.5012f to 0.0424f, 0.5119f to 0.0524f, 0.5175f to 0.0435f, 0.5199f to 0.0483f, 0.5263f to 0.0474f, 0.5176f to 0.0408f, 0.5268f to 0.0401f, 0.5293f to 0.0363f, 0.5136f to 0.0360f),
    listOf(0.4586f to 0.1652f, 0.4531f to 0.1717f, 0.4516f to 0.1851f, 0.4539f to 0.1879f, 0.4617f to 0.1828f, 0.4642f to 0.1690f, 0.4586f to 0.1652f),
)
private val EUROPE_LABEL = 0.5370f to 0.1815f

private val SOUTH_AMERICA_POLYGONS = listOf(
    listOf(0.2747f to 0.4261f, 0.2654f to 0.4351f, 0.2600f to 0.4507f, 0.2539f to 0.4431f, 0.2582f to 0.4793f, 0.2481f to 0.5084f, 0.2511f to 0.5206f, 0.2473f to 0.5292f, 0.2479f to 0.5386f, 0.2638f to 0.5907f, 0.2812f to 0.6187f, 0.2852f to 0.7020f, 0.2835f to 0.7303f, 0.2886f to 0.7677f, 0.2902f to 0.7576f, 0.2928f to 0.7740f, 0.2898f to 0.7709f, 0.2895f to 0.7888f, 0.2930f to 0.7895f, 0.2922f to 0.7999f, 0.3015f to 0.8260f, 0.3104f to 0.8367f, 0.3205f to 0.8416f, 0.3257f to 0.8352f, 0.3192f to 0.8304f, 0.3115f to 0.8140f, 0.3154f to 0.7953f, 0.3091f to 0.7826f, 0.3149f to 0.7633f, 0.3111f to 0.7610f, 0.3096f to 0.7531f, 0.3155f to 0.7543f, 0.3151f to 0.7425f, 0.3262f to 0.7354f, 0.3272f to 0.7263f, 0.3211f to 0.7120f, 0.3268f to 0.7161f, 0.3329f to 0.7144f, 0.3433f to 0.6764f, 0.3432f to 0.6581f, 0.3488f to 0.6489f, 0.3594f to 0.6429f, 0.3620f to 0.6368f, 0.3663f to 0.5828f, 0.3759f to 0.5561f, 0.3758f to 0.5405f, 0.3746f to 0.5339f, 0.3616f to 0.5195f, 0.3508f to 0.5170f, 0.3481f to 0.5097f, 0.3408f to 0.5057f, 0.3377f to 0.5109f, 0.3382f to 0.5035f, 0.3341f to 0.4992f, 0.3302f to 0.4752f, 0.3253f to 0.4677f, 0.3132f to 0.4619f, 0.3048f to 0.4442f, 0.3005f to 0.4412f, 0.3020f to 0.4361f, 0.2953f to 0.4365f, 0.2928f to 0.4396f, 0.2905f to 0.4367f, 0.2845f to 0.4373f, 0.2801f to 0.4269f, 0.2751f to 0.4355f, 0.2769f to 0.4274f, 0.2747f to 0.4261f),
)
private val SOUTH_AMERICA_LABEL = 0.3085f to 0.6117f

private val NORTH_AMERICA_POLYGONS = listOf(
    listOf(0.2474f to 0.0622f, 0.2362f to 0.0746f, 0.2392f to 0.0792f, 0.2517f to 0.0724f, 0.2478f to 0.0812f, 0.2576f to 0.0820f, 0.2468f to 0.0838f, 0.2465f to 0.0871f, 0.2516f to 0.0926f, 0.2637f to 0.0902f, 0.2583f to 0.0964f, 0.2567f to 0.0933f, 0.2451f to 0.0953f, 0.2485f to 0.0932f, 0.2476f to 0.0900f, 0.2372f to 0.0853f, 0.2316f to 0.0869f, 0.2326f to 0.0833f, 0.2278f to 0.0873f, 0.2271f to 0.0810f, 0.2050f to 0.0895f, 0.1744f to 0.0771f, 0.1415f to 0.0926f, 0.1426f to 0.1044f, 0.1399f to 0.1016f, 0.1277f to 0.1075f, 0.1283f to 0.1135f, 0.1373f to 0.1129f, 0.1359f to 0.1170f, 0.1252f to 0.1209f, 0.1146f to 0.1347f, 0.1146f to 0.1396f, 0.1187f to 0.1390f, 0.1148f to 0.1462f, 0.1236f to 0.1473f, 0.0938f to 0.1704f, 0.1042f to 0.1653f, 0.1084f to 0.1676f, 0.1081f to 0.1636f, 0.1298f to 0.1495f, 0.1425f to 0.1366f, 0.1398f to 0.1433f, 0.1515f to 0.1391f, 0.1553f to 0.1334f, 0.1574f to 0.1395f, 0.1677f to 0.1401f, 0.1687f to 0.1603f, 0.1705f to 0.1577f, 0.1688f to 0.1677f, 0.1731f to 0.1680f, 0.1740f to 0.1650f, 0.1743f to 0.1705f, 0.1711f to 0.1757f, 0.1730f to 0.1928f, 0.1694f to 0.1914f, 0.1687f to 0.1953f, 0.1742f to 0.2061f, 0.1615f to 0.2409f, 0.1571f to 0.2632f, 0.1586f to 0.2898f, 0.1647f to 0.2980f, 0.1683f to 0.3265f, 0.1653f to 0.3312f, 0.1755f to 0.3617f, 0.1768f to 0.3533f, 0.1693f to 0.3177f, 0.1703f to 0.3081f, 0.1733f to 0.3110f, 0.1732f to 0.3254f, 0.1864f to 0.3637f, 0.1870f to 0.3834f, 0.2047f to 0.4040f, 0.2082f to 0.4061f, 0.2147f to 0.4038f, 0.2214f to 0.4161f, 0.2320f to 0.4214f, 0.2361f to 0.4410f, 0.2494f to 0.4587f, 0.2537f to 0.4440f, 0.2463f to 0.4469f, 0.2431f to 0.4390f, 0.2445f to 0.4094f, 0.2408f to 0.4044f, 0.2296f to 0.4042f, 0.2370f to 0.3697f, 0.2278f to 0.3725f, 0.2215f to 0.3872f, 0.2155f to 0.3900f, 0.2110f to 0.3836f, 0.2083f to 0.3644f, 0.2128f to 0.3346f, 0.2247f to 0.3195f, 0.2306f to 0.3230f, 0.2346f to 0.3217f, 0.2353f to 0.3246f, 0.2386f to 0.3163f, 0.2453f to 0.3169f, 0.2473f to 0.3203f, 0.2504f to 0.3184f, 0.2564f to 0.3491f, 0.2596f to 0.3071f, 0.2774f to 0.2852f, 0.2782f to 0.2670f, 0.2777f to 0.2743f, 0.2864f to 0.2543f, 0.2979f to 0.2464f, 0.2964f to 0.2422f, 0.2999f to 0.2347f, 0.3142f to 0.2240f, 0.3099f to 0.2301f, 0.3114f to 0.2355f, 0.3280f to 0.2195f, 0.3269f to 0.2140f, 0.3226f to 0.2214f, 0.3181f to 0.2200f, 0.3231f to 0.2175f, 0.3188f to 0.2137f, 0.3169f to 0.2179f, 0.3198f to 0.2016f, 0.3074f to 0.2059f, 0.3162f to 0.1959f, 0.3316f to 0.1949f, 0.3413f to 0.1880f, 0.3306f to 0.2093f, 0.3433f to 0.2121f, 0.3438f to 0.2166f, 0.3471f to 0.2111f, 0.3471f to 0.2073f, 0.3445f to 0.2098f, 0.3472f to 0.2049f, 0.3459f to 0.1978f, 0.3420f to 0.1991f, 0.3405f to 0.1951f, 0.3438f to 0.1912f, 0.3445f to 0.1871f, 0.3414f to 0.1876f, 0.3456f to 0.1766f, 0.3429f to 0.1678f, 0.3379f to 0.1651f, 0.3361f to 0.1341f, 0.3260f to 0.1472f, 0.3236f to 0.1420f, 0.3255f to 0.1327f, 0.3186f to 0.1229f, 0.3174f to 0.1254f, 0.3102f to 0.1238f, 0.3054f to 0.1341f, 0.3064f to 0.1389f, 0.3012f to 0.1465f, 0.3037f to 0.1513f, 0.3016f to 0.1599f, 0.2918f to 0.1676f, 0.2906f to 0.1819f, 0.2861f to 0.1884f, 0.2835f to 0.1793f, 0.2864f to 0.1801f, 0.2844f to 0.1767f, 0.2867f to 0.1658f, 0.2809f to 0.1642f, 0.2715f to 0.1537f, 0.2682f to 0.1547f, 0.2692f to 0.1461f, 0.2664f to 0.1443f, 0.2770f to 0.1268f, 0.2999f to 0.1057f, 0.2928f to 0.1184f, 0.2962f to 0.1212f, 0.3017f to 0.1161f, 0.3076f to 0.1178f, 0.3029f to 0.1043f, 0.3049f to 0.1074f, 0.3057f to 0.1025f, 0.3070f to 0.1048f, 0.3119f to 0.0999f, 0.3163f to 0.0859f, 0.3220f to 0.0876f, 0.3193f to 0.0943f, 0.3243f to 0.0826f, 0.3278f to 0.0886f, 0.3249f to 0.0873f, 0.3270f to 0.0925f, 0.3213f to 0.0986f, 0.3274f to 0.0940f, 0.3301f to 0.0961f, 0.3285f to 0.0923f, 0.3310f to 0.0981f, 0.3250f to 0.1075f, 0.3171f to 0.1083f, 0.3139f to 0.1138f, 0.3229f to 0.1143f, 0.3257f to 0.1242f, 0.3369f to 0.1308f, 0.3324f to 0.1180f, 0.3389f to 0.1256f, 0.3416f to 0.1179f, 0.3389f to 0.1037f, 0.3452f to 0.1111f, 0.3531f to 0.1017f, 0.3434f to 0.0914f, 0.3463f to 0.0886f, 0.3455f to 0.0820f, 0.3402f to 0.0760f, 0.3368f to 0.0773f, 0.3331f to 0.0664f, 0.3157f to 0.0651f, 0.3109f to 0.0680f, 0.3048f to 0.0765f, 0.3086f to 0.0793f, 0.3042f to 0.0804f, 0.3099f to 0.0849f, 0.3003f to 0.0982f, 0.3021f to 0.0912f, 0.2981f to 0.0859f, 0.2976f to 0.0750f, 0.3094f to 0.0642f, 0.3014f to 0.0641f, 0.2879f to 0.0862f, 0.2846f to 0.0848f, 0.2797f to 0.0892f, 0.2812f to 0.0926f, 0.2715f to 0.0956f, 0.2638f to 0.0900f, 0.2670f to 0.0883f, 0.2736f to 0.0920f, 0.2758f to 0.0862f, 0.2779f to 0.0872f, 0.2795f to 0.0842f, 0.2756f to 0.0790f, 0.2821f to 0.0660f, 0.2745f to 0.0679f, 0.2712f to 0.0752f, 0.2700f to 0.0690f, 0.2625f to 0.0699f, 0.2594f to 0.0631f, 0.2474f to 0.0622f),
    listOf(0.4226f to 0.0235f, 0.4040f to 0.0254f, 0.4052f to 0.0284f, 0.4013f to 0.0256f, 0.3945f to 0.0296f, 0.3664f to 0.0252f, 0.3322f to 0.0292f, 0.3291f to 0.0306f, 0.3325f to 0.0345f, 0.3307f to 0.0361f, 0.3258f to 0.0312f, 0.3164f to 0.0372f, 0.3185f to 0.0445f, 0.3293f to 0.0472f, 0.3247f to 0.0465f, 0.3242f to 0.0496f, 0.3175f to 0.0528f, 0.3077f to 0.0497f, 0.3069f to 0.0557f, 0.3017f to 0.0567f, 0.3028f to 0.0512f, 0.2945f to 0.0550f, 0.2919f to 0.0516f, 0.2907f to 0.0561f, 0.2954f to 0.0598f, 0.3014f to 0.0578f, 0.3021f to 0.0624f, 0.3065f to 0.0612f, 0.3105f to 0.0540f, 0.3095f to 0.0611f, 0.3295f to 0.0619f, 0.3339f to 0.0588f, 0.3327f to 0.0559f, 0.3168f to 0.0550f, 0.3323f to 0.0532f, 0.3364f to 0.0559f, 0.3397f to 0.0493f, 0.3533f to 0.0402f, 0.3808f to 0.0293f, 0.3672f to 0.0360f, 0.3704f to 0.0376f, 0.3682f to 0.0398f, 0.3533f to 0.0442f, 0.3557f to 0.0474f, 0.3517f to 0.0483f, 0.3578f to 0.0552f, 0.3737f to 0.0572f, 0.3717f to 0.0760f, 0.3752f to 0.0795f, 0.3762f to 0.0771f, 0.3778f to 0.0813f, 0.3725f to 0.0808f, 0.3701f to 0.0863f, 0.3760f to 0.0868f, 0.3751f to 0.0831f, 0.3775f to 0.0869f, 0.3699f to 0.0961f, 0.3679f to 0.1082f, 0.3724f to 0.1345f, 0.3809f to 0.1395f, 0.3964f to 0.1082f, 0.4015f to 0.1082f, 0.4149f to 0.0938f, 0.4267f to 0.0911f, 0.4364f to 0.0839f, 0.4299f to 0.0820f, 0.4305f to 0.0790f, 0.4375f to 0.0822f, 0.4360f to 0.0734f, 0.4421f to 0.0640f, 0.4493f to 0.0596f, 0.4477f to 0.0575f, 0.4446f to 0.0605f, 0.4443f to 0.0515f, 0.4467f to 0.0512f, 0.4473f to 0.0552f, 0.4494f to 0.0505f, 0.4454f to 0.0433f, 0.4632f to 0.0308f, 0.4493f to 0.0284f, 0.4459f to 0.0318f, 0.4480f to 0.0263f, 0.4226f to 0.0235f),
    listOf(0.2693f to 0.0482f, 0.2560f to 0.0553f, 0.2646f to 0.0564f, 0.2632f to 0.0589f, 0.2694f to 0.0626f, 0.2873f to 0.0558f, 0.2837f to 0.0547f, 0.2841f to 0.0504f, 0.2798f to 0.0564f, 0.2765f to 0.0564f, 0.2710f to 0.0520f, 0.2737f to 0.0479f, 0.2693f to 0.0482f),
    listOf(0.2497f to 0.3599f, 0.2426f to 0.3679f, 0.2509f to 0.3635f, 0.2592f to 0.3699f, 0.2615f to 0.3794f, 0.2716f to 0.3782f, 0.2607f to 0.3635f, 0.2497f to 0.3599f),
    listOf(0.2737f to 0.3797f, 0.2749f to 0.3877f, 0.2700f to 0.3875f, 0.2705f to 0.3906f, 0.2756f to 0.3908f, 0.2777f to 0.3947f, 0.2799f to 0.3897f, 0.2858f to 0.3910f, 0.2819f to 0.3809f, 0.2737f to 0.3797f),
    listOf(0.2658f to 0.2041f, 0.2686f to 0.2088f, 0.2671f to 0.2171f, 0.2611f to 0.2164f, 0.2610f to 0.2108f, 0.2527f to 0.2164f, 0.2508f to 0.2147f, 0.2602f to 0.2081f, 0.2592f to 0.2059f, 0.2658f to 0.2041f),
    listOf(0.2949f to 0.0640f, 0.2879f to 0.0665f, 0.2870f to 0.0702f, 0.2838f to 0.0695f, 0.2863f to 0.0778f, 0.2933f to 0.0746f, 0.2971f to 0.0665f, 0.2949f to 0.0640f),
)
private val NORTH_AMERICA_LABEL = 0.2604f to 0.1757f

private val REGIONS = listOf(
    MapRegion("Africa", AFRICA_POLYGONS, AFRICA_LABEL),
    MapRegion("Asia", ASIA_POLYGONS, ASIA_LABEL),
    MapRegion("Oceania", OCEANIA_POLYGONS, OCEANIA_LABEL),
    MapRegion("Europe", EUROPE_POLYGONS, EUROPE_LABEL),
    MapRegion("South America", SOUTH_AMERICA_POLYGONS, SOUTH_AMERICA_LABEL),
    MapRegion("North America", NORTH_AMERICA_POLYGONS, NORTH_AMERICA_LABEL),
)
