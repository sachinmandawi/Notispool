package com.notispool.app.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notispool.app.data.db.NotificationEntity
import com.notispool.app.ui.OpenThread
import com.notispool.app.ui.components.DeletedBadge
import com.notispool.app.ui.components.SmallIconButton
import com.notispool.app.ui.theme.SpoolColors
import java.util.Date

@Composable
fun ThreadScreen(
    thread: OpenThread,
    messages: List<NotificationEntity>,
    onBack: () -> Unit,
    onDeleteThread: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpoolColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallIconButton(Icons.Rounded.ArrowBackIosNew, "Back", onBack)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = thread.title,
                    color = SpoolColors.Text,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = thread.appLabel,
                    color = SpoolColors.Muted,
                    fontSize = 11.5.sp
                )
            }
            SmallIconButton(Icons.Rounded.DeleteOutline, "Delete thread", onDeleteThread)
        }
        HorizontalDivider(color = SpoolColors.Line, thickness = 1.dp)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp)
                val bg = if (msg.isDeleted) SpoolColors.Red.copy(alpha = 0.09f) else SpoolColors.Surface2
                val stroke = if (msg.isDeleted) SpoolColors.Red.copy(alpha = 0.55f) else SpoolColors.Line

                Box(
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .clip(shape)
                        .background(bg)
                        .border(1.dp, stroke, shape)
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text(
                            text = msg.text,
                            color = SpoolColors.Text,
                            fontSize = 14.sp,
                            lineHeight = 19.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = DateFormat.format("hh:mm a", Date(msg.postedAt)).toString(),
                                color = SpoolColors.Muted,
                                fontSize = 10.sp
                            )
                            if (msg.isDeleted) {
                                DeletedBadge()
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = SpoolColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SpoolColors.Line),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Saved locally • Read without blue tick",
                    color = SpoolColors.Accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
