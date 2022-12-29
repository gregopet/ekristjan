package co.petrin.ekristijan.activity

import java.time.DayOfWeek
import java.time.LocalTime

data class ActivityDTO(
    val id: Int,
    val name: String,
    val slots: List<Slot>,
)

data class Slot(
    val day: DayOfWeek,
    val start: LocalTime,
)