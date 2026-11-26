package com.example.edgeguard

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.edgeguard.ui.theme.EdgeGuardTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val projectionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            if (r.resultCode == Activity.RESULT_OK && r.data != null) {
                val i = Intent(this, CaptureService::class.java)
                    .putExtra(CaptureService.EXTRA_CODE, r.resultCode)
                    .putExtra(CaptureService.EXTRA_DATA, r.data)
                ContextCompat.startForegroundService(this, i)
            }
        }

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { askProjection() }

    private fun askProjection() {
        val mpm = getSystemService(MediaProjectionManager::class.java)
        projectionLauncher.launch(mpm.createScreenCaptureIntent())
    }

    private fun startProtection() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else askProjection()
    }

    private fun stopProtection() {
        startService(Intent(this, CaptureService::class.java).setAction(CaptureService.ACTION_STOP))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("edgeguard_prefs", Context.MODE_PRIVATE)

        setContent {
            EdgeGuardTheme {
                // Kawal aliran skrin: Welcome -> Awareness (3 Kad) -> Main App
                var currentStep by remember {
                    mutableStateOf(
                        when {
                            !prefs.getBoolean("agreed_permissions", false) -> "welcome"
                            !prefs.getBoolean("awareness_seen", false) -> "awareness"
                            else -> "main"
                        }
                    )
                }

                when (currentStep) {
                    "welcome" -> WelcomePermissionScreen(
                        onAgreeAndContinue = {
                            prefs.edit().putBoolean("agreed_permissions", true).apply()
                            currentStep = "awareness"
                        }
                    )
                    "awareness" -> AwarenessOnboardingScreen(
                        onFinish = {
                            prefs.edit().putBoolean("awareness_seen", true).apply()
                            currentStep = "main"
                        }
                    )
                    else -> EdgeGuardAppScaffold(
                        onStart = { startProtection() },
                        onStop = { stopProtection() },
                        onReplayAwareness = { currentStep = "awareness" }
                    )
                }
            }
        }
    }
}

// ============================================================================
// 1. WELCOMING & PERMISSION SCREEN
// ============================================================================
@Composable
fun WelcomePermissionScreen(onAgreeAndContinue: () -> Unit) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.permission_notice),
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(20.dp))

            // Kad Kebenaran 1: Draw over other apps
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.permission_draw_over_apps_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.permission_draw_over_apps_desc),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    }) {
                        Text(stringResource(R.string.settings_title))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Kad Kebenaran 2: Accessibility access
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.permission_accessibility_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.permission_accessibility_desc),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }) {
                        Text(stringResource(R.string.settings_title))
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "• ${stringResource(R.string.privacy_no_account_needed)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "• ${stringResource(R.string.privacy_no_data_leaves_phone)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onAgreeAndContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = stringResource(R.string.btn_agree_and_continue),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ============================================================================
// 2. EDUCATE & AWARENESS ONBOARDING (3 CARDS + TTS AUDIO)
// ============================================================================
private data class AwarenessCardData(
    val statRes: Int,
    val titleRes: Int,
    val descRes: Int,
    val sourceRes: Int
)

@Composable
fun AwarenessOnboardingScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    var cardIndex by remember { mutableIntStateOf(0) }

    val cards = listOf(
        AwarenessCardData(
            R.string.awareness_card1_stat,
            R.string.awareness_card1_title,
            R.string.awareness_card1_desc,
            R.string.awareness_card1_source
        ),
        AwarenessCardData(
            R.string.awareness_card2_stat,
            R.string.awareness_card2_title,
            R.string.awareness_card2_desc,
            R.string.awareness_card2_source
        ),
        AwarenessCardData(
            R.string.awareness_card3_stat,
            R.string.awareness_card3_title,
            R.string.awareness_card3_desc,
            R.string.awareness_card3_source
        )
    )

    // Inisialisasi Text-to-Speech (TTS) mengikut bahasa semasa peranti/app
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val isMalay = Locale.getDefault().language == "ms"
                engine?.language = if (isMalay) Locale("ms", "MY") else Locale.US
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }

    val currentCard = cards[cardIndex]
    val didYouKnowText = stringResource(R.string.awareness_did_you_know)
    val statText = stringResource(currentCard.statRes)
    val titleText = stringResource(currentCard.titleRes)
    val descText = stringResource(currentCard.descRes)
    val sourceText = stringResource(currentCard.sourceRes)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Bar Atas: Indikator 1/3 + Butang Skip / Langkau
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${cardIndex + 1}/3",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = {
                tts?.stop() // Hentikan suara terus bila user tekan Skip
                onFinish()
            }) {
                Text(
                    text = stringResource(R.string.btn_skip),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Kad Utama Kandungan Kesedaran
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = didYouKnowText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = statText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.error
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = descText,
                    style = MaterialTheme.typography.bodyLarge,
                    lineHeight = 24.sp
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = sourceText,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Butang Kawalan Bawah: Listen / Dengar & Next / Seterusnya
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val scriptToRead = "$didYouKnowText. $statText. $titleText. $descText"
                    tts?.stop()
                    tts?.speak(scriptToRead, TextToSpeech.QUEUE_FLUSH, null, "awareness_$cardIndex")
                },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("🔊", fontSize = 18.sp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_listen),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    tts?.stop() // Hentikan bacaan kad semasa sebelum ke kad seterusnya
                    if (cardIndex < cards.lastIndex) {
                        cardIndex++
                    } else {
                        onFinish()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.btn_next),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ============================================================================
// 3. MAIN NAVIGATION SCAFFOLD (HISTORY | MAIN PAGE | SETTINGS)
// ============================================================================
@Composable
fun EdgeGuardAppScaffold(
    onStart: () -> Unit,
    onStop: () -> Unit,
    onReplayAwareness: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(1) } // Default buka Main Page (index 1)

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Text("📋", fontSize = 20.sp) },
                    label = { Text(stringResource(R.string.nav_history)) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Text("🛡️", fontSize = 20.sp) },
                    label = { Text(stringResource(R.string.nav_main_page)) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Text("⚙️", fontSize = 20.sp) },
                    label = { Text(stringResource(R.string.nav_settings)) }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> HistoryScreen()
                1 -> MainScreen(onStart = onStart, onStop = onStop)
                2 -> SettingsScreen(
                    onStart = onStart,
                    onStop = onStop,
                    onReplayAwareness = onReplayAwareness
                )
            }
        }
    }
}

