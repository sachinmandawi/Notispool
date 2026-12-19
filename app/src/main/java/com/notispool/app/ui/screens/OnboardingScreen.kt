package com.notispool.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.ui.theme.SpoolColors

@Composable
fun OnboardingScreen(
    onAgreeAndEnable: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpoolColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(Modifier.height(28.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(SpoolColors.Accent, SpoolColors.Blue))),
                contentAlignment = Alignment.Center
            ) {
                Text("N", color = Color(0xFF05120B), fontWeight = FontWeight.Black, fontSize = 26.sp)
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Notispool",
                color = SpoolColors.Text,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your offline notification vault.",
                color = SpoolColors.Muted,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(28.dp))

            DisclosureRow(Icons.Rounded.NotificationsActive, SpoolColors.Accent, "Notification Access", "Reads alerts locally to build history.")
            Spacer(Modifier.height(12.dp))
            DisclosureRow(Icons.Rounded.DeleteOutline, SpoolColors.Red, "Deleted Recovery", "Keeps unsent chats visible with a badge.")
            Spacer(Modifier.height(12.dp))
            DisclosureRow(Icons.Rounded.Shield, SpoolColors.Blue, "100% On-Device", "No internet permission. Nothing leaves your phone.")
            Spacer(Modifier.height(12.dp))
            DisclosureRow(Icons.Rounded.Lock, SpoolColors.Amber, "OTP Note", "Android 15+ hides sensitive/OTP alerts for safety.")
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Button(
                onClick = onAgreeAndEnable,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpoolColors.Accent,
                    contentColor = Color(0xFF05120B)
                )
            ) {
                Text("Agree & Enable Access", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onSkip) {
                Text("Not now", color = SpoolColors.Muted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun DisclosureRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    Surface(
        color = SpoolColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SpoolColors.Line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = SpoolColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = SpoolColors.Muted, fontSize = 12.sp)
            }
        }
    }
}
