package com.artteacher.sanatdefterim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.artteacher.sanatdefterim.ui.navigation.Screen
import com.artteacher.sanatdefterim.ui.screens.classes.ClassListScreen
import com.artteacher.sanatdefterim.ui.screens.intro.IntroScreen
import com.artteacher.sanatdefterim.ui.screens.ocr.OcrImportScreen
import com.artteacher.sanatdefterim.ui.screens.student.StudentDetailScreen
import com.artteacher.sanatdefterim.ui.theme.SanatDefterimTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as SanatDefterimApp
        val repository = app.repository

        setContent {
            SanatDefterimTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(repository = repository)
                }
            }
        }
    }
}

@Composable
fun AppNavigation(repository: com.artteacher.sanatdefterim.data.repository.StudentRepository) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Intro.route
    ) {
        composable(Screen.Intro.route) {
            IntroScreen(
                onNavigateToClasses = {
                    navController.navigate(Screen.ClassList.route) {
                        popUpTo(Screen.Intro.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.ClassList.route) {
            ClassListScreen(
                repository = repository,
                onNavigateToOcr = { classId ->
                    navController.navigate(Screen.OcrImport.createRoute(classId))
                },
                onNavigateToStudent = { studentId ->
                    navController.navigate(Screen.StudentDetail.createRoute(studentId))
                }
            )
        }

        composable(
            route = Screen.OcrImport.route,
            arguments = listOf(navArgument("classId") { type = NavType.LongType })
        ) { backStackEntry ->
            val classId = backStackEntry.arguments?.getLong("classId") ?: 0L
            OcrImportScreen(
                classId = classId,
                repository = repository,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.StudentDetail.route,
            arguments = listOf(navArgument("studentId") { type = NavType.LongType })
        ) { backStackEntry ->
            val studentId = backStackEntry.arguments?.getLong("studentId") ?: 0L
            StudentDetailScreen(
                studentId = studentId,
                repository = repository,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
