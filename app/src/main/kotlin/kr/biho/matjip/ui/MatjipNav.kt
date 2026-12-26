package kr.biho.matjip.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kr.biho.matjip.ui.detail.DetailScreen
import kr.biho.matjip.ui.edit.EditMode
import kr.biho.matjip.ui.edit.EditScreen
import kr.biho.matjip.ui.home.HomeScreen
import kr.biho.matjip.ui.settings.SettingsScreen
import java.time.LocalDate

object Routes {
    const val HOME = "home"
    const val EDIT_NEW = "edit/new?photo={photo}&date={date}"
    const val EDIT_EXISTING = "edit/{id}"
    const val DETAIL = "detail/{id}"
    const val SETTINGS = "settings"
    fun editNew(tempPhotoPath: String, takenDate: LocalDate?) =
        "edit/new?photo=${Uri.encode(tempPhotoPath)}&date=${takenDate?.toString() ?: ""}"
    fun editExisting(id: String) = "edit/${Uri.encode(id)}"
    fun detail(id: String) = "detail/${Uri.encode(id)}"
}

/** 홈 ↔ 작성(새 기록) / 홈 → 상세 → 수정. 뒤로 가기 표는 UC-19. */
@Composable
fun MatjipNavHost() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenNewRecord = { temp, date -> nav.navigate(Routes.editNew(temp.path, date)) },
                onOpenRecord = { id -> nav.navigate(Routes.detail(id)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }) }
        composable(
            Routes.EDIT_NEW,
            arguments = listOf(
                navArgument("photo") { type = NavType.StringType },
                navArgument("date") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val photo = entry.arguments?.getString("photo").orEmpty()
            val date = entry.arguments?.getString("date")?.takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            EditScreen(mode = EditMode.New(photo, date), onFinished = { nav.popBackStack() })
        }
        composable(Routes.DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            DetailScreen(
                recordId = id,
                onEdit = { nav.navigate(Routes.editExisting(it)) },
                onGone = { nav.popBackStack(Routes.HOME, inclusive = false) },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.EDIT_EXISTING, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            // 저장·취소 모두 상세로 돌아간다(UC-11 6단계)
            EditScreen(mode = EditMode.Existing(id), onFinished = { nav.popBackStack() })
        }
    }
}
