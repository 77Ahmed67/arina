package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GameCatalog
import com.example.data.model.WeaponConfig
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ChakraPetchFontFamily

@Composable
fun WeaponSilhouetteCanvas(
    weaponId: String,
    config: WeaponConfig?,
    modifier: Modifier = Modifier,
) {
    val spec = GameCatalog.weaponById(weaponId)
    val skin = GameCatalog.skinById(config?.skinId ?: "obsidian")
    val bodyColor = skin.bodyColor
    val accent = skin.accentColor
    val hasScope = config?.scopeId != null && config.scopeId != "none"
    val hasSuppressor = config?.muzzleId == "suppressor"
    val hasComp = config?.muzzleId == "compensator"
    val hasLaser = config?.laserId != null && config.laserId != "none"

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.50f

        // Subtle tech glow behind weapon
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(w * 0.5f, cy),
                radius = w * 0.44f,
            ),
            center = Offset(w * 0.5f, cy),
            radius = w * 0.44f,
        )

        val bodyHeight = when (weaponId) {
            "hornet" -> h * 0.16f
            "kodiak" -> h * 0.26f
            "piranha" -> h * 0.24f
            "stingray" -> h * 0.15f
            else -> h * 0.20f
        }
        val bodyWidth = when (weaponId) {
            "hornet" -> w * 0.42f
            "stingray" -> w * 0.68f
            "kodiak" -> w * 0.56f
            "piranha" -> w * 0.52f
            else -> w * 0.54f
        }
        val bodyLeft = (w - bodyWidth) * 0.44f
        val bodyTop = cy - bodyHeight * 0.55f

        // Grip
        val gripPath = Path().apply {
            moveTo(bodyLeft + bodyWidth * 0.18f, bodyTop + bodyHeight * 0.85f)
            lineTo(bodyLeft + bodyWidth * 0.34f, bodyTop + bodyHeight * 0.85f)
            lineTo(bodyLeft + bodyWidth * 0.26f, bodyTop + bodyHeight + h * 0.22f)
            lineTo(bodyLeft + bodyWidth * 0.10f, bodyTop + bodyHeight + h * 0.20f)
            close()
        }
        drawPath(gripPath, color = bodyColor.copy(alpha = 0.92f))
        drawPath(gripPath, color = accent.copy(alpha = 0.5f), style = Stroke(width = 2f))

        // Stock (for rifles/heavy weapons)
        if (weaponId != "hornet") {
            drawRoundRect(
                color = bodyColor.copy(alpha = 0.85f),
                topLeft = Offset(bodyLeft - w * 0.13f, bodyTop + bodyHeight * 0.15f),
                size = Size(w * 0.15f, bodyHeight * 0.8f),
                cornerRadius = CornerRadius(8f, 8f),
            )
        }

        // Main chassis
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawRoundRect(
            color = accent.copy(alpha = 0.85f),
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(width = 3f),
        )

        // Glowing plasma core strip
        drawRoundRect(
            color = spec.beamColor,
            topLeft = Offset(bodyLeft + bodyWidth * 0.22f, bodyTop + bodyHeight * 0.36f),
            size = Size(bodyWidth * 0.54f, bodyHeight * 0.22f),
            cornerRadius = CornerRadius(6f, 6f),
        )

        // Barrel
        val barrelStart = bodyLeft + bodyWidth
        val barrelLen = when (weaponId) {
            "stingray" -> w * 0.22f
            "hornet" -> w * 0.08f
            else -> w * 0.14f
        }
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset(barrelStart - 4f, cy - bodyHeight * 0.28f),
            size = Size(barrelLen, bodyHeight * 0.42f),
            cornerRadius = CornerRadius(4f, 4f),
        )

        // Muzzle attachment
        if (hasSuppressor) {
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(barrelStart + barrelLen - 4f, cy - bodyHeight * 0.34f),
                size = Size(w * 0.10f, bodyHeight * 0.54f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawLine(
                color = accent,
                start = Offset(barrelStart + barrelLen + 4f, cy - bodyHeight * 0.08f),
                end = Offset(barrelStart + barrelLen + w * 0.08f, cy - bodyHeight * 0.08f),
                strokeWidth = 3f,
            )
        } else if (hasComp) {
            drawRoundRect(
                color = accent,
                topLeft = Offset(barrelStart + barrelLen - 2f, cy - bodyHeight * 0.36f),
                size = Size(w * 0.055f, bodyHeight * 0.58f),
                cornerRadius = CornerRadius(3f, 3f),
            )
        }

        // Scope attachment
        if (hasScope) {
            val scopeW = when (config?.scopeId) {
                "thermal_x4" -> bodyWidth * 0.38f
                "holo_x2" -> bodyWidth * 0.26f
                else -> bodyWidth * 0.16f
            }
            val scopeH = h * 0.10f
            val scopeX = bodyLeft + bodyWidth * 0.30f
            drawRoundRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(scopeX, bodyTop - scopeH - 4f),
                size = Size(scopeW, scopeH),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(scopeX, bodyTop - scopeH - 4f),
                size = Size(scopeW, scopeH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 2.5f),
            )
            drawCircle(
                color = spec.beamColor,
                radius = 5f,
                center = Offset(scopeX + scopeW - 6f, bodyTop - scopeH * 0.5f - 4f),
            )
        }

        // Laser sight beam
        if (hasLaser) {
            val startX = barrelStart + barrelLen * 0.6f
            val beamY = bodyTop + bodyHeight * 0.85f
            drawLine(
                color = if (config?.laserId == "pulse_beam") spec.beamColor else Color(0xFF00E5FF),
                start = Offset(startX, beamY),
                end = Offset(w, beamY),
                strokeWidth = if (config?.laserId == "pulse_beam") 4f else 2f,
            )
        }
    }
}

@Composable
fun StatBadge(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ArenaCard)
            .border(1.dp, ArenaOutline, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun RarityChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
        )
    }
}
