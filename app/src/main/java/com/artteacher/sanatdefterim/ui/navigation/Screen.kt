package com.artteacher.sanatdefterim.ui.navigation

sealed class Screen(val route: String) {
    object Intro : Screen("intro")
    object ClassList : Screen("class_list")
    object OcrImport : Screen("ocr_import/{classId}") {
        fun createRoute(classId: Long) = "ocr_import/$classId"
    }
    object StudentDetail : Screen("student_detail/{studentId}") {
        fun createRoute(studentId: Long) = "student_detail/$studentId"
    }
}
