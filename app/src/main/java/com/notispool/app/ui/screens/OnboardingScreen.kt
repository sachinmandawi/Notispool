package com.notispool.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ToggleOn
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
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(28.dp))
            SpoolEmblem(size = 58.dp)
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Notispool",
                color = c.text,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Clean offline notification history.",
                color = c.muted,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(28.dp))

            DisclosureLine(Icons.Rounded.NotificationsActive, c.accent, "Notification Access", "Reads alerts locally only when enabled.")
            Spacer(Modifier.height(16.dp))
            DisclosureLine(Icons.Rounded.ToggleOn, c.cyan, "Manual Control", "All apps start OFF — you choose which to save.")
            Spacer(Modifier.height(16.dp))
            DisclosureLine(Icons.Rounded.DeleteOutline, c.coral, "Deleted Recovery", "Keeps unsent chat messages readable.")
            Spacer(Modifier.height(16.dp))
            DisclosureLine(Icons.Rounded.Lock, c.amber, "Local Vault", "Alerts stay on device. Internet used only for update checks.")
        }

        Spacer(Modifier.height(14.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Button(
                onClick = onAgreeAndEnable,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.accent,
                    contentColor = c.onAccent
                )
            ) {
                Text("Agree & Enable Access", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onSkip) {
                Text("Not now", color = c.muted, fontSize = 13.5.sp)
            }
        }
    }
}

@Composable
private fun DisclosureLine(icon: ImageVector, tint: Color, title: String, subtitle: String) {
    val c = SpoolPaletteCurrent
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = c.muted, fontSize = 12.5.sp)
        }
    }
}
