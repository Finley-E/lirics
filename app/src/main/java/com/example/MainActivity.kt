package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.CompanionState
import com.example.ui.MainDashboardView
import com.example.ui.MainViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("app_main_surface"),
                    color = Color(0xFF07080A) // Deeper tactical black canvas
                ) {
                    HudApplicationContent()
                }
            }
        }
    }
}

@Composable
fun HudApplicationContent(viewModel: MainViewModel = viewModel()) {
    val activeTab = remember { mutableStateOf(0) }
    val compState by viewModel.companionState.collectAsState()

    // Determine tab indicator color based on Companion State
    val stateAccentColor = when (compState) {
        CompanionState.THRIVING -> Color(0xFF00FFFF)  // Neon Cyan
        CompanionState.STABLE -> Color(0xFFFFBF00)    // Amber
        CompanionState.STRUGGLING -> Color(0xFF4D79FF) // Dim Blue
        CompanionState.CRITICAL -> Color(0xFF808080)   // Grayscale
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_root_scaffold"),
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_bottom_navigation_bar"),
                containerColor = Color(0xFF0A0C11),
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    modifier = Modifier.testTag("nav_home_tab"),
                    selected = activeTab.value == 0,
                    onClick = { activeTab.value = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Home Status Hub Indicator"
                        )
                    },
                    label = { Text("HUD") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = stateAccentColor,
                        selectedTextColor = stateAccentColor,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = Color(0xFF161922)
                    )
                )

                NavigationBarItem(
                    modifier = Modifier.testTag("nav_log_tab"),
                    selected = activeTab.value == 1,
                    onClick = { activeTab.value = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.MonitorHeart,
                            contentDescription = "Form Logs System Indicator"
                        )
                    },
                    label = { Text("LOGGER") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = stateAccentColor,
                        selectedTextColor = stateAccentColor,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = Color(0xFF161922)
                    )
                )

                NavigationBarItem(
                    modifier = Modifier.testTag("nav_stats_tab"),
                    selected = activeTab.value == 2,
                    onClick = { activeTab.value = 2 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = "Historical Metrics Indicator"
                        )
                    },
                    label = { Text("STATS") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = stateAccentColor,
                        selectedTextColor = stateAccentColor,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = Color(0xFF161922)
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF060709))
                .padding(innerPadding)
        ) {
            MainDashboardView(
                viewModel = viewModel,
                activeTab = activeTab
            )
        }
    }
}
