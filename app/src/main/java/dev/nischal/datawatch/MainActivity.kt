package dev.nischal.datawatch

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.nischal.datawatch.ui.MainShell
import dev.nischal.datawatch.ui.OnboardingScreen
import dev.nischal.datawatch.ui.theme.DataWatchTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        AppGraph.init(applicationContext)

        setContent {
            DataWatchTheme {
                val prefs by AppGraph.prefs.state.collectAsState()
                var editingPlan by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(prefs.onboarded) {
                    if (prefs.onboarded) AppGraph.repo.refresh()
                }

                if (!prefs.onboarded || editingPlan) {
                    OnboardingScreen(
                        prefs = prefs,
                        firstRun = !prefs.onboarded,
                        onFinish = {
                            editingPlan = false
                            AppGraph.repo.refresh()
                        },
                        onCancel = if (prefs.onboarded) ({ editingPlan = false }) else null
                    )
                } else {
                    MainShell(onEditPlan = { editingPlan = true })
                }
            }
        }
    }
}
