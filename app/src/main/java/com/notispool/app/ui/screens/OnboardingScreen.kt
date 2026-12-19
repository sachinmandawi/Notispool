package com.notispool.app.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.ui.components.SpoolEmblem
import com.notispool.app.ui.theme.SpoolPaletteCurrent

@Composable
fun OnboardingScreen(
    onAgreeAndEnable: () -> Unit,
    onSkip: () -> Unit
) {
    val c = SpoolPaletteCurrent
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(Modifier.height(26.dp))
            SpoolEmblem(size = 60.dp)
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Notispool",
                color = c.text,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Private notification archive & digest.",
                color = c.muted,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(26.dp))

            DisclosureCard(Icons.Rounded.NotificationsActive, c.accent, "Notification Access", "Reads alerts locally to spool history.")
            Spacer(Modifier.height(10.dp))
            DisclosureCard(Icons.Rounded.DeleteOutline, c.coral, "Deleted Recovery", "Flags unsent messages before they vanish.")
            Spacer(Modifier.height(10.dp))
            DisclosureCard(Icons.Rounded.AutoAwesome, c.mint, "Smart Watch & Digest", "Mute noise, ping on keywords, track trends.")
            Spacer(Modifier.height(10.dp))
            DisclosureCard(Icons.Rounded.Shield, c.cyan, "100% Offline Vault", "No internet permission. OTPs stay hidden on Android 15+.")
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Button(
                onClick = onAgreeAndEnable,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.accent,
                    contentColor = c.onAccent
                )
            ) {
                Text("Agree & Enable Access", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onSkip) {
                Text("Continue without access", color = c.muted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun DisclosureCard(icon: ImageVector, tint: Color, title: String, subtitle: String) {
    val c = SpoolPaletteCurrent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .border(1.dp, c.line, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = c.muted, fontSize = 12.sp)
        }
    }
}
