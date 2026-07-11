package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.ui.graphics.StrokeCap
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserMetric
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardView(
    viewModel: MainViewModel,
    activeTab: MutableState<Int>
) {
    val logs by viewModel.allLogs.collectAsState()
    val latestLog by viewModel.latestLog.collectAsState()
    val compState by viewModel.companionState.collectAsState()
    val expression by viewModel.expression.collectAsState()

    var showBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    // 0. Tab 0: Core HUD with Tap interactions & Quick Log controls
    when (activeTab.value) {
        0 -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Futuristic HUD Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AMBIENT COMPANION",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF00FFFF),
                            letterSpacing = 2.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "THE HUD PROTOCOL v5",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF151821))
                            .border(1.dp, Color(0xFF2C3241), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "LEVEL 5 HUD",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFBF00),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Interactive Living Companion Sphere (Card wrapper)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF07080B))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color(0xFF2C3E50),
                                    Color(0xFF1A1D24)
                                )
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .testTag("avatar_container")
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { showBottomSheet = true },
                                onLongPress = { activeTab.value = 1 } // Swipe / long-press switches to Full Log
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Floating decorative telemetry brackets (HUD aesthetic)
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 2.dp.toPx()
                            val bracketLength = 24.dp.toPx()
                            val color = Color(0xFF2E3D52)
                            val pad = 16.dp.toPx()

                            // Top Left
                            drawLine(color, Offset(pad, pad), Offset(pad + bracketLength, pad), strokeW)
                            drawLine(color, Offset(pad, pad), Offset(pad, pad + bracketLength), strokeW)

                            // Top Right
                            drawLine(color, Offset(size.width - pad, pad), Offset(size.width - pad - bracketLength, pad), strokeW)
                            drawLine(color, Offset(size.width - pad, pad), Offset(size.width - pad, pad + bracketLength), strokeW)

                            // Bottom Left
                            drawLine(color, Offset(pad, size.height - pad), Offset(pad + bracketLength, size.height - pad), strokeW)
                            drawLine(color, Offset(pad, size.height - pad), Offset(pad, size.height - pad - bracketLength), strokeW)

                            // Bottom Right
                            drawLine(color, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - bracketLength, size.height - pad), strokeW)
                            drawLine(color, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - bracketLength), strokeW)
                        }
                    }

                    // Centered living breathing element
                    LivingAvatar(
                        modifier = Modifier
                            .size(170.dp)
                            .testTag("living_avatar_view"),
                        state = compState,
                        expression = expression
                    )

                    // Small indicator details
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = "[ TAP TO FEED • LONG PRESS FOR FULL LOG ]",
                            fontSize = 10.sp,
                            color = Color.Gray.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Companion Status Info Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1115)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF1E222B))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Status Badge Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MONITOR STATUS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                fontFamily = FontFamily.Monospace
                            )
                            val (badgeBg, badgeText) = when (compState) {
                                CompanionState.THRIVING -> Color(0xFF003830) to Color(0xFF00FFFF)
                                CompanionState.STABLE -> Color(0xFF382A00) to Color(0xFFFFBF00)
                                CompanionState.STRUGGLING -> Color(0xFF051C3B) to Color(0xFF4D79FF)
                                CompanionState.CRITICAL -> Color(0xFF222222) to Color(0xFFE0E0E0)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = compState.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeText,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Active Quest Label
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF08090C), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFF161821), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = "Active Quest",
                                    tint = Color(0xFFFFBF00),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "ACTIVE TIMELINE QUEST",
                                        fontSize = 9.sp,
                                        color = Color.LightGray,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = latestLog?.activeQuest ?: "No active, focus-defined quest listed",
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Quick Logging Panel (Center)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0E0F12)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF1B1D22))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "FAST TELEMETRY LINK",
                            fontSize = 11.sp,
                            color = Color(0xFFFFBF00),
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // 1. Energy slider
                        var sliderVal by remember { mutableStateOf(latestLog?.energyLevel ?: 0.65f) }
                        LaunchedEffect(latestLog) {
                            latestLog?.let { sliderVal = it.energyLevel }
                        }
                        Text(
                            text = "Energy Battery: ${(sliderVal * 100).toInt()}%",
                            fontSize = 12.sp,
                            color = Color.LightGray,
                            fontFamily = FontFamily.Monospace
                        )
                        Slider(
                            value = sliderVal,
                            onValueChange = { sliderVal = it },
                            onValueChangeFinished = {
                                viewModel.logQuickMetrics(sliderVal, latestLog?.mood ?: "STABLE", false)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF00FFFF),
                                activeTrackColor = Color(0xFF00FFFF),
                                inactiveTrackColor = Color(0xFF1B1D24)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_energy_slider")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 2. Mood Dial selection
                        Text(
                            text = "Current State Frequency",
                            fontSize = 12.sp,
                            color = Color.LightGray,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        val moodList = listOf("CRITICAL" to "😩", "STRUGGLING" to "🙂", "STABLE" to "⚡", "THRIVING" to "👑")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            moodList.forEach { (moodCode, emoji) ->
                                val isSelected = latestLog?.mood == moodCode
                                Button(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    onClick = {
                                        viewModel.logQuickMetrics(sliderVal, moodCode, false)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) Color(0xFF1F2430) else Color(0xFF0F1116)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) Color(0xFF00FFFF) else Color(0xFF1E222C)
                                    ),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(emoji, fontSize = 16.sp)
                                        Text(
                                            text = moodCode.take(4),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else Color.LightGray
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 3. Quest complete check button
                        Button(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("quest_complete_button"),
                            onClick = {
                                viewModel.logQuickMetrics(sliderVal, latestLog?.mood ?: "STABLE", true)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFCC)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Complete",
                                tint = Color(0xFF003828)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "LOG CURRENT QUEST COMPLETION",
                                fontSize = 11.sp,
                                color = Color(0xFF003828),
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // Quick interaction Bottom Sheet
            if (showBottomSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showBottomSheet = false },
                    sheetState = sheetState,
                    containerColor = Color(0xFF0E1116)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "COMPANION LINK TERMINAL",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00FFFF),
                            letterSpacing = 1.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        // Quick buttons mapping
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Feed button
                            Button(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(86.dp)
                                    .testTag("terminal_feed_button"),
                                onClick = {
                                    viewModel.feedCompanion()
                                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                                        showBottomSheet = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E291C)),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF00FFCC))
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Restaurant, contentDescription = "Feed", tint = Color(0xFF00FFCC))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("FEED COMP", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }

                            // Full Log redirect
                            Button(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(86.dp)
                                    .testTag("terminal_log_redirect"),
                                onClick = {
                                    activeTab.value = 1
                                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                                        showBottomSheet = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1F2D)),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF4D79FF))
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.MonitorHeart, contentDescription = "Logs", tint = Color(0xFF4D79FF))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("FULL TELEM", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Diagnostics Redirect
                            Button(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(86.dp)
                                    .testTag("terminal_stats_redirect"),
                                onClick = {
                                    activeTab.value = 2
                                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                                        showBottomSheet = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2514)),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFFFBF00))
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Timeline, contentDescription = "Stats", tint = Color(0xFFFFBF00))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("TELEMETRY", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }

                            // Close Terminal
                            Button(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(86.dp),
                                onClick = {
                                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                                        showBottomSheet = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B1D24)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.PowerSettingsNew, contentDescription = "Exit", tint = Color.LightGray)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("DISCONNECT", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. Tab 1: Full Log Form (Small Floating Reactive Avatar in Corner)
        1 -> {
            FullLogFormScreen(viewModel = viewModel, activeTab = activeTab)
        }

        // 2. Tab 2: Stats Screen with Canvas trend charts and entries
        2 -> {
            StatsTelemetryScreen(viewModel = viewModel)
        }
    }
}

