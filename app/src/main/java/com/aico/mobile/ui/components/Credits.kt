package com.aico.mobile.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.aico.mobile.R
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoText

@Composable
fun AuthorCredits() {
    Column(Modifier.fillMaxWidth()) {
        CreditRow(
            name = "@Mimikkoro1",
            subtitle = "鸣谢Comfy工作台作者",
            url = "https://github.com/Mimikkoro1/comfy-workbench-android",
        )
        HorizontalDivider(color = AicoBorder, modifier = Modifier.padding(vertical = 2.dp))
        CreditRow(
            name = "@Kinggram",
            subtitle = "作者",
            url = "https://github.com/Kinggram",
        )
    }
}

@Composable
private fun CreditRow(
    name: String,
    subtitle: String,
    url: String,
) {
    val context = LocalContext.current
    val open = {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
        Unit
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = open)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, color = AicoText, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, color = AicoMuted, style = MaterialTheme.typography.bodySmall)
        }
        Icon(
            painter = painterResource(R.drawable.ic_github),
            contentDescription = "打开 $name 的 GitHub",
            tint = AicoText,
            modifier = Modifier.size(20.dp),
        )
    }
}
