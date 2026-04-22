package com.ucepro.crewbudget.core.domain.models

data class Note(
    val id: Int = 0,
    val title: String,
    val isCompleted: Boolean = false
)
