package com.wlt.ai_koc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.wlt.ai_koc.ui.screens.CurriculumScreen
import com.wlt.ai_koc.ui.screens.ExamsScreen
import com.wlt.ai_koc.ui.screens.FocusScreen
import com.wlt.ai_koc.ui.screens.ProfileScreen
import com.wlt.ai_koc.ui.theme.AIKocTheme

private enum class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    CURRICULUM("curriculum", "Konular", Icons.Filled.MenuBook),
    EXAMS("exams", "Denemeler", Icons.Filled.Analytics),
    FOCUS("focus", "Odak", Icons.Filled.Timer),
    PROFILE("profile", "Profil", Icons.Filled.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AIKocTheme(darkTheme = true) {
                AICocMainShell()
            }
        }
    }
}

@Composable
private fun AICocMainShell() {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.CURRICULUM) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                        label = { Text(text = tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        val screenModifier = Modifier.padding(innerPadding)
        when (selectedTab) {
            MainTab.CURRICULUM -> CurriculumScreen(modifier = screenModifier)
            MainTab.EXAMS -> ExamsScreen(modifier = screenModifier)
            MainTab.FOCUS -> FocusScreen(modifier = screenModifier)
            MainTab.PROFILE -> ProfileScreen(modifier = screenModifier)
        }
    }
}