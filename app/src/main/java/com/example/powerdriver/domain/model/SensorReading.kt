package com.example.powerdriver.domain.model

data class SensorReading(
    val pid: String,
    val value: Float,
    val unit: String,
    val timestamp: Long,
) {
    val isValid: Boolean get() = !value.isNaN()
}
