package com.notispool.app.ui.screens

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.notispool.app.R
import com.notispool.app.ui.theme.SpoolPaletteCurrent
import com.notispool.app.ui.theme.SpoolThemeMetaCurrent
import com.notispool.app.util.UpdateChecker
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

private val BmcYellow = Color(0xFFFFDD00)
private val BmcInk = Color(0xFF0D0C22)
private val BmcGold = Color(0xFFFFB300)
private val BinanceObsidian = Color(0xFF181A20)
private val BinanceYellow = Color(0xFFF0B90B)

private val SteamXs = floatArrayOf(0.25f, 0.50f, 0.75f)
private val SteamOffsets = floatArrayOf(0f, 0.34f, 0.68f)

private enum class ParticleKind { HEART, SPARKLE, DOT }

private data class FloatingParticle(
    val xFrac: Float,
    val phaseOffset: Float,
    val speed: Float,
    val swayAmpDp: Float,
    val sizeDp: Float,
    val kind: ParticleKind,
    val useAccent: Boolean
)

private val HeroParticles = listOf(
    FloatingParticle(0.10f, 0.05f, 0.21f, 8f, 9.5f, ParticleKind.HEART, true),
    FloatingParticle(0.88f, 0.24f, 0.19f, 9f, 10f, ParticleKind.HEART, false),
    FloatingParticle(0.20f, 0.48f, 0.25f, 6f, 8f, ParticleKind.SPARKLE, false),
    FloatingParticle(0.80f, 0.62f, 0.23f, 7f, 8.5f, ParticleKind.SPARKLE, true),
    FloatingParticle(0.07f, 0.78f, 0.18f, 6f, 5.5f, ParticleKind.DOT, false),
    FloatingParticle(0.92f, 0.85f, 0.22f, 6f, 6f, ParticleKind.DOT, true),
    FloatingParticle(0.32f, 0.16f, 0.17f, 7f, 7f, ParticleKind.HEART, false),
    FloatingParticle(0.68f, 0.39f, 0.20f, 8f, 7.5f, ParticleKind.SPARKLE, false),
    FloatingParticle(0.52f, 0.72f, 0.16f, 9f, 5f, ParticleKind.DOT, true)
)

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
    val lifecycleOwner = LocalLifecycleOwner.current

    // Vsync-aligned lifecycle-aware clock using raw frame nanos so decorative hero motion
    // stays silky at 60/90/120Hz even when OEM animation scale is 0x, and stops when paused.
    var elapsedSec by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastNs = 0L
            while (true) {
                withFrameNanos { nowNs ->
                    if (lastNs != 0L) {
                        val dt = ((nowNs - lastNs) / 1_000_000_000.0).coerceIn(0.0, 0.05)
                        elapsedSec += dt
                    }
                    lastNs = nowNs
                }
            }
        }
    }

    var copiedKey by remember { mutableStateOf<String?>(null) }
    var copySeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(copySeq) {
        if (copySeq > 0) {
            delay(1600L)
            copiedKey = null
        }
    }

    val cardBg = if (hasArt) c.surface.copy(alpha = 0.90f) else c.surface
    val cardBorder = if (hasArt) c.lineSoft.copy(alpha = 0.65f) else c.lineSoft
    val borderColors = remember(c.accent, c.violet) {
        listOf(BmcYellow, c.accent, c.violet, BmcGold, BmcYellow)
    }
    val particlePath = remember { Path() }
    val steamPath = remember { Path() }
    val outerShape = RoundedCornerShape(24.dp)
    val innerShape = RoundedCornerShape(21.8.dp)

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
                        spotColor = BmcYellow.copy(alpha = if (c.isDark) 0.16f else 0.22f)
                    )
                    .clip(outerShape)
                    .drawWithCache {
                        val centerOffset = Offset(size.width / 2f, size.height / 2f)
                        val diag = hypot(size.width, size.height)
                        val sweepRadius = diag * 0.65f
                        val sweepBrush = Brush.sweepGradient(
                            colors = borderColors,
                            center = centerOffset
                        )
                        onDrawBehind {
                            val deg = ((elapsedSec * 100.0) % 360.0).toFloat()
                            rotate(degrees = deg, pivot = centerOffset) {
                                drawCircle(
                                    brush = sweepBrush,
                                    radius = sweepRadius,
                                    center = centerOffset
                                )
                            }
                        }
                    }
                    .padding(2.2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(innerShape)
                        .background(cardBg)
                ) {
                    // Pulsing top warm glow + rising floating hearts, sparkles & dots across full card
                    Canvas(
                        modifier = Modifier.matchParentSize()
                    ) {
                        val tSec = elapsedSec
                        val pulse = (0.5 + 0.5 * sin(tSec * 2.2)).toFloat()
                        val glowAlpha = (if (c.isDark) 0.18f else 0.26f) + pulse * 0.11f
                        val glowRadius = size.width * (0.45f + pulse * 0.08f)
                        val glowCenter = Offset(size.width * 0.5f, 56.dp.toPx())
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BmcYellow.copy(alpha = glowAlpha),
                                    Color.Transparent
                                ),
                                center = glowCenter,
                                radius = glowRadius
                            ),
                            center = glowCenter,
                            radius = glowRadius
                        )

                        HeroParticles.forEach { p ->
                            val t = ((tSec * p.speed + p.phaseOffset) % 1.0).toFloat()
                            val y = size.height * (1.06f - t * 1.18f)
                            val sway = sin((t * 2f + p.phaseOffset) * PI).toFloat() * p.swayAmpDp.dp.toPx()
                            val x = size.width * p.xFrac + sway
                            val envelope = sin(t * PI).toFloat().coerceIn(0f, 1f)
                            val alpha = envelope * (if (c.isDark) 0.62f else 0.56f)
                            val scale = 0.72f + envelope * 0.36f
                            val color = (if (p.useAccent) c.accent else BmcGold).copy(alpha = alpha)
                            val r = p.sizeDp.dp.toPx() * scale

                            when (p.kind) {
                                ParticleKind.HEART -> drawMiniHeart(particlePath, Offset(x, y), r, color)
                                ParticleKind.SPARKLE -> drawFourPointSparkle(particlePath, Offset(x, y), r, color)
                                ParticleKind.DOT -> drawCircle(color = color, radius = r * 0.5f, center = Offset(x, y))
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Gently floating & breathing yellow BMC badge with rising steam wisps
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    val bob = sin(elapsedSec * 2.5).toFloat()
                                    translationY = bob * 3.2.dp.toPx()
                                    val sc = 1f + sin(elapsedSec * 2.5 + 0.6).toFloat() * 0.03f
                                    scaleX = sc
                                    scaleY = sc
                                }
                                .size(62.dp)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(18.dp),
                                    spotColor = BmcYellow.copy(alpha = 0.48f),
                                    ambientColor = BmcYellow.copy(alpha = 0.24f)
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .background(BmcYellow),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 6.dp)
                                    .width(28.dp)
                                    .height(13.dp)
                            ) {
                                val tSec = elapsedSec
                                val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                                for (idx in SteamXs.indices) {
                                    val t = ((tSec * 0.85 + SteamOffsets[idx]) % 1.0).toFloat()
                                    val alpha = (sin(t * PI).toFloat() * 0.82f).coerceIn(0f, 0.85f)
                                    val rise = t * 5.dp.toPx()
                                    val drift = sin((t * 2f + SteamOffsets[idx]) * PI).toFloat() * 1.4.dp.toPx()
                                    val x = size.width * SteamXs[idx]
                                    steamPath.reset()
                                    steamPath.moveTo(x, size.height * 0.90f - rise * 0.55f)
                                    steamPath.cubicTo(
                                        x + 2.2.dp.toPx() + drift, size.height * 0.60f - rise * 0.5f,
                                        x - 2.0.dp.toPx() - drift, size.height * 0.32f - rise * 0.4f,
                                        x + drift * 0.5f, 1.dp.toPx() + (1f - t) * 2.dp.toPx()
                                    )
                                    drawPath(
                                        path = steamPath,
                                        color = BmcInk.copy(alpha = alpha),
                                        style = stroke
                                    )
                                }
                            }
                            Image(
                                painter = painterResource(R.drawable.ic_buymeacoffee),
                                contentDescription = "Buy Me a Coffee",
                                modifier = Modifier
                                    .padding(top = 6.dp)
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
                            text = "100% local, open-source & ad-free. If the app helps you recover messages, your support keeps updates coming.",
                            color = c.muted,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )

                        Spacer(Modifier.height(18.dp))

                        // Primary Buy Me a Coffee CTA button with crisp gliding sheen
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    spotColor = BmcYellow.copy(alpha = 0.38f)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(BmcYellow)
                                .drawBehind {
                                    val cycle = ((elapsedSec / 2.8) % 1.0).toFloat()
                                    if (cycle < 0.65f) {
                                        val progress = cycle / 0.65f
                                        val w = size.width * 0.42f
                                        val x = -w + (size.width + w * 2f) * progress
                                        drawRect(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.62f),
                                                    Color.Transparent
                                                ),
                                                start = Offset(x, 0f),
                                                end = Offset(x + w, size.height)
                                            )
                                        )
                                    }
                                }
                                .clickable(role = Role.Button, onClickLabel = "Open Buy Me a Coffee") {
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

        // Other Payment Methods: UPI, Binance Pay & Buy Me a Coffee Link
        item {
            DonateSectionLabel("OTHER PAYMENT METHODS")
            DonateGroupCard(bg = cardBg, border = cardBorder) {
                DonatePaymentRow(
                    iconRes = R.drawable.ic_upi,
                    iconBoxBg = if (c.isDark) Color(0xFFF8F9FA) else Color.White,
                    iconBoxBorder = if (c.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                    iconSizeDp = 26,
                    title = "UPI",
                    badgeText = "0% fee • India",
                    badgeBg = if (c.isDark) Color(0xFF4ADE80).copy(alpha = 0.14f) else Color(0xFF15803D).copy(alpha = 0.10f),
                    badgeFg = if (c.isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
                    value = UpdateChecker.UPI_ID,
                    copied = copiedKey == "upi",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        copiedKey = "upi"
                        copySeq += 1
                        onCopyDonation("UPI ID", UpdateChecker.UPI_ID)
                    }
                )
                HorizontalDivider(
                    color = c.lineSoft,
                    thickness = 0.6.dp,
                    modifier = Modifier.padding(start = 66.dp, end = 14.dp)
                )
                DonatePaymentRow(
                    iconRes = R.drawable.ic_binance,
                    iconBoxBg = BinanceObsidian,
                    iconBoxBorder = BinanceYellow.copy(alpha = if (c.isDark) 0.34f else 0.22f),
                    iconSizeDp = 26,
                    title = "Binance Pay",
                    badgeText = "Global crypto",
                    badgeBg = BinanceYellow.copy(alpha = 0.15f),
                    badgeFg = if (c.isDark) BinanceYellow else Color(0xFF9A6B00),
                    value = UpdateChecker.BINANCE_UID,
                    copied = copiedKey == "binance",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        copiedKey = "binance"
                        copySeq += 1
                        onCopyDonation("Binance Pay ID", UpdateChecker.BINANCE_UID)
                    }
                )
                HorizontalDivider(
                    color = c.lineSoft,
                    thickness = 0.6.dp,
                    modifier = Modifier.padding(start = 66.dp, end = 14.dp)
                )
                DonatePaymentRow(
                    iconRes = R.drawable.ic_buymeacoffee,
                    iconBoxBg = BmcYellow,
                    iconBoxBorder = Color.Transparent,
                    iconSizeDp = 21,
                    title = "Buy Me a Coffee Link",
                    badgeText = null,
                    badgeBg = Color.Transparent,
                    badgeFg = Color.Transparent,
                    value = UpdateChecker.BUY_ME_A_COFFEE_DISPLAY,
                    copied = copiedKey == "bmc",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        copiedKey = "bmc"
                        copySeq += 1
                        onCopyDonation("Support link", UpdateChecker.BUY_ME_A_COFFEE_URL)
                    }
                )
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

private fun DrawScope.drawMiniHeart(path: Path, center: Offset, size: Float, color: Color) {
    val half = size * 0.5f
    path.reset()
    path.moveTo(center.x, center.y + half * 0.85f)
    path.cubicTo(
        center.x - size * 0.85f, center.y + half * 0.15f,
        center.x - size * 0.72f, center.y - size * 0.65f,
        center.x, center.y - half * 0.25f
    )
    path.cubicTo(
        center.x + size * 0.72f, center.y - size * 0.65f,
        center.x + size * 0.85f, center.y + half * 0.15f,
        center.x, center.y + half * 0.85f
    )
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawFourPointSparkle(path: Path, center: Offset, size: Float, color: Color) {
    val r = size * 0.55f
    val inner = r * 0.24f
    path.reset()
    path.moveTo(center.x, center.y - r)
    path.lineTo(center.x + inner, center.y - inner)
    path.lineTo(center.x + r, center.y)
    path.lineTo(center.x + inner, center.y + inner)
    path.lineTo(center.x, center.y + r)
    path.lineTo(center.x - inner, center.y + inner)
    path.lineTo(center.x - r, center.y)
    path.lineTo(center.x - inner, center.y - inner)
    path.close()
    drawPath(path = path, color = color)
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
private fun DonatePaymentRow(
    @DrawableRes iconRes: Int,
    iconBoxBg: Color,
    iconBoxBorder: Color,
    iconSizeDp: Int,
    title: String,
    badgeText: String?,
    badgeBg: Color,
    badgeFg: Color,
    value: String,
    copied: Boolean,
    onClick: () -> Unit
) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Copy $title") { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBoxBg)
                .then(
                    if (iconBoxBorder.alpha > 0f) {
                        Modifier.border(1.dp, iconBoxBorder, RoundedCornerShape(12.dp))
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(iconSizeDp.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = c.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!badgeText.isNullOrBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = badgeText,
                        color = badgeFg,
                        fontSize = 9.8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(badgeBg)
                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (copied) "Copied to clipboard" else value,
                color = if (copied) c.accent else c.muted,
                fontSize = 12.sp,
                fontWeight = if (copied) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Icon(
            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
            contentDescription = null,
            tint = if (copied) c.accent else c.muted,
            modifier = Modifier.size(18.dp)
        )
    }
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
            .clickable(role = Role.Button, onClick = onClick)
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
