package com.taskflow.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondary = MaterialTheme.colorScheme.secondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(140.dp)) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = primaryContainer.copy(alpha = 0.6f),
                radius = w * 0.45f,
                center = Offset(w * 0.5f, h * 0.5f)
            )
            drawRoundRect(
                color = primary.copy(alpha = 0.18f),
                topLeft = Offset(w * 0.24f, h * 0.22f),
                size = Size(w * 0.52f, h * 0.56f),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                color = primary,
                topLeft = Offset(w * 0.24f, h * 0.22f),
                size = Size(w * 0.52f, h * 0.56f),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 5f)
            )
            drawLine(
                color = secondary,
                start = Offset(w * 0.36f, h * 0.42f),
                end = Offset(w * 0.46f, h * 0.52f),
                strokeWidth = 7f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = secondary,
                start = Offset(w * 0.46f, h * 0.52f),
                end = Offset(w * 0.64f, h * 0.35f),
                strokeWidth = 7f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = primary.copy(alpha = 0.5f),
                start = Offset(w * 0.34f, h * 0.64f),
                end = Offset(w * 0.66f, h * 0.64f),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
