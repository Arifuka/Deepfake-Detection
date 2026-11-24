package com.example.edgeguard.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.edgeguard.R
import com.example.edgeguard.history.DetectionRecord
import com.example.edgeguard.history.DetectionType
import com.example.edgeguard.ui.theme.EdgeGuardColors

/*
 * Shared "soft card" look used by every screen:
 *  - big rounded cards with a gentle gradient and a soft shadow
 *  - round icon bubbles
 *  - small rounded status pills
 * Text stays big and high-contrast on purpose (older users).
 */

/** Set to true when Stage 2 (the face model) is turned back on, so "Fake" rows show again. */
const val SHOW_FAKE_ROWS = false

fun List<DetectionRecord>.visibleRecords(): List<DetectionRecord> =
    if (SHOW_FAKE_ROWS) this else filter { it.type != DetectionType.FAKE }

@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val base = EdgeGuardColors.Card
    val brush: Brush = if (tint != null) Brush.verticalGradient(listOf(tint, base)) else SolidColor(base)
    Column(
        modifier
            .shadow(4.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .clip(shape)
            .background(brush)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun IconBubble(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    iconSize: Dp = 28.dp,
    bg: Color = EdgeGuardColors.BubbleBg
) {
    Box(modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = EdgeGuardColors.TextPrimary,
            modifier = Modifier.size(iconSize))
    }
}

@Composable
fun StatusPill(text: String, dot: Color) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(EdgeGuardColors.BubbleBg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = EdgeGuardColors.TextPrimary)
    }
}

/** A clear "Read aloud" button (not tiny grey text). */
@Composable
fun ReadAloudPill(onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .background(EdgeGuardColors.Card)
            .border(1.dp, EdgeGuardColors.Divider, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_speaker), contentDescription = null,
            tint = EdgeGuardColors.TextPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.btn_read_aloud), fontSize = 15.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, color = EdgeGuardColors.TextPrimary)
    }
}

/** Big card with an icon, a title, a short text and the on/off switch (Main page and Settings). */
@Composable
fun ToggleCard(
    @DrawableRes icon: Int,
    title: String,
    desc: String,
    active: Boolean,
    onToggle: (Boolean) -> Unit,
    extra: (@Composable ColumnScope.() -> Unit)? = null
) {
    SoftCard(
        Modifier.fillMaxWidth(),
        tint = if (active) EdgeGuardColors.TintMint else EdgeGuardColors.TintBlue,
        contentPadding = 20.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(icon, size = 60.dp, iconSize = 32.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = EdgeGuardColors.TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(desc, fontSize = 16.sp, color = EdgeGuardColors.TextPrimary)
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = active,
                onCheckedChange = onToggle,
                modifier = Modifier.scale(1.15f),
                colors = SwitchDefaults.colors(
                    checkedTrackColor = EdgeGuardColors.Accent,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = EdgeGuardColors.SwitchOffTrack,
                    uncheckedThumbColor = Color.White,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
        extra?.invoke(this)
    }
}

/** Wide tappable card: round icon, title, arrow. */
@Composable
fun FeatureCard(@DrawableRes icon: Int, labelRes: Int, tint: Color, onClick: () -> Unit) {
    SoftCard(Modifier.fillMaxWidth(), tint = tint, onClick = onClick, contentPadding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(icon, size = 60.dp, iconSize = 32.dp)
            Spacer(Modifier.width(16.dp))
            Text(stringResource(labelRes), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                color = EdgeGuardColors.TextPrimary, modifier = Modifier.weight(1f))
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null,
                tint = EdgeGuardColors.TextPrimary, modifier = Modifier.size(24.dp))
        }
    }
}

/** The ONE protection card. Main page and Settings both use it, so they always say the same thing. */
@Composable
fun ProtectionCard(active: Boolean, onStart: () -> Unit, onStop: () -> Unit) {
    ToggleCard(
        icon = if (active) R.drawable.ic_eye else R.drawable.ic_eye_off,
        title = stringResource(if (active) R.string.eg_working else R.string.eg_not_working),
        desc = stringResource(if (active) R.string.eg_working_desc else R.string.eg_not_working_desc),
        active = active,
        onToggle = { if (it) onStart() else onStop() }
    )
}

/** Same header on Main page, Settings and History: same logo, same text size, same spacing. */
@Composable
fun PageHeader(title: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EdgeGuardLogo(size = 48.dp)
        Spacer(Modifier.width(14.dp))
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = EdgeGuardColors.TextPrimary)
    }
}
