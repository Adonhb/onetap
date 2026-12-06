package com.adonhb.onetap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 卡片：白 / 卡面 + 大圆角 + 低透明度暖褐阴影。层次靠底比卡深一档，不靠描边。 */
@Composable
fun TapCard(
    modifier: Modifier = Modifier,
    padding: Int = 16,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = Palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 6.dp, shape = Shape.card, ambientColor = p.shadow, spotColor = p.shadow)
            .clip(Shape.card)
            .background(p.card)
            .padding(horizontal = padding.dp, vertical = (padding - 2).dp),
        content = content
    )
}

/** 状态胶囊。文字必须在，不允许只靠颜色区分（PRD §6.2）。 */
@Composable
fun StatusPill(text: String, tone: PillTone) {
    val p = Palette
    val fg = when (tone) {
        PillTone.OK -> p.ok
        PillTone.PASS -> p.pass
        PillTone.MUTED -> p.ink3
        PillTone.PLAIN -> p.ink3
    }
    val bg = when (tone) {
        PillTone.OK -> p.ok.copy(alpha = 0.14f)
        PillTone.PASS -> p.pass.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val border = if (tone == PillTone.MUTED) p.hair else Color.Transparent

    Box(
        modifier = Modifier
            .clip(Shape.pill)
            .background(bg)
            .border(1.dp, border, Shape.pill)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(text = text, fontSize = 10.5.sp, color = fg, fontWeight = FontWeight.Medium)
    }
}

enum class PillTone { OK, PASS, MUTED, PLAIN }

/** 分段器：本月 / 本年 / 全部。 */
@Composable
fun Segmented(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val p = Palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shape.pill)
            .background(p.seg)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(Shape.pill)
                    .background(if (active) p.card else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) p.ink else p.ink2
                )
            }
        }
    }
}

/** 一行开关。副标题写「为什么」，不写营销文案。 */
@Composable
fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    val p = Palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                color = if (enabled) p.ink else p.ink3
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = p.ink3,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = p.ok,
                uncheckedThumbColor = p.ink3,
                uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = p.ink3.copy(alpha = 0.5f)
            )
        )
    }
}

/** 三段比例条：只做可视化，不印百分比、不出小数（PRD FR-9）。 */
@Composable
fun DistributionBar(ok: Int, pass: Int, blank: Int, thin: Boolean = false) {
    val p = Palette
    val total = ok + pass + blank
    val height = if (thin) 4.dp else 6.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(p.seg),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (total > 0) {
            if (ok > 0) Box(
                Modifier
                    .weight(ok.toFloat())
                    .height(height)
                    .background(p.ok)
            )
            if (pass > 0) Box(
                Modifier
                    .weight(pass.toFloat())
                    .height(height)
                    .background(p.pass)
            )
            if (blank > 0) Box(
                Modifier
                    .weight(blank.toFloat())
                    .height(height)
                    .background(p.ink3.copy(alpha = 0.45f))
            )
        }
    }
}

@Composable
fun LegendItem(label: String, color: Color, outlined: Boolean = false) {
    val p = Palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(9.dp)
                .height(9.dp)
                .clip(Shape.small)
                .background(color)
                .border(1.dp, if (outlined) p.hair else Color.Transparent, Shape.small)
        )
        Spacer(Modifier.width(5.dp))
        Text(text = label, fontSize = 10.sp, color = p.ink3)
    }
}

/** 极简底部弹层。亮色/深色都吃 token，不用 Material 默认底色。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneTapSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = Palette
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = p.card,
        contentColor = p.ink,
        scrimColor = Color.Black.copy(alpha = 0.35f),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 28.dp)) {
            content()
        }
    }
}

@Composable
fun SheetTitle(text: String, subtitle: String? = null) {
    val p = Palette
    Text(text = text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = p.ink)
    if (subtitle != null) {
        Text(
            text = subtitle,
            fontSize = 11.sp,
            color = p.ink3,
            modifier = Modifier.padding(top = 5.dp)
        )
    }
    Spacer(Modifier.height(14.dp))
}