// ============================================================================
// KOMPONEN KONGSI: TOGGLE PERLINDUNGAN (SAMA DI MAIN PAGE & SETTINGS)
// ============================================================================
@Composable
fun ProtectionToggleCard(
    isActive: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.section_protection),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.protection_description),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = isActive,
                onCheckedChange = onToggle
            )
        }
    }
}

// ============================================================================
// 4. MAIN PAGE SCREEN
// ============================================================================
@Composable
fun MainScreen(onStart: () -> Unit, onStop: () -> Unit) {
    val state by EdgeGuardState.state.collectAsState()
    val isActive = state != ProtectionState.Off

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.main_header_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(24.dp))

        ProtectionToggleCard(
            isActive = isActive,
            onToggle = { if (it) onStart() else onStop() }
        )

        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(
                if (!isActive) R.string.status_inactive else R.string.status_active
            ),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

// ============================================================================
// 5. SETTINGS SCREEN (LABEL TOGGLE SERAGAM DENGAN MAIN PAGE)
// ============================================================================
@Composable
fun SettingsScreen(
    onStart: () -> Unit,
    onStop: () -> Unit,
    onReplayAwareness: () -> Unit
) {
    val state by EdgeGuardState.state.collectAsState()
    val isActive = state != ProtectionState.Off

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(16.dp))

        // Label sebelah toggle sama seperti Main Page
        ProtectionToggleCard(
            isActive = isActive,
            onToggle = { if (it) onStart() else onStop() }
        )

        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(
                if (isActive) R.string.settings_status_on_title else R.string.settings_status_off_title
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = stringResource(
                if (isActive) R.string.settings_status_on_desc else R.string.settings_status_off_desc
            ),
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.section_data_and_privacy),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text("• ${stringResource(R.string.setting_on_device_only)}")
        Text("• ${stringResource(R.string.setting_video_detection_history)}")
        Text("• ${stringResource(R.string.setting_privacy_and_policy)}")

        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.section_learn_and_get_help),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text("• ${stringResource(R.string.setting_user_manual)}")
        Text("• ${stringResource(R.string.setting_support_team)}")
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onReplayAwareness) {
            Text(stringResource(R.string.awareness_did_you_know))
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.footer_developed_by),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

// ============================================================================
// 6. HISTORY SCREEN > FAKE LABEL EXPLANATION (DENGAN NOTA SEPARA PALSU)
// ============================================================================
@Composable
fun HistoryScreen() {
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val isMalay = Locale.getDefault().language == "ms"
                engine?.language = if (isMalay) Locale("ms", "MY") else Locale.US
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }

    val fakeTitle = stringResource(R.string.details_fake_title)
    val fakeDesc = stringResource(R.string.details_fake_desc)
    val partialNote = stringResource(R.string.details_fake_partial_note)
    val advisedHeader = stringResource(R.string.section_you_are_advised_to)
    val advice1 = stringResource(R.string.advice_avoid_trusting_content)
    val advice2 = stringResource(R.string.advice_avoid_transferring_money)
    val advice3 = stringResource(R.string.advice_consult_trusted_person)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_history),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(16.dp))

        // Kad Penerangan Status Palsu / Fake
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("⚠️", fontSize = 22.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = fakeTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = fakeDesc,
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(Modifier.height(12.dp))
                // Nota Separa Palsu / Partial A.I Note
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = partialNote,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = advisedHeader,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text("• $advice1", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text("• $advice2", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text("• $advice3", style = MaterialTheme.typography.bodyMedium)

                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = {
                        val readScript = "$fakeTitle. $fakeDesc. $partialNote. $advisedHeader $advice1. $advice2. $advice3."
                        tts?.stop()
                        tts?.speak(readScript, TextToSpeech.QUEUE_FLUSH, null, "history_fake_read")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("🔊", fontSize = 18.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_read_aloud))
                }
            }
        }
    }
}