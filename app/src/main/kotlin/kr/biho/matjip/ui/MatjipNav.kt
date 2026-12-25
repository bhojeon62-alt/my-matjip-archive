package kr.biho.matjip.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kr.biho.matjip.ui.edit.EditScreen
import kr.biho.matjip.ui.home.HomeScreen
import java.time.LocalDate

object Routes {
    const val HOME = "home"
    const val EDIT_NEW = "edit/new?photo={photo}&date={date}"
    fun editNew(tempPhotoPath: String, takenDate: LocalDate?) =
        "edit/new?photo=${Uri.encode(tempPhotoPath)}&date=${takenDate?.toString() ?: ""}"
}

@Composable
fun MatjipNavHost() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(onOpenNewRecord = { temp, date -> nav.navigate(Routes.editNew(temp.path, date)) })
        }
        composable(
            Routes.EDIT_NEW,
            arguments = listOf(
                navArgument("photo") { type = NavType.StringType },
                navArgument("date") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val photo = entry.arguments?.getString("photo").orEmpty()
            val date = entry.arguments?.getString("date")?.takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            EditScreen(tempPhotoPath = photo, takenDate = date, onFinished = { nav.popBackStack() })
        }
    }
}
