package com.example.alivetasks.data.dao

import androidx.room.*
import com.example.alivetasks.data.model.Habit
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: Habit)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<Habit>)

    @Update
    suspend fun updateHabit(habit: Habit)

    @Delete
    suspend fun deleteHabit(habit: Habit)

    @Query("SELECT * FROM habits ORDER BY name ASC")
    fun getAllHabits(): Flow<List<Habit>>

    @Query("SELECT * FROM habits WHERE id = :habitId")
    fun getHabitById(habitId: String): Flow<Habit?>

    @Query("SELECT * FROM habits WHERE id = :id")
    fun getHabitByIdDirect(id: String): Habit?

    @Query("SELECT * FROM habits ORDER BY name ASC")
    fun getAllHabitsDirect(): List<Habit>

    @Query("SELECT id FROM habits WHERE id IN (:ids)")
    suspend fun getExistingIds(ids: List<String>): List<String>

    @Query("DELETE FROM habits WHERE id IN (:ids)")
    suspend fun deleteHabitsByIds(ids: List<String>)
}
