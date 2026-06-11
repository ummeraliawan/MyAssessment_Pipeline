package com.example.myassessment.ui.navigation

import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable
    data object List : Route

    @Serializable
    data class Detail(val transcriptionId: Long) : Route
}
