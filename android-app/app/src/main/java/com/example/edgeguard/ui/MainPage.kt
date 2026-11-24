package com.example.edgeguard.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.edgeguard.EdgeGuardState
import com.example.edgeguard.ProtectionState
import com.example.edgeguard.R
import com.example.edgeguard.history.HistoryRepository
import com.example.edgeguard.ui.theme.EdgeGuardColors

/**
 * Main Page: logo + title, one big Protection card (switch + status), and a small
 * "videos flagged" card that opens History.
 */
@Composable
fun MainPage(onStart: () -> Unit, onStop: () -> Unit, onOpenHistory: () -> Unit = {}) {
    val ctx = LocalContext.current
    val state by EdgeGuardState.state.collectAsState()
    val active = state != ProtectionState.Off
    val records by HistoryRepository.get(ctx).records.collectAsState()
    val flagged = remember(records) { records.visibleRecords().size }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        PageHeader(stringResource(R.string.main_header_title).substringBefore(":").trim()
            .lowercase().replaceFirstChar { it.uppercase() })

        ProtectionCard(active, onStart, onStop)

        Spacer(Modifier.height(16.dp))

        SoftCard(Modifier.fillMaxWidth(), tint = EdgeGuardColors.TintWarm, onClick = onOpenHistory, contentPadding = 20.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(R.drawable.ic_nav_history, size = 56.dp, iconSize = 30.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.history_last_3_months), fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        color = EdgeGuardColors.TextPrimary)
                    Text(stringResource(R.string.stats_flagged, flagged), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                        color = EdgeGuardColors.TextPrimary)
                }
                Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null,
                    tint = EdgeGuardColors.TextPrimary, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
