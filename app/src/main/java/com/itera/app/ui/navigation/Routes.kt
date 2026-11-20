package com.itera.app.ui.navigation

const val SUBJECT_ID_ARG = "subjectId"
const val SUBJECT_DETAIL_ROUTE = "subject/{$SUBJECT_ID_ARG}"

fun subjectDetailRoute(subjectId: String) = "subject/$subjectId"