package com.teamhub.presentation.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.painterResource
import team_hub.composeapp.generated.resources.Res
import team_hub.composeapp.generated.resources.th_logo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Team Hub Brand Constants.
 */
object TeamHubBrand {
    const val APP_NAME = "Team Hub"
    const val TAGLINE = "Beyond projects. A persistent home for teams."
}

/**
 * Geometric, resolution-independent abstract emblem representing interconnected
 * team nodes and persistent architectural continuity.
 */
@Composable
fun TeamHubEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    accentTint: Color = MaterialTheme.colorScheme.secondary,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Interconnected node coordinates (Hexagonal / Polygon Abstract Geometry)
        val pTop = Offset(w * 0.50f, h * 0.12f)
        val pRight = Offset(w * 0.88f, h * 0.38f)
        val pBottomRight = Offset(w * 0.72f, h * 0.85f)
        val pBottomLeft = Offset(w * 0.28f, h * 0.85f)
        val pLeft = Offset(w * 0.12f, h * 0.38f)
        val pCenter = Offset(w * 0.50f, h * 0.52f)

        val strokeWidth = w * 0.08f

        // Outer faceted network ring
        val outerPath = Path().apply {
            moveTo(pTop.x, pTop.y)
            lineTo(pRight.x, pRight.y)
            lineTo(pBottomRight.x, pBottomRight.y)
            lineTo(pBottomLeft.x, pBottomLeft.y)
            lineTo(pLeft.x, pLeft.y)
            close()
        }

        drawPath(
            path = outerPath,
            color = tint,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Core central convergence spokes (representing persistent shared workspace)
        drawLine(
            color = accentTint,
            start = pTop,
            end = pCenter,
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentTint,
            start = pBottomLeft,
            end = pCenter,
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentTint,
            start = pBottomRight,
            end = pCenter,
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )

        // Central hub node
        drawCircle(
            color = tint,
            radius = w * 0.10f,
            center = pCenter
        )
    }
}

/**
 * Standard Brand Identity Header combining the emblem and wordmark.
 */
@Composable
/**
 * Production Brand Logo rendering the custom brand asset.
 */
@Composable
fun TeamHubLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    Image(
        painter = painterResource(Res.drawable.th_logo),
        contentDescription = TeamHubBrand.APP_NAME,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape((size.value * 0.22f).dp)),
    )
}

@Composable
fun TeamHubBrandHeader(
    modifier: Modifier = Modifier,
    emblemSize: Dp = 28.dp,
    showTagline: Boolean = false,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        TeamHubLogo(size = emblemSize)
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = TeamHubBrand.APP_NAME,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (showTagline) {
                Text(
                    text = TeamHubBrand.TAGLINE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}