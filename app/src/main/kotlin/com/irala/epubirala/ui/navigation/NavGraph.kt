package com.irala.epubirala.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.irala.epubirala.ui.screens.BookmarksScreen
import com.irala.epubirala.ui.screens.LibraryScreen
import com.irala.epubirala.ui.screens.NotesScreen
import com.irala.epubirala.ui.screens.ReaderScreen
import com.irala.epubirala.ui.screens.SettingsScreen
import com.irala.epubirala.viewmodel.SettingsViewModel

sealed class Screen(val route: String) {
    object Library   : Screen("library")
    object Settings  : Screen("settings")
    object Reader    : Screen("reader/{bookId}") {
        fun createRoute(bookId: String) = "reader/$bookId"
    }
    object Bookmarks : Screen("bookmarks/{bookId}") {
        fun createRoute(bookId: String) = "bookmarks/$bookId"
    }
    object Notes     : Screen("notes/{bookId}") {
        fun createRoute(bookId: String) = "notes/$bookId"
    }
}

@Composable
fun NavGraph(settingsViewModel: SettingsViewModel) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.Library.route) {

        composable(Screen.Library.route) {
            LibraryScreen(
                onOpenBook     = { bookId -> navController.navigate(Screen.Reader.createRoute(bookId)) },
                onOpenSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                settingsViewModel = settingsViewModel,
                onBack            = { navController.popBackStack() }
            )
        }

        composable(
            route     = Screen.Reader.route,
            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId") ?: return@composable
            ReaderScreen(
                bookId            = bookId,
                settingsViewModel = settingsViewModel,
                onBack            = { navController.popBackStack() },
                onOpenBookmarks   = { navController.navigate(Screen.Bookmarks.createRoute(bookId)) },
                onOpenNotes       = { navController.navigate(Screen.Notes.createRoute(bookId)) }
            )
        }

        composable(
            route     = Screen.Bookmarks.route,
            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId") ?: return@composable
            BookmarksScreen(
                bookId = bookId,
                onBack = { navController.popBackStack() },
                onNavigateToChapter = { chapterIndex ->
                    // Pop back to reader then navigate to chapter via SavedStateHandle
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("jumpToChapter", chapterIndex)
                    navController.popBackStack()
                }
            )
        }

        composable(
            route     = Screen.Notes.route,
            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId") ?: return@composable
            NotesScreen(
                bookId = bookId,
                onBack = { navController.popBackStack() },
                onNavigateToChapter = { chapterIndex ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("jumpToChapter", chapterIndex)
                    navController.popBackStack()
                }
            )
        }
    }
}
