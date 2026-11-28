package com.yesmin.ai.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yesmin.ai.data.prefs.OnboardingStore
import com.yesmin.ai.ui.chat.ChatScreen
import com.yesmin.ai.ui.home.HomeScreen
import com.yesmin.ai.ui.onboarding.OnboardingScreen
import com.yesmin.ai.ui.permissions.PermissionScreen
import com.yesmin.ai.ui.settings.GeminiSettingsScreen
import com.yesmin.ai.ui.voice.VoiceScreen
import com.yesmin.ai.ui.control.AppControlScreen
import com.yesmin.ai.ui.calls.CallScreen
import com.yesmin.ai.ui.coding.CodingScreen
import com.yesmin.ai.ui.memory.MemoryScreen
import com.yesmin.ai.ui.privacy.PrivacyScreen
import com.yesmin.ai.ui.splash.SplashScreen
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val PERMISSIONS = "permissions"
    const val HOME = "home"
    const val CHAT = "chat?msg={msg}"
    const val SETTINGS = "settings"
    const val VOICE = "voice"
    const val APP_CONTROL = "app_control"
    const val CALLS = "calls"
    const val CODING = "coding"
    const val MEMORY = "memory"
    const val PRIVACY = "privacy"

    fun chat(message: String = ""): String = "chat?msg=${Uri.encode(message)}"
}

@Composable
fun YesminNavHost() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val store = remember { OnboardingStore(context.applicationContext) }
    val scope = rememberCoroutineScope()

    val onboardingDone by store.onboardingDone
        .map<Boolean, Boolean?> { it }
        .collectAsStateWithLifecycle(initialValue = null)

    NavHost(navController = navController, startDestination = Routes.SPLASH) {

        composable(Routes.SPLASH) {
            SplashScreen(ready = onboardingDone != null) {
                val next = if (onboardingDone == true) Routes.HOME else Routes.ONBOARDING
                navController.navigate(next) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            }
        }

        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onFinish = { navController.navigate(Routes.PERMISSIONS) }
            )
        }

        composable(Routes.PERMISSIONS) {
            PermissionScreen(
                onContinue = {
                    scope.launch { store.setOnboardingDone(true) }
                    navController.navigate(Routes.HOME) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                onOpenChat = { message -> navController.navigate(Routes.chat(message)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenVoice = { navController.navigate(Routes.VOICE) },
                onOpenControl = { navController.navigate(Routes.APP_CONTROL) },
                onOpenCalls = { navController.navigate(Routes.CALLS) },
                onOpenCoding = { navController.navigate(Routes.CODING) },
                onOpenMemory = { navController.navigate(Routes.MEMORY) }
            )
        }

        composable(
            route = Routes.CHAT,
            arguments = listOf(
                navArgument("msg") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { entry ->
            ChatScreen(
                onBack = { navController.popBackStack() },
                initialMessage = entry.arguments?.getString("msg").orEmpty(),
                onOpenMemory = { navController.navigate(Routes.MEMORY) }
            )
        }

        composable(Routes.VOICE) {
            VoiceScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.APP_CONTROL) {
            AppControlScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.CALLS) {
            CallScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.CODING) {
            CodingScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.MEMORY) {
            MemoryScreen(
                onBack = { navController.popBackStack() },
                onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                onOpenConversation = {
                    navController.navigate(Routes.chat("")) {
                        popUpTo(Routes.MEMORY) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.PRIVACY) {
            PrivacyScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.SETTINGS) {
            GeminiSettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
