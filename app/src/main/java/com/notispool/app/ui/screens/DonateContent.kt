package com.notispool.app.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.R
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import com.notispool.app.ui.theme.SpoolThemeMetaCurrent
import com.notispool.app.util.UpdateChecker
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val BmcYellow = Color(0xFFFFDD00)
private val BmcInk = Color(0xFF0D0C22)
private val BmcGold = Color(0xFFFFD54F)

@Composable
internal fun DonatePageContent(
    onOpenUrl: (String) -> Unit,
    onShareApp: () -> Unit,
    onReportBug: () -> Unit,
    onCopyDonation: (label: String, value: String) -> Unit
) {
    val c = SpoolPaletteCurrent
    val hasArt = SpoolThemeMetaCurrent.hasArt
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current

    val motionOn = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }

    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1600L)
            copied = false
        }
    }

    val motion = rememberDonateMotionState(motionOn)
    val phase = motion.phase
    val sheenProgress = motion.sheenProgress
    val steamPhase = motion.steamPhase
    val floatPhase = motion.floatPhase

    val cardBg = if (hasArt) c.surface.copy(alpha = 0.90f) else c.surface
    val cardBorder = if (hasArt) c.lineSoft.copy(alpha = 0.65f) else c.lineSoft
    val borderColors = listOf(BmcYellow, c.accent, BmcGold, c.violet, BmcYellow)
    val outerShape = RoundedCornerShape(24.dp)
    val innerShape = RoundedCornerShape(22.2.dp)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        // Animated Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(
                        elevation = if (c.isDark) 10.dp else 4.dp,
                        shape = outerShape,
                        ambientColor = Color.Black.copy(alpha = if (c.isDark) 0.35f else 0.08f),
                        spotColor = BmcYellow.copy(alpha = if (c.isDark) 0.14f else 0.18f)
                    )
                    .clip(outerShape)
                    .drawBehind {
                        val angle = phase * 2f * PI.toFloat()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val rx = size.width * 0.65f
                        val ry = size.height * 0.65f
                        val start = Offset(cx + cos(angle) * rx, cy + sin(angle) * ry)
                        val end = Offset(cx - cos(angle) * rx, cy - sin(angle) * ry)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = borderColors,
                                start = start,
                                end = end
                            )
                        )
                    }
                    .padding(1.8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(innerShape)
                        .background(cardBg)
                ) {
                    // Top warm glow + subtle floating sparkles
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BmcYellow.copy(alpha = if (c.isDark) 0.20f else 0.30f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.28f),
                                radius = size.width * 0.48f
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.28f),
                            radius = size.width * 0.48f
                        )

                        val dots = listOf(
                            Triple(0.11f, 0.22f, 2.6.dp.toPx()) to (0.0f to BmcYellow),
                            Triple(0.89f, 0.36f, 3.0.dp.toPx()) to (0.30f to c.accent),
                            Triple(0.08f, 0.64f, 2.1.dp.toPx()) to (0.55f to c.accent),
                            Triple(0.82f, 0.16f, 2.2.dp.toPx()) to (0.18f to BmcYellow)
                        )
                        dots.forEach { (geom, style) ->
                            val (xFrac, yFrac, radius) = geom
                            val (offset, color) = style
                            val wave = sin((floatPhase + offset) * 2f * PI).toFloat()
                            val dy = wave * 4.5.dp.toPx()
                            val alpha = 0.38f + (wave + 1f) * 0.21f
                            drawCircle(
                                color = color.copy(alpha = alpha),
                                radius = radius,
                                center = Offset(size.width * xFrac, size.height * yFrac + dy)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // BMC yellow rounded icon badge with gentle steam
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(18.dp),
                                    spotColor = BmcYellow.copy(alpha = 0.45f),
                                    ambientColor = BmcYellow.copy(alpha = 0.2f)
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .background(BmcYellow),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 8.dp)
                                    .width(26.dp)
                                    .height(10.dp)
                            ) {
                                val xs = listOf(0.28f, 0.50f, 0.72f)
                                val offsets = listOf(0f, 0.33f, 0.66f)
                                xs.forEachIndexed { idx, xFrac ->
                                    val t = (steamPhase + offsets[idx]) % 1f
                                    val alpha = (sin(t * PI).toFloat() * 0.7f).coerceIn(0f, 0.75f)
                                    val yShift = (1f - t) * 4.dp.toPx()
                                    val x = size.width * xFrac
                                    val p = Path().apply {
                                        moveTo(x, size.height * 0.72f + yShift * 0.4f)
                                        cubicTo(
                                            x + 1.6.dp.toPx(), size.height * 0.42f,
                                            x - 1.4.dp.toPx(), size.height * 0.25f,
                                            x + 0.4.dp.toPx(), 1.dp.toPx() + yShift * 0.2f
                                        )
                                    }
                                    drawPath(
                                        path = p,
                                        color = BmcInk.copy(alpha = alpha),
                                        style = Stroke(width = 1.45.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Image(
                                painter = painterResource(R.drawable.ic_buymeacoffee),
                                contentDescription = "Buy Me a Coffee",
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .size(34.dp)
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Support Notispool",
                            color = c.text,
                            fontSize = 19.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.25).sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "100% local, open-source & ad-free. If the app helps you recover messages, a coffee keeps updates coming.",
                            color = c.muted,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )

                        Spacer(Modifier.height(18.dp))

                        // Primary Buy Me a Coffee CTA button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    spotColor = BmcYellow.copy(alpha = 0.35f)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(BmcYellow)
                                .drawBehind {
                                    if (sheenProgress in -0.2f..1.45f) {
                                        val w = size.width * 0.38f
                                        val x = size.width * sheenProgress - w * 0.5f
                                        drawRect(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.42f),
                                                    Color.Transparent
                                                ),
                                                start = Offset(x, 0f),
                                                end = Offset(x + w, size.height)
                                            )
                                        )
                                    }
                                }
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenUrl(UpdateChecker.BUY_ME_A_COFFEE_URL)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_buymeacoffee),
                                    contentDescription = null,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = "Buy me a coffee",
                                    color = BmcInk,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.1).sp
                                )
                            }
                        }

                        Spacer(Modifier.height(11.dp))
                        Text(
                            text = "Cards · Apple Pay · Google Pay  •  Always optional",
                            color = c.muted,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Support Link copy row
        item {
            DonateSectionLabel("SUPPORT LINK")
            DonateGroupCard(bg = cardBg, border = cardBorder) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            copied = true
                            onCopyDonation("Support link", UpdateChecker.BUY_ME_A_COFFEE_URL)
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(BmcYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_buymeacoffee),
                            contentDescription = null,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Buy Me a Coffee",
                            color = c.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (copied) "Link copied to clipboard" else UpdateChecker.BUY_ME_A_COFFEE_DISPLAY,
                            color = if (copied) c.mint else c.muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = if (copied) "Copied" else "Copy link",
                        tint = if (copied) c.mint else c.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Free ways to help
        item {
            DonateSectionLabel("FREE WAYS TO HELP")
            DonateGroupCard(bg = cardBg, border = cardBorder) {
                DonateHelpRow(
                    icon = Icons.Rounded.Star,
                    iconTint = c.amber,
                    title = "Star on GitHub",
                    subtitle = "Helps others discover Notispool",
                    onClick = { onOpenUrl(UpdateChecker.GITHUB_REPO_URL) }
                )
                HorizontalDivider(
                    color = c.lineSoft,
                    thickness = 0.6.dp,
                    modifier = Modifier.padding(start = 65.dp, end = 14.dp)
                )
                DonateHelpRow(
                    icon = Icons.Rounded.Share,
                    iconTint = c.cyan,
                    title = "Share Notispool",
                    subtitle = "Tell a friend who misses deleted chats",
                    onClick = onShareApp
                )
                HorizontalDivider(
                    color = c.lineSoft,
                    thickness = 0.6.dp,
                    modifier = Modifier.padding(start = 65.dp, end = 14.dp)
                )
                DonateHelpRow(
                    icon = Icons.Rounded.BugReport,
                    iconTint = c.mint,
                    title = "Report a Bug",
                    subtitle = "Send feedback & device info",
                    onClick = onReportBug
                )
            }
        }
    }
}

