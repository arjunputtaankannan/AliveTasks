package com.example.alivetasks.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import androidx.room.RoomWarnings
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: Goal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(goals: List<Goal>)

    @Update
    suspend fun updateGoal(goal: Goal)

    @Query("SELECT * FROM goals WHERE id = :goalId")
    fun getGoalById(goalId: String): Flow<Goal?>

    @Query("SELECT * FROM goals WHERE id = :goalId")
    suspend fun getGoalByIdDirect(goalId: String): Goal?

    @Query("SELECT * FROM goals ORDER BY goalName ASC")
    fun getAllGoals(): Flow<List<Goal>>

    @Query("SELECT * FROM goals ORDER BY goalName ASC")
    suspend fun getAllGoalsDirect(): List<Goal>

    @Query("DELETE FROM goals WHERE id = :goalId")
    suspend fun deleteGoalById(goalId: String)

    @Query("DELETE FROM goals")
    suspend fun deleteAllGoals()
}

@Dao
interface HabitDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: Habit)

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
}

// PlanDao Content
@Dao
interface PlanDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: Plan)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlans(plans: List<Plan>)

    @Update
    suspend fun updatePlan(plan: Plan)

    @Query("SELECT * FROM plans WHERE id = :planId")
    fun getPlanById(planId: String): Flow<Plan?>

    @Query("SELECT * FROM plans WHERE id = :planId")
    suspend fun getPlanByIdDirect(planId: String): Plan?

    @Query("SELECT * FROM plans WHERE goalId = :goalId ORDER BY planName ASC")
    fun getPlansByGoalId(goalId: String): Flow<List<Plan>>

    @Query("SELECT * FROM plans ORDER BY planName ASC")
    fun getAllPlans(): Flow<List<Plan>>

    @Query("SELECT * FROM plans ORDER BY planName ASC")
    suspend fun getAllPlansDirect(): List<Plan>

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH) // Retain if Plan still has goalName for this query
    @Query("""
        SELECT 
            plans.*, 
            goals.goalName AS goalName 
        FROM plans 
        LEFT JOIN goals ON plans.goalId = goals.id 
        ORDER BY plans.planName ASC
    """ )
    fun getAllPlansWithGoalName(): Flow<List<Plan>>

    @Query("DELETE FROM plans WHERE id = :planId")
    suspend fun deletePlanById(planId: String)

    @Query("DELETE FROM plans WHERE goalId = :goalId")
    suspend fun deletePlansByGoalId(goalId: String)

    @Query("DELETE FROM plans")
    suspend fun deleteAllPlans()
}

// TaskDao Content
@Dao
interface TaskDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    @Update
    suspend fun updateTask(task: Task)

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: String): Task?

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    @Query("""
        SELECT 
            tasks.*, 
            plans.planName AS planName,
            goals.goalName AS goalName
        FROM tasks 
        LEFT JOIN plans ON tasks.planId = plans.id
        LEFT JOIN goals ON plans.goalId = goals.id
        ORDER BY tasks.dueStartDate ASC 
    """ )
    fun observeAllTasks(): Flow<List<Task>>

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    @Query("SELECT tasks.*, plans.planName AS planName, goals.goalName AS goalName FROM tasks LEFT JOIN plans ON tasks.planId = plans.id LEFT JOIN goals ON plans.goalId = goals.id WHERE tasks.dueStartDate IS NULL OR tasks.dueStartDate = '' ORDER BY tasks.createdTime DESC")
    fun observeTasksNoDueDate(): Flow<List<Task>>

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    @Query("DELETE FROM tasks WHERE planId = :planId")
    suspend fun deleteTasksByPlanId(planId: String)

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    @Query("""
        SELECT
            tasks.*,
            plans.planName AS planName,
            goals.goalName AS goalName
        FROM tasks
        LEFT JOIN plans ON tasks.planId = plans.id
        LEFT JOIN goals ON plans.goalId = goals.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != '' 
          AND tasks.dueStartDate <= :today 
          AND :today <= COALESCE(tasks.dueEndDate, tasks.dueStartDate)
        ORDER BY tasks.dueStartDate ASC
    """ )
    fun observeTodayTasks(today: String): Flow<List<Task>>

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    @Query("""
        SELECT
            tasks.*,
            plans.planName AS planName,
            goals.goalName AS goalName
        FROM tasks
        LEFT JOIN plans ON tasks.planId = plans.id
        LEFT JOIN goals ON plans.goalId = goals.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != ''
          AND (
            (tasks.dueEndDate IS NOT NULL AND tasks.dueEndDate != '' AND tasks.dueEndDate < :today)
            OR
            ((tasks.dueEndDate IS NULL OR tasks.dueEndDate = '') AND tasks.dueStartDate < :today)
          )
          AND tasks.status != 'Done'
        ORDER BY tasks.dueStartDate ASC
    """ )
    fun observeTasksDue(today: String): Flow<List<Task>>

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    @Query("""
        SELECT
            tasks.*,
            plans.planName AS planName,
            goals.goalName AS goalName
        FROM tasks
        LEFT JOIN plans ON tasks.planId = plans.id
        LEFT JOIN goals ON plans.goalId = goals.id
        WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != '' AND tasks.dueStartDate > :today
          AND tasks.status != 'Done'
        ORDER BY tasks.dueStartDate ASC
    """ )
    fun observeUpcomingTasks(today: String): Flow<List<Task>>

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    @Query("""
    SELECT
        tasks.*,
        plans.planName AS planName,
        goals.goalName AS goalName
    FROM tasks
    LEFT JOIN plans ON tasks.planId = plans.id
    LEFT JOIN goals ON plans.goalId = goals.id
    WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != ''
      AND (
        (tasks.dueEndDate IS NOT NULL AND tasks.dueEndDate != '' AND tasks.dueEndDate < :today)
        OR
        ((tasks.dueEndDate IS NULL OR tasks.dueEndDate = '') AND tasks.dueStartDate < :today)
      )
      AND tasks.status != 'Done'
    ORDER BY tasks.dueStartDate ASC
""" )
    fun getTasksDueForWidget(today: String): List<Task>

    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    @Query("""
    SELECT
        tasks.*,
        plans.planName AS planName,
        goals.goalName AS goalName
    FROM tasks
    LEFT JOIN plans ON tasks.planId = plans.id
    LEFT JOIN goals ON plans.goalId = goals.id
    WHERE tasks.dueStartDate IS NOT NULL AND tasks.dueStartDate != '' 
      AND tasks.dueStartDate <= :today 
      AND :today <= COALESCE(tasks.dueEndDate, tasks.dueStartDate)
    ORDER BY tasks.dueStartDate ASC
""" )
    fun getTodayTasksForWidget(today: String): List<Task>
}
