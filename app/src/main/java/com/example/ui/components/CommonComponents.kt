package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AiCyan
import com.example.ui.theme.AiIndigo
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.LocalNabdhColors
import com.example.ui.theme.VerifiedBlue
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val AvatarPalette = listOf(
    Color(0xFF036654),
    Color(0xFF0F766E),
    Color(0xFF0369A1),
    Color(0xFF4338CA),
    Color(0xFF9333EA),
    Color(0xFFBE123C),
    Color(0xFFB45309),
    Color(0xFF15803D)
)

@Composable
fun NabdhAvatar(
    name: String,
    size: Dp = 48.dp,
    isOnline: Boolean = false,
    isAi: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = LocalNabdhColors.current
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        if (isAi) {
            Image(
                painter = painterResource(id = R.drawable.img_nabdh_ai_avatar),
                contentDescription = "Nabdh AI",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(AiCyan, AiIndigo)),
                        shape = CircleShape
                    )
            )
        } else {
            val bgColor = AvatarPalette[abs(name.hashCode()) % AvatarPalette.size]
            val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "ن"
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (isOnline && !isAi) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.28f).dp.coerceIn(10.dp, 14.dp))
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(ext.onlineDot)
            )
        }
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Rounded.Verified,
        contentDescription = "Verified",
        tint = VerifiedBlue,
        modifier = modifier.size(16.dp)
    )
}

@Composable
fun MessageTicks(status: String, modifier: Modifier = Modifier) {
    val ext = LocalNabdhColors.current
    val (icon, tint) = when (status) {
        "READ" -> Icons.Rounded.DoneAll to ext.readTick
        "DELIVERED" -> Icons.Rounded.DoneAll to MaterialTheme.colorScheme.onSurfaceVariant
        else -> Icons.Rounded.Done to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Icon(
        imageVector = icon,
        contentDescription = status,
        tint = tint,
        modifier = modifier.size(15.dp)
    )
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    retryLabel: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            if (onRetry != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onRetry) { Text(retryLabel) }
            }
        }
    }
}

/**
 * Deterministic visual QR-style code card for invites & profile sharing.
 */
@Composable
fun QrCodeMatrix(
    seedText: String,
    size: Dp = 180.dp,
    modifier: Modifier = Modifier
) {
    val grid = 15
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = this.size.width / grid
            val hash = seedText.hashCode()
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val isCorner =
                        (r < 4 && c < 4) ||
                            (r < 4 && c >= grid - 4) ||
                            (r >= grid - 4 && c < 4)
                    val filled = if (isCorner) {
                        val lr = if (r >= grid - 4) r - (grid - 4) else r
                        val lc = if (c >= grid - 4) c - (grid - 4) else c
                        lr == 0 || lr == 3 || lc == 0 || lc == 3 || (lr in 1..2 && lc in 1..2)
                    } else {
                        ((r * 31 + c * 17 + abs(hash)) % 7) in listOf(0, 2, 5)
                    }
                    if (filled) {
                        drawRect(
                            color = EmeraldDeep,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell * 0.92f, cell * 0.92f)
                        )
                    }
                }
            }
        }
    }
}

fun formatMessageTime(ts: Timestamp?): String {
    val date = ts?.toDate() ?: Date()
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
}

fun formatShortDate(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(epochMs))
}
