package com.example.cat.domain.model

enum class StepSource {
    HEALTH_CONNECT, MANUAL, SENSOR, NONE
}

enum class DayStatus {
    GOAL_MET, IN_PROGRESS, MISSED, NO_DATA
}

enum class CatMood {
    HAPPY, NEUTRAL, SAD
}

enum class CatBodyStage {
    SLIM, CHUBBY, FAT
}