@Composable
fun FullLogFormScreen(
    viewModel: MainViewModel,
    activeTab: MutableState<Int>
) {
    val latestLog by viewModel.latestLog.collectAsState()
    
    // Logging parameters
    var energy by remember { mutableStateOf(latestLog?.energyLevel ?: 0.6f) }
    var sleep by remember { mutableStateOf(latestLog?.sleepHours ?: 7.5f) }
    var moodSelected by remember { mutableStateOf(latestLog?.mood ?: "STABLE") }
    var focus by remember { mutableStateOf(latestLog?.focusLevel ?: 0.6f) }
    var stress by remember { mutableStateOf(latestLog?.stressLevel ?: 0.4f) }
    var questCompletion by remember { mutableStateOf(latestLog?.questProgress ?: 0.2f) }
    var cashVal by remember { mutableStateOf(latestLog?.cash?.toString() ?: "120.00") }
    var drift by remember { mutableStateOf(latestLog?.drift ?: false) }
    var currentQuestText by remember { mutableStateOf(latestLog?.activeQuest ?: "Prepare DevOps technical portfolio") }

    val kbController = LocalSoftwareKeyboardController.current

    // Observe changes inside database to seed
    LaunchedEffect(latestLog) {
        latestLog?.let {
            energy = it.energyLevel
            sleep = it.sleepHours
            moodSelected = it.mood
            focus = it.focusLevel
            stress = it.stressLevel
            questCompletion = it.questProgress
            cashVal = it.cash.toString()
            drift = it.drift
            currentQuestText = it.activeQuest
        }
    }

    // Dynamic Reactive Companion Avatar State calculation right inside Form Screen
    val customLogState = UserMetric(
        energyLevel = energy,
        stressLevel = stress,
        focusLevel = focus,
        drift = drift,
        mood = moodSelected,
        timestamp = System.currentTimeMillis()
    )
    val reactiveCompState = viewModel.calculateCompanionState(customLogState)
    val reactiveExpression = when {
        drift -> "sad"
        energy < 0.25f -> "critical"
        energy < 0.45f -> "tired"
        energy >= 0.75f && stress < 0.35f -> "happy"
        else -> "idle"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating reactive small header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .background(Color(0xFF0D1016), RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF1E232E), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "REACTIVE MONITORING LINK",
                    fontSize = 9.sp,
                    color = Color(0xFF00FFFF),
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Companion reacts in real-time to parameters below",
                    fontSize = 11.sp,
                    color = Color.LightGray
                )
            }
            LivingAvatar(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF08090C))
                    .padding(4.dp),
                state = reactiveCompState,
                expression = reactiveExpression
            )
        }

        // Subtitle Header
        Text(
            text = "DEEP TELEMETRY LOGGER",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 2.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        )

        // Parameters inputs cards
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0D11)),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFF1D212A))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // 1. Sleep Hours
                Text(
                    text = "Sleep: ${"%.1f".format(sleep)} Hours",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
                Slider(
                    value = sleep,
                    onValueChange = { sleep = it },
                    valueRange = 0.0f..12.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFFBF00),
                        activeTrackColor = Color(0xFFFFBF00)
                    ),
                    modifier = Modifier.testTag("form_sleep_slider")
                )

                // 2. Battery Energy
                Text(
                    text = "Energy Meter: ${(energy * 100).toInt()}%",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
                Slider(
                    value = energy,
                    onValueChange = { energy = it },
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF00FFCC),
                        activeTrackColor = Color(0xFF00FFCC)
                    ),
                    modifier = Modifier.testTag("form_energy_slider")
                )

                // 3. Focus Indicator
                Text(
                    text = "Focus Velocity: ${(focus * 100).toInt()}%",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
                Slider(
                    value = focus,
                    onValueChange = { focus = it },
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF00E5FF),
                        activeTrackColor = Color(0xFF00E5FF)
                    ),
                    modifier = Modifier.testTag("form_focus_slider")
                )

                // 4. Stress Index
                Text(
                    text = "System Stress: ${(stress * 100).toInt()}%",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
                Slider(
                    value = stress,
                    onValueChange = { stress = it },
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFE91E63),
                        activeTrackColor = Color(0xFFE91E63)
                    ),
                    modifier = Modifier.testTag("form_stress_slider")
                )

                // 5. Quest Progress
                Text(
                    text = "Active Quest Completion: ${(questCompletion * 100).toInt()}%",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
                Slider(
                    value = questCompletion,
                    onValueChange = { questCompletion = it },
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF8E44AD),
                        activeTrackColor = Color(0xFF8E44AD)
                    ),
                    modifier = Modifier.testTag("form_quest_slider")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Text & toggles cards
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B0D11)),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFF1C2029))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Focus Active Quest Input
                Text(
                    text = "ACTIVE QUEST GOAL",
                    fontSize = 10.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("form_quest_text_input"),
                    value = currentQuestText,
                    onValueChange = { currentQuestText = it },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00FFFF),
                        unfocusedBorderColor = Color(0xFF202633),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.LightGray
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Finance Input
                Text(
                    text = "CURRENT VALUTA CREDIT (CASH)",
                    fontSize = 10.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("form_cash_input"),
                    value = cashVal,
                    onValueChange = { cashVal = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFFBF00),
                        unfocusedBorderColor = Color(0xFF202633),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.LightGray
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Drift warning toggle - "CAGE DRIFT INDICATOR"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (drift) Color(0xFF330C12) else Color(0xFF0A0F15))
                        .border(1.dp, if (drift) Color(0xFFFF3355) else Color(0xFF1E222E), RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.0f)) {
                        Text(
                            text = "DRIFT / DETACHMENT",
                            fontSize = 11.sp,
                            color = if (drift) Color(0xFFFF5252) else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Toggle on if feeling lost, idle, or experiencing cage-fluency errors.",
                            fontSize = 9.sp,
                            color = Color.Gray
                        )
                    }
                    Switch(
                        checked = drift,
                        onCheckedChange = { drift = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFFFF3355),
                            checkedTrackColor = Color(0xFF6E0D1C)
                        ),
                        modifier = Modifier.testTag("form_drift_switch")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Save logging action button
        Button(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("form_save_button"),
            onClick = {
                kbController?.hide()
                val finalCash = cashVal.toFloatOrNull() ?: 0.0f
                viewModel.logMetrics(
                    energyLevel = energy,
                    sleepHours = sleep,
                    mood = moodSelected,
                    focusLevel = focus,
                    stressLevel = stress,
                    questProgress = questCompletion,
                    cash = finalCash,
                    drift = drift,
                    activeQuest = currentQuestText
                )
                // Return to dashboard
                activeTab.value = 0
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFCC)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Save,
                contentDescription = "Save Icon",
                tint = Color(0xFF003828)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "WRITE LOG INTO SESSION",
                fontSize = 12.sp,
                color = Color(0xFF003828),
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        
        Spacer(modifier = Modifier.height(30.dp))
    }
}

