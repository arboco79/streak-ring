package de.zeitseit.widget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Dialog for a custom ring colour: a saturation/brightness field, a hue bar and a HEX field
 * for exact values. [onPick] receives an opaque ARGB colour.
 */
@Composable
fun ColorPickerDialog(initial: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    var hsv by remember { mutableStateOf(argbToHsv(initial)) }
    var hex by remember { mutableStateOf(toHex(initial)) }
    val hexValid = parseHex(hex) != null

    fun update(new: Hsv) {
        hsv = new
        hex = toHex(hsvToArgb(new))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.custom_color)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // The field takes only the height left after the hue bar and the HEX row,
                // so those stay visible in landscape and at large font sizes.
                SaturationValueField(hsv, ::update, Modifier.weight(1f, fill = false))
                HueBar(hsv, ::update)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(hsvToArgb(hsv)))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    )
                    OutlinedTextField(
                        value = hex,
                        onValueChange = {
                            hex = it.take(7)
                            parseHex(hex)?.let { c -> hsv = argbToHsv(c) }
                        },
                        label = { Text(stringResource(R.string.hex_label)) },
                        singleLine = true,
                        isError = !hexValid,
                        modifier = Modifier.width(160.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { parseHex(hex)?.let(onPick) }, enabled = hexValid) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Square field: saturation grows to the right, brightness to the top. */
@Composable
private fun SaturationValueField(hsv: Hsv, onChange: (Hsv) -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.saturation_brightness)
    fun pick(pos: Offset, size: Size) = onChange(
        hsv.copy(
            s = (pos.x / size.width).coerceIn(0f, 1f),
            v = 1f - (pos.y / size.height).coerceIn(0f, 1f),
        ),
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .height(180.dp)
            .clip(RoundedCornerShape(12.dp))
            .semantics { contentDescription = description }
            .pointerInput(hsv.h) {
                detectTapGestures { pick(it, Size(size.width.toFloat(), size.height.toFloat())) }
            }
            .pointerInput(hsv.h) {
                detectDragGestures { change, _ -> pick(change.position, Size(size.width.toFloat(), size.height.toFloat())) }
            },
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, Color(hsvToArgb(Hsv(hsv.h, 1f, 1f))))))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val c = Offset(hsv.s * size.width, (1f - hsv.v) * size.height)
        drawCircle(Color.White, radius = 12.dp.toPx(), center = c, style = Stroke(3.dp.toPx()))
        drawCircle(Color.Black.copy(alpha = 0.4f), radius = 13.5.dp.toPx(), center = c, style = Stroke(1.dp.toPx()))
    }
}

/** Rainbow bar for the hue. */
@Composable
private fun HueBar(hsv: Hsv, onChange: (Hsv) -> Unit) {
    val description = stringResource(R.string.hue)
    val rainbow = remember { (0..6).map { Color(hsvToArgb(Hsv(it * 60f, 1f, 1f))) } }
    fun pick(x: Float, width: Float) = onChange(hsv.copy(h = (x / width).coerceIn(0f, 1f) * 359.9f))
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics { contentDescription = description }
            .pointerInput(hsv.s, hsv.v) { detectTapGestures { pick(it.x, size.width.toFloat()) } }
            .pointerInput(hsv.s, hsv.v) { detectDragGestures { change, _ -> pick(change.position.x, size.width.toFloat()) } },
    ) {
        val barTop = size.height * 0.25f
        val barHeight = size.height * 0.5f
        drawRoundRect(
            brush = Brush.horizontalGradient(rainbow),
            topLeft = Offset(0f, barTop),
            size = Size(size.width, barHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barHeight / 2),
        )
        val c = Offset(hsv.h / 360f * size.width, size.height / 2)
        drawCircle(Color(hsvToArgb(Hsv(hsv.h, 1f, 1f))), radius = 12.dp.toPx(), center = c)
        drawCircle(Color.White, radius = 12.dp.toPx(), center = c, style = Stroke(3.dp.toPx()))
    }
}
