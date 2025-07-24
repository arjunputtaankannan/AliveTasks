package com.example.alivetasks.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.alivetasks.data.model.Plan
import com.example.alivetasks.data.notion.model.PlanWithGoalName
import kotlinx.coroutines.flow.Flow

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

    @Query("SELECT * FROM plans ORDER BY planName ASC") // New direct getter for all plans
    suspend fun getAllPlansDirect(): List<Plan> // New direct getter for all plans

    /**
     * Fetches all plans along with the name of their associated goal.
     * Plans without a goal (goalId is NULL) will still be included, but goalName will be NULL.
     */
    @Query("""
        SELECT 
            plans.*, 
            goals.goalName AS goalName 
        FROM plans 
        LEFT JOIN goals ON plans.goalId = goals.id 
        ORDER BY plans.planName ASC
    """)
    fun getAllPlansWithGoalName(): Flow<List<PlanWithGoalName>>

    @Query("DELETE FROM plans WHERE id = :planId")
    suspend fun deletePlanById(planId: String)

    @Query("DELETE FROM plans WHERE goalId = :goalId")
    suspend fun deletePlansByGoalId(goalId: String)

    @Query("DELETE FROM plans")
    suspend fun deleteAllPlans()
}

