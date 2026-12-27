package com.so2helper.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.so2helper.app.ui.theme.LocalHighContrast
import com.so2helper.app.ui.theme.So2Ember
import com.so2helper.app.ui.theme.So2Ink
import com.so2helper.app.ui.theme.So2Surface2
import com.so2helper.app.ui.theme.So2TextLow
import com.so2helper.app.ui.theme.So2TextMid

@Composable
fun NeonCard(
  modifier: Modifier = Modifier,
  glow: Boolean = true,
  contentPadding: PaddingValues = PaddingValues(14.dp),
  content: @Composable ColumnScope.() -> Unit
) {
  val hc = LocalHighContrast.current
  val primary = MaterialTheme.colorScheme.primary
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = BorderStroke(if (hc) 2.dp else 1.dp, primary.copy(alpha = if (hc) 0.9f else 0.22f))
  ) {
    Column(
      Modifier.drawBehind {
        if (glow && !hc) {
          drawRect(
            Brush.radialGradient(
              listOf(primary.copy(alpha = 0.10f), Color.Transparent),
              center = Offset(size.width * 0.15f, 0f), radius = size.width * 0.9f
            )
          )
        }
      }.padding(contentPadding),
      content = content
    )
  }
}

@Composable
fun CardHeader(icon: ImageVector, title: String, trailing: (@Composable () -> Unit)? = null) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(
      title.uppercase(), style = MaterialTheme.typography.labelMedium, letterSpacing = 1.6.sp,
      color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
    )
    if (trailing != null) trailing()
  }
  Spacer(Modifier.height(10.dp))
}

@Composable
fun SectionLabel(text: String) {
  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
    Box(Modifier.size(width = 3.dp, height = 14.dp).background(MaterialTheme.colorScheme.primary))
    Spacer(Modifier.width(8.dp))
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp,
      color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
  }
}

@Composable
fun GlowButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, danger: Boolean = false) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(), label = "press")
  val c1 = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
  val c2 = if (danger) Color(0xFFFF8A5C) else So2Ember
  Box(
    modifier.fillMaxWidth().heightIn(min = 56.dp)
      .graphicsLayer { scaleX = scale; scaleY = scale }
      .shadowGlow(if (enabled) 14.dp else 0.dp, c1)
      .clip(RoundedCornerShape(16.dp))
      .background(if (enabled) Brush.horizontalGradient(listOf(c1, c2)) else Brush.horizontalGradient(listOf(So2Surface2, So2Surface2)))
      .clickable(interactionSource = interaction, indication = ripple(), enabled = enabled, onClick = onClick)
      .padding(horizontal = 18.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(icon, null, tint = if (enabled) So2Ink else So2TextLow)
      Spacer(Modifier.width(10.dp))
      Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.5.sp, color = if (enabled) So2Ink else So2TextLow)
    }
  }
}

@Composable
fun OutlineGlowButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = MaterialTheme.colorScheme.error) {
  val c = if (enabled) color else So2TextLow
  Box(
    modifier.fillMaxWidth().heightIn(min = 52.dp)
      .clip(RoundedCornerShape(16.dp))
      .border(1.5.dp, c.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
      .background(c.copy(alpha = 0.07f))
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = 18.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(icon, null, tint = c)
      Spacer(Modifier.width(10.dp))
      Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, color = c)
    }
  }
}

private fun Modifier.shadowGlow(elevation: Dp, color: Color): Modifier =
  this.shadow(
    elevation = elevation,
    shape = RoundedCornerShape(16.dp),
    clip = false,
    ambientColor = color.copy(alpha = 0.5f),
    spotColor = color.copy(alpha = 0.7f)
  )

@Composable
fun NeonSwitchRow(icon: ImageVector, title: String, subtitle: String? = null, checked: Boolean, enabled: Boolean = true, onCheckedChange: ((Boolean) -> Unit)?) {
  Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Icon(icon, null, tint = if (enabled) MaterialTheme.colorScheme.primary else So2TextLow, modifier = Modifier.size(20.dp))
    Spacer(Modifier.width(12.dp))
    Column(Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge, color = if (enabled) MaterialTheme.colorScheme.onSurface else So2TextMid)
      if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.width(8.dp))
    Switch(
      checked = checked, onCheckedChange = onCheckedChange, enabled = enabled,
      colors = SwitchDefaults.colors(
        checkedTrackColor = MaterialTheme.colorScheme.primary, checkedThumbColor = So2Ink,
        checkedBorderColor = MaterialTheme.colorScheme.primary, uncheckedTrackColor = So2Surface2,
        uncheckedThumbColor = So2TextMid, uncheckedBorderColor = MaterialTheme.colorScheme.outline
      )
    )
  }
}

