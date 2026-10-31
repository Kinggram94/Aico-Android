package com.aico.mobile.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.aico.mobile.R
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoText

/** Drawer entry matching the desktop About panel: pet + scannable support QR. */
@Composable
fun DonateFooter(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .clickable { open = true }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.donate_fish),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(36.dp),
        )
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text("支持 Aico", color = AicoText, style = MaterialTheme.typography.titleSmall)
        }
    }

    if (open) {
        DonateDialog(onDismiss = { open = false })
    }
}

@Composable
fun DonateIconEntry(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 56.dp) {
    var open by remember { mutableStateOf(false) }
    Image(
        painter = painterResource(R.drawable.donate_fish),
        contentDescription = "支持 Aico",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .clickable { open = true },
    )
    if (open) {
        DonateDialog(onDismiss = { open = false })
    }
}

@Composable
fun DonateCenteredEntry(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .clickable { open = true }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.donate_fish),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(36.dp),
        )
        Text(
            "支持 Aico",
            color = AicoMuted,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
    if (open) {
        DonateDialog(onDismiss = { open = false })
    }
}

@Composable
private fun DonateDialog(onDismiss: () -> Unit) {
    var large by remember { mutableStateOf(false) }
    AicoGlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("支持 Aico", color = AicoText, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.donate_fish),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(78.dp),
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(8.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.donate_qr),
                        contentDescription = "收款码，点按${if (large) "缩小" else "放大"}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (large) 250.dp else 132.dp)
                            .clickable { large = !large },
                    )
                }
                Text(
                    if (large) "点按缩小" else "我才不吃白饭呢 真香~",
                    color = AicoMuted,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}