private data class DonateMotionState(
    val phase: Float,
    val sheenProgress: Float,
    val steamPhase: Float,
    val floatPhase: Float
)

@Composable
private fun rememberDonateMotionState(motionOn: Boolean): DonateMotionState {
    if (!motionOn) {
        return DonateMotionState(
            phase = 0.25f,
            sheenProgress = -1f,
            steamPhase = 0.4f,
            floatPhase = 0.3f
        )
    }
    val transition = rememberInfiniteTransition(label = "donate_fx")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "border_phase"
    )
    val sheenProgress by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 2.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cta_sheen"
    )
    val steamPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cup_steam"
    )
    val floatPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkles"
    )
    return DonateMotionState(
        phase = phase,
        sheenProgress = sheenProgress,
        steamPhase = steamPhase,
        floatPhase = floatPhase
    )
}

@Composable
private fun DonateSectionLabel(text: String) {
    Text(
        text = text,
        color = SpoolPaletteCurrent.muted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.85.sp,
        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 7.dp)
    )
}

@Composable
private fun DonateGroupCard(
    bg: Color,
    border: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(0.8.dp, border, RoundedCornerShape(18.dp)),
        content = content
    )
}

@Composable
private fun DonateHelpRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = c.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = c.muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = c.dim,
            modifier = Modifier.size(19.dp)
        )
    }
}
