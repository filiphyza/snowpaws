package com.snowpaws.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Ice = Color(0xFFE8F4FF)
val Navy = Color(0xFF1E2A5A)
val Muted = Color(0xFF4A5784)
val Shadow = Color(0xFFC9DDF2)
val Sky = Color(0xFF4FA8F0)
val SkyPale = Color(0xFFE2F1FF)
val Shelf = Color(0xFFF7FBFF)
val Sun = Color(0xFFFFC93C)
val SunDark = Color(0xFFD9A21C)
val Leaf = Color(0xFF2E9E6A)
val LeafDark = Color(0xFF1F7A50)
val Berry = Color(0xFFD6336C)

val Rounded: FontFamily = FontFamily.SansSerif

val TitleStyle = TextStyle(fontFamily = Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, color = Navy)
val CardTitleStyle = TextStyle(fontFamily = Rounded, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Navy)
val LabelStyle = TextStyle(fontFamily = Rounded, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Navy)

/** A rounded face with the chunky flat shadow underneath, used for every button and card. */
fun Modifier.chunky(
    radius: Dp = 30.dp,
    face: Color = Color.White,
    shadow: Color = Shadow,
    depth: Dp = 6.dp,
): Modifier = this.drawBehind {
    val r = CornerRadius(radius.toPx())
    drawRoundRect(shadow, topLeft = Offset(0f, depth.toPx()), size = size, cornerRadius = r)
    drawRoundRect(face, size = size, cornerRadius = r)
}