@Composable
fun NeonSliderRow(icon: ImageVector, title: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
  Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
      Spacer(Modifier.width(12.dp))
      Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
      Text(valueText, style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Monospace,
        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    }
    Slider(
      value = value, onValueChange = onValueChange, valueRange = range,
      colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = So2Surface2, activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent
      )
    )
  }
}

@Composable
fun MiniIconBtn(icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, size: Int = 34, tint: Color = MaterialTheme.colorScheme.primary) {
  val c = if (enabled) tint else So2TextLow
  Surface(
    modifier = modifier.size(size.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onClick),
    shape = CircleShape, color = So2Surface2, border = BorderStroke(1.dp, c.copy(alpha = 0.4f))
  ) {
    Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = c, modifier = Modifier.size((size * 0.52f).dp)) }
  }
}

@Composable
fun Stepper(valueText: String, onMinus: () -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier) {
  Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    MiniIconBtn(Icons.Rounded.Remove, onMinus)
    Text(valueText, modifier = Modifier.widthIn(min = 64.dp), textAlign = TextAlign.Center,
      fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
      style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    MiniIconBtn(Icons.Rounded.Add, onPlus)
  }
}

@Composable
fun PanelBtn(label: String, icon: ImageVector, color: Color, enabled: Boolean, onClick: () -> Unit) {
  val c = if (enabled) color else So2TextLow
  Row(
    Modifier.clip(RoundedCornerShape(11.dp))
      .border(1.dp, c.copy(alpha = 0.5f), RoundedCornerShape(11.dp))
      .background(c.copy(alpha = 0.10f))
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(icon, null, tint = c, modifier = Modifier.size(15.dp))
    Spacer(Modifier.width(6.dp))
    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = c)
  }
}

@Composable
fun StatusDot(color: Color, pulsing: Boolean, modifier: Modifier = Modifier) {
  val pulse by animateFloatAsState(if (pulsing) 1f else 0f, tween(500), label = "dot")
  Box(modifier.size(12.dp), contentAlignment = Alignment.Center) {
    if (pulsing) Box(Modifier.size(12.dp).drawBehind { drawCircle(color.copy(alpha = 0.30f * pulse), radius = size.minDimension / 2f) })
    Box(Modifier.size(7.dp).clip(CircleShape).background(color))
  }
}

@Composable
fun EmptyData(text: String) {
  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
    Icon(Icons.Rounded.Info, null, tint = So2TextLow, modifier = Modifier.size(16.dp))
    Spacer(Modifier.width(8.dp))
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
fun InfoBanner(text: String, color: Color, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
    color = color.copy(alpha = 0.08f), border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
  ) {
    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Rounded.Info, null, tint = color, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(10.dp))
      Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
  }
}

@Composable
fun StringChips(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    options.forEachIndexed { i, label ->
      FilterChip(
        selected = i == selectedIndex, onClick = { onSelect(i) },
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
          selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
      )
    }
  }
}

@Composable
fun NeonScrollColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
  val state = rememberScrollState()
  val primary = MaterialTheme.colorScheme.primary
  Column(
    modifier.verticalScroll(state).drawWithContent {
      drawContent()
      if (state.maxValue > 0) {
        val trackH = size.height
        val thumbH = (trackH * 0.22f).coerceAtLeast(28.dp.toPx()).coerceAtMost(trackH)
        val frac = state.value.toFloat() / state.maxValue
        val y = (trackH - thumbH) * frac
        val w = 3.dp.toPx()
        drawRoundRect(primary.copy(alpha = 0.18f), topLeft = Offset(size.width - w, 0f), size = Size(w, trackH), cornerRadius = CornerRadius(w / 2f))
        drawRoundRect(primary.copy(alpha = 0.85f), topLeft = Offset(size.width - w, y), size = Size(w, thumbH), cornerRadius = CornerRadius(w / 2f))
      }
    }.padding(end = 7.dp),
    content = content
  )
}

@Composable
fun Modifier.staggeredEnter(visible: Boolean, index: Int): Modifier {
  val a by animateFloatAsState(if (visible) 1f else 0f, tween(420, delayMillis = index * 70), label = "enter")
  return this.graphicsLayer { alpha = a; translationY = (1f - a) * 48f }
}