@Composable
fun StatsTelemetryScreen(viewModel: MainViewModel) {
    val logs by viewModel.allLogs.collectAsState()

    val totalLogs = logs.size
    val last24HrLogs = logs.filter { System.currentTimeMillis() - it.timestamp < 24 * 60 * 60 * 1000 }
    val driftCount = logs.count { it.drift }
    val driftRatio = if (totalLogs > 0) (driftCount.toFloat() / totalLogs * 100).toInt() else 0

    val averageQuestCompletion = if (totalLogs > 0) {
        (logs.map { it.questProgress }.average() * 100).toInt()
    } else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "TELEMETRY CORE & TRENDS",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFBF00),
            letterSpacing = 2.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        )

        // Tactical line-graph showing Energy trend
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF07090C)),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFF191D26))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ENERGY FLUCTUATIONS",
                        fontSize = 10.sp,
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "TIME INTERVAL: REAL-TIME SEC",
                        fontSize = 8.sp,
                        color = Color.Gray,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom Canvas line-graph Trend Chart
                EnergyTrendChart(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .testTag("energy_trend_chart"),
                    logs = logs
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Aesthetic line tracks energy battery variance over logged coordinates in history.",
                    fontSize = 9.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grid of Stats blocks
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1.2f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1116)),
                border = BorderStroke(1.dp, Color(0xFF1F2432))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("TELEMETRY LOGS", fontSize = 9.sp, color = Color.Gray, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("$totalLogs", fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Total entries", fontSize = 8.sp, color = Color(0xFF00FFCC))
                }
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1.2f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1116)),
                border = BorderStroke(1.dp, Color(0xFF1F2432))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("QUEST STATUS", fontSize = 9.sp, color = Color.Gray, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("$averageQuestCompletion%", fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Completion rate", fontSize = 8.sp, color = Color(0xFFFFBF00))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1.2f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1116)),
                border = BorderStroke(1.dp, Color(0xFF1F2432))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("DRIFT RATIO", fontSize = 9.sp, color = Color.Gray, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("$driftRatio%", fontSize = 22.sp, color = if (driftCount > 0) Color(0xFFFF3355) else Color.White, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Detached blocks", fontSize = 8.sp, color = Color.LightGray)
                }
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1.2f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1116)),
                border = BorderStroke(1.dp, Color(0xFF1F2432))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("VALUTA BALANCE", fontSize = 9.sp, color = Color.Gray, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    val lastCash = logs.firstOrNull()?.cash ?: 0f
                    Text("$${"%.2f".format(lastCash)}", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Current Cache", fontSize = 8.sp, color = Color(0xFF00FFCC))
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // History logs
        Text(
            text = "TELEMETRY SEQUENCE (HISTORY)",
            fontSize = 11.sp,
            color = Color.Gray,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0C10)),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFF1B1F27))
        ) {
            if (logs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No telemetry logs synced.", color = Color.Gray, fontSize = 12.sp)
                }
            } else {
                val formatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(logs) { log ->
                        val dateStr = formatter.format(Date(log.timestamp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0E1117), RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$dateStr - Energy: ${(log.energyLevel * 100).toInt()}% • Focus: ${(log.focusLevel * 100).toInt()}%",
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Quest: ${log.activeQuest}",
                                    fontSize = 9.sp,
                                    color = Color.LightGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            // Small colored pill representing computed state
                            val stateColor = when (viewModel.calculateCompanionState(log)) {
                                CompanionState.THRIVING -> Color(0xFF00FFFF)
                                CompanionState.STABLE -> Color(0xFFFFBF00)
                                CompanionState.STRUGGLING -> Color(0xFF4D79FF)
                                CompanionState.CRITICAL -> Color(0xFF808080)
                            }
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(stateColor)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Reset Database
        Button(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("factory_reset_button"),
            onClick = {
                viewModel.clearAllLogs()
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF330C12)),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFFFF3355))
        ) {
            Text(
                text = "FACTORY RESET TELEMETRY HISTORY",
                color = Color(0xFFFF5252),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        
        Spacer(modifier = Modifier.height(30.dp))
    }
}

