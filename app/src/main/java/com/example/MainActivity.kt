package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.HabitRepository
import com.example.data.local.HabitDatabase
import com.example.data.local.OwnerTypes
import com.example.reminder.ReminderNotificationHelper
import com.example.reminder.ReminderScheduler
import com.example.ui.HabitViewModel
import com.example.ui.screens.ActivityDetailScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DuolingoScreen
import com.example.ui.theme.HabitFlowTheme

object Routes {
    const val DASHBOARD = "dashboard"
    const val DUOLINGO = "duolingo"
    const val DUOLINGO_ACTIVITY = "duolingo_activity/{activityId}"
    const val MAIN_ACTIVITY = "main_activity/{activityId}"

    fun duolingoActivity(id: Long): String = "duolingo_activity/$id"
    fun mainActivity(id: Long): String = "main_activity/$id"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderNotificationHelper.ensureChannel(this)
        setContent {
            HabitFlowTheme {
                HabitFlowApp()
            }
        }
    }
}

@Composable
fun HabitFlowApp() {
    val navController = rememberNavController()
    val viewModel: HabitViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = HabitDatabase.getInstance(app)
                val scheduler = ReminderScheduler(app)
                val repository = HabitRepository(
                    dao = db.habitDao(),
                    reminderScheduler = scheduler,
                    appContext = app,
                )
                HabitViewModel(repository)
            }
        },
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,
    ) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                state = dashboardState,
                onToggleMainActivity = { id -> viewModel.toggleMainActivityToday(id) },
                onOpenMainActivity = { id ->
                    navController.navigate(Routes.mainActivity(id))
                },
                onOpenDuolingo = {
                    navController.navigate(Routes.DUOLINGO)
                },
                onAddMainActivity = { title, subtitle, targetMinutes ->
                    viewModel.addMainActivity(
                        title = title,
                        subtitle = subtitle,
                        iconKey = "custom",
                        accentKey = "cobalt",
                        targetMinutes = targetMinutes,
                    )
                },
            )
        }

        composable(Routes.DUOLINGO) {
            DuolingoScreen(
                state = dashboardState,
                onBack = { navController.popBackStack() },
                onToggleSubActivity = { id -> viewModel.toggleDuolingoToday(id) },
                onOpenSubActivity = { id ->
                    navController.navigate(Routes.duolingoActivity(id))
                },
                onAddSubActivity = { name, category, iconKey, accentKey, targetMinutes ->
                    viewModel.addDuolingoActivity(name, category, iconKey, accentKey, targetMinutes)
                },
                onEditSubActivity = { id, name, category, iconKey, accentKey, targetMinutes ->
                    viewModel.updateDuolingoActivity(id, name, category, iconKey, accentKey, targetMinutes)
                },
                onDeleteSubActivity = { id -> viewModel.deleteDuolingoActivity(id) },
            )
        }

        composable(
            route = Routes.DUOLINGO_ACTIVITY,
            arguments = listOf(navArgument("activityId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val activityId = backStackEntry.arguments?.getLong("activityId") ?: 0L
            val detail by viewModel.observeDuolingoActivityDetail(activityId)
                .collectAsStateWithLifecycle(initialValue = null)

            ActivityDetailScreen(
                detail = detail,
                timerState = timerState,
                onBack = { navController.popBackStack() },
                onToggleToday = { viewModel.toggleDuolingoToday(activityId) },
                onLogSession = { mins, note ->
                    viewModel.logSession(OwnerTypes.DUOLINGO_SUB, activityId, mins, note)
                },
                onDeleteLog = { logId -> viewModel.deleteCompletionLog(logId) },
                onUpdateReminder = { enabled, hour, minute, message ->
                    viewModel.updateReminder(OwnerTypes.DUOLINGO_SUB, activityId, enabled, hour, minute, message)
                },
                onStartTimer = { viewModel.startOrResumeTimer(OwnerTypes.DUOLINGO_SUB, activityId) },
                onPauseTimer = { viewModel.pauseTimer() },
                onResetTimer = { viewModel.resetTimer() },
                onEditDuolingo = { name, category, iconKey, accentKey, targetMinutes ->
                    viewModel.updateDuolingoActivity(activityId, name, category, iconKey, accentKey, targetMinutes)
                },
                onEditMain = { _, _, _ -> },
                onDeleteActivity = { viewModel.deleteDuolingoActivity(activityId) },
            )
        }

        composable(
            route = Routes.MAIN_ACTIVITY,
            arguments = listOf(navArgument("activityId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val activityId = backStackEntry.arguments?.getLong("activityId") ?: 0L
            val detail by viewModel.observeMainActivityDetail(activityId)
                .collectAsStateWithLifecycle(initialValue = null)

            ActivityDetailScreen(
                detail = detail,
                timerState = timerState,
                onBack = { navController.popBackStack() },
                onToggleToday = { viewModel.toggleMainActivityToday(activityId) },
                onLogSession = { mins, note ->
                    viewModel.logSession(OwnerTypes.MAIN_ACTIVITY, activityId, mins, note)
                },
                onDeleteLog = { logId -> viewModel.deleteCompletionLog(logId) },
                onUpdateReminder = { enabled, hour, minute, message ->
                    viewModel.updateReminder(OwnerTypes.MAIN_ACTIVITY, activityId, enabled, hour, minute, message)
                },
                onStartTimer = { viewModel.startOrResumeTimer(OwnerTypes.MAIN_ACTIVITY, activityId) },
                onPauseTimer = { viewModel.pauseTimer() },
                onResetTimer = { viewModel.resetTimer() },
                onEditDuolingo = { _, _, _, _, _ -> },
                onEditMain = { title, subtitle, targetMinutes ->
                    viewModel.updateMainActivityDetails(activityId, title, subtitle, targetMinutes)
                },
                onDeleteActivity = { viewModel.deleteMainActivity(activityId) },
            )
        }
    }
}
