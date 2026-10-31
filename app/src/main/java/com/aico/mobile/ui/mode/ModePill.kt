package com.aico.mobile.ui.mode

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.components.liquidGlass
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGlassTint
import com.aico.mobile.ui.theme.AicoShapePill
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoTopControlHeight
import com.kyant.backdrop.Backdrop

/** The `Aico ▾` / `ComfyUI ▾` pill shared by both shells. */
@Composable
fun ModePill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
) {
    Row(
        modifier
            .height(AicoTopControlHeight)
            .then(
                if (backdrop != null) {
                    Modifier.liquidGlass(
                        backdrop = backdrop,
                        shape = AicoShapePill,
                        tint = AicoGlassTint,
                        blurRadius = 10.dp,
                        refractionHeight = 12.dp,
                        refractionAmount = 26.dp,
                    )
                } else {
                    Modifier
                        .background(AicoGlassCardTint)
                        .border(1.dp, AicoGlassBorder, AicoShapePill)
                },
            )
            .clip(AicoShapePill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = AicoText,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Icon(
            Icons.Outlined.KeyboardArrowDown,
            contentDescription = "切换模式",
            tint = AicoText,
            modifier = Modifier.padding(start = 3.dp).size(18.dp),
        )
    }
}