// Render dynamic custom Trend chart line inside Canvas
@Composable
fun EnergyTrendChart(
    modifier: Modifier = Modifier,
    logs: List<UserMetric>
) {
    Canvas(modifier = modifier) {
        // Draw grid lines
        val strokeW = 1.dp.toPx()
        val horizGridCount = 4
        val gridColor = Color(0xFF141924)

        for (i in 0..horizGridCount) {
            val y = size.height * (i.toFloat() / horizGridCount)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeW)
        }

        if (logs.size < 2) {
            // Draw default middle baseline when logs are insufficient
            drawLine(
                color = Color(0xFF00FFCC).copy(alpha = 0.4f),
                start = Offset(0f, size.height * 0.4f),
                end = Offset(size.width, size.height * 0.4f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            return@Canvas
        }

        // Sublist of last 8 items to fit nicely, reversed to read oldest to newest left-to-right
        val chartLogs = logs.take(8).reversed()
        val pointsCount = chartLogs.size
        val xSpacing = size.width / (pointsCount - 1)

        val chartPath = Path()
        val filledPath = Path()

        // Iterate and plot coordinate mappings
        chartLogs.forEachIndexed { index, metric ->
            val x = index * xSpacing
            // Energy represents vertical heights (0.0 energy = bottom, 1.0 energy = top)
            // Screen Y = 0 is top, screen Y = height is bottom! So we flip.
            val y = size.height - (metric.energyLevel * size.height)

            if (index == 0) {
                chartPath.moveTo(x, y)
                filledPath.moveTo(x, size.height)
                filledPath.lineTo(x, y)
            } else {
                chartPath.lineTo(x, y)
                filledPath.lineTo(x, y)
            }

            // Draw tiny glowing dot on actual plot points
            drawCircle(
                color = Color(0xFF00FFFF),
                radius = 4.dp.toPx(),
                center = Offset(x, y)
            )

            if (index == pointsCount - 1) {
                filledPath.lineTo(x, size.height)
                filledPath.close()
            }
        }

        // Draw Filled vertical background gradient
        drawPath(
            path = filledPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF00FFFF).copy(alpha = 0.25f),
                    Color.Transparent
                )
            )
        )

        // Draw final glowing connector Line
        drawPath(
            path = chartPath,
            color = Color(0xFF00FFFF),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
