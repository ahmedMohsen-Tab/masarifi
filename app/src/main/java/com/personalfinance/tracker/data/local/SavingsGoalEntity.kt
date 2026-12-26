package com.personalfinance.tracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalfinance.tracker.domain.model.SavingsGoal
import java.time.LocalDate

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val targetMinorUnits: Long,
    val savedMinorUnits: Long,
    val colorArgb: Long,
    val targetDateEpochDay: Long?
)

fun SavingsGoalEntity.toDomain(): SavingsGoal = SavingsGoal(
    id = id,
    name = name,
    targetMinorUnits = targetMinorUnits,
    savedMinorUnits = savedMinorUnits,
    colorArgb = colorArgb,
    targetDate = targetDateEpochDay?.let { LocalDate.ofEpochDay(it) }
)

fun SavingsGoal.toEntity(): SavingsGoalEntity = SavingsGoalEntity(
    id = id,
    name = name,
    targetMinorUnits = targetMinorUnits,
    savedMinorUnits = savedMinorUnits,
    colorArgb = colorArgb,
    targetDateEpochDay = targetDate?.toEpochDay()
)
