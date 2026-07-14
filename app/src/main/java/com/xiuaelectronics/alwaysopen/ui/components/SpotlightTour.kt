package com.xiuaelectronics.alwaysopen.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class TourStep(
    val title: String,
    val description: String,
    val rect: androidx.compose.ui.geometry.Rect = androidx.compose.ui.geometry.Rect.Zero,
    val shape: TourShape = TourShape.Rectangle
) {
    enum class TourShape { Rectangle, Circle }
}

@Composable
fun SpotlightTour(
    steps: List<TourStep>,
    onFinish: () -> Unit
) {
    var currentStepIdx by remember { mutableIntStateOf(0) }
    val step = steps.getOrNull(currentStepIdx) ?: return
    var overlayOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOffset = it.positionInRoot() }
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val adjustedRect = step.rect.translate(-overlayOffset)

            val spotlightPath = Path().apply {
                if (step.shape == TourStep.TourShape.Circle) {
                    addOval(adjustedRect)
                } else {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            adjustedRect,
                            androidx.compose.ui.geometry.CornerRadius(16f, 16f)
                        )
                    )
                }
            }

            clipPath(path = spotlightPath, clipOp = androidx.compose.ui.graphics.ClipOp.Difference) {
                drawRect(color = Color.Black.copy(alpha = 0.8f))
            }
        }

        val config = LocalConfiguration.current
        val screenHeightPx = with(LocalDensity.current) { config.screenHeightDp.dp.toPx() }
        val adjustedTop = step.rect.top - overlayOffset.y
        val isTooltipAbove = adjustedTop > screenHeightPx / 2
        val verticalOffset = if (isTooltipAbove) (-250).dp else 200.dp

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(32.dp)
                .offset(y = if (step.rect == androidx.compose.ui.geometry.Rect.Zero) 0.dp else verticalOffset)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(step.title, fontWeight = FontWeight.Black, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(step.description, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (currentStepIdx < steps.size - 1) {
                    TextButton(onClick = onFinish) { Text("Saltar", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Button(
                        onClick = { currentStepIdx++ },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Siguiente") }
                } else {
                    Button(
                        onClick = onFinish,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) { Text("¡Entendido!") }
                }
            }
        }
    }
}

