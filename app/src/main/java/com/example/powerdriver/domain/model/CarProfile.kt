package com.example.powerdriver.domain.model

data class CarProfile(
    val id: Long = 0,
    val name: String,
    val upshiftRpm: Int = 3200,
    val downshiftRpm: Int = 1500,
    val redlineRpm: Int = 6500,
    val isActive: Boolean = false,
)
