package com.example.alivetasks.data.repository

import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.Task
import java.time.LocalDate

/** Curated, linked records used by Settings' optional sample workspace. */
internal object SampleWorkspaceData {
    private data class ProjectPlan(
        val id: String,
        val name: String,
        val description: String,
        val color: String,
        val priority: String,
        val contact: String,
        val tasks: List<String>
    )

    private val plans = listOf(
        ProjectPlan("sample_project_home_refresh", "Settle into the new apartment", "Move in, make the rooms work well, and take care of the first round of repairs.", "#5266C8", "HIGH", "Maya", listOf(
            "Measure the living room for the sofa", "Photograph the meter readings", "Confirm the key pickup time", "Pack the kitchen essentials box", "Compare warm white paint samples", "Arrange a van for the bookcase", "Label boxes for the upstairs rooms", "Check the hallway width for delivery", "Choose a place for the entryway hooks", "Send the housewarming details", "Order the bedroom curtain rail", "Book the internet installation", "Collect the spare keys from the agent", "Put together the bedside tables", "Look for a narrow shoe rack", "Save the furniture receipts", "Ask about the recycling collection day", "Find the instruction leaflet for the heater", "Sort the last box of kitchen things", "Plan where the plants will go"
        )),
        ProjectPlan("sample_project_learning_plan", "Make time for reading", "Finish the current book and build a steady evening reading routine.", "#7B6C9B", "MEDIUM", "Sam", listOf(
            "Choose a quiet place for evening reading", "Write down the books already on the shelf", "Finish the chapter on attention", "Borrow the next book from the library", "Set a realistic weekday reading goal", "Add the library return date to the calendar", "Read the essay saved from last week", "Make a short list of books to try", "Leave the phone outside the reading spot", "Read for twenty minutes after dinner", "Read the next chapter", "Pick up the library hold", "Try the first chapter of the new book", "Mark a few passages worth revisiting", "Keep a note of questions from the book", "Make a simple weekly reading plan", "Return the books that are finished", "Choose one book for the weekend", "Share a recommendation with a friend", "Review the reading goal at the end of the month"
        )),
        ProjectPlan("sample_project_app_release", "Prepare the AliveTasks release", "Polish the day thread, verify the main flows, and prepare a stable release build.", "#4761B8", "HIGH", "Jordan", listOf(
            "Review the day thread spacing on a small phone", "Check that task notes open from the list", "Verify date changes with a left and right swipe", "Review the focus timer after reopening the app", "Check empty states in the task library", "Confirm project links open the right project", "Try the timeline with timed and anytime tasks", "Review the past day completed-task marker", "Check the settings panel on a second device", "Review the moving checklist screen recording", "Check the release notes for clear wording", "Verify the app icon on the launcher", "Test a clean install with an empty database", "Check that saved focus time survives a restart", "Review the sample workspace cleanup action", "Confirm notes stay linked to their tasks", "Check the status bar color when Library opens", "Run through the overdue task actions", "Prepare the final debug build for review", "Write down the remaining release checks"
        )),
        ProjectPlan("sample_project_portfolio", "Refresh the design portfolio", "Update selected case studies and make the portfolio easier to review.", "#A36D59", "MEDIUM", "Nina", listOf(
            "Choose three projects for the homepage", "Find the original sketches for the planner", "Rewrite the introduction in plain language", "Collect the final screens for the case study", "Ask for permission to show the client work", "Update the project dates and role descriptions", "Replace the blurry prototype images", "Add the research summary to the case study", "Check the mobile portfolio layout", "Trim the case study to the key decisions", "Export the new planner screens", "Update the contact section", "Proofread the captions and labels", "Add a short note on accessibility choices", "Save the portfolio images in one folder", "Check that every case study link works", "Choose a neutral thumbnail for the dashboard", "Ask a friend to review the first page", "Update the PDF portfolio version", "Make a list of roles to apply for"
        )),
        ProjectPlan("sample_project_family_trip", "Plan the family weekend away", "Compare travel options and prepare a relaxed two-night visit.", "#4F8A83", "MEDIUM", "Ari", listOf(
            "Check everyone's dates for the weekend", "Compare train times for Saturday morning", "Ask the hotel about late check-in", "Save two lunch places near the station", "Check the room cancellation terms", "Make a short packing list for the children", "Find the walking route to the museum", "Confirm who is bringing the board games", "Check the weather before booking tickets", "Share the draft itinerary with the family", "Book the train seats together", "Reserve a table for Saturday dinner", "Save the hotel confirmation offline", "Look up the museum opening hours", "Pack chargers and the travel adapter", "Set aside the tickets in the travel folder", "Check whether breakfast is included", "Plan a quiet option if it rains", "Confirm the return train time", "Send the final plan to everyone"
        )),
        ProjectPlan("sample_project_household_budget", "Get the household budget up to date", "Review recurring costs, plan the next few bills, and leave room for savings.", "#64835A", "HIGH", "Lee", listOf(
            "Download the latest electricity statement", "Check the rent payment date", "List the subscriptions used each month", "Compare the mobile plan with current usage", "Set a monthly grocery amount", "Add the annual insurance renewal to the calendar", "Check the last three weeks of travel costs", "Move the receipts into the finance folder", "Review the savings transfer amount", "Note the next council payment date", "Cancel the unused music subscription", "Compare broadband renewal offers", "Check the account balance before payday", "Plan for the car service next month", "Update the shared household expenses", "Set a reminder to review the budget", "Ask about the water bill direct debit", "Move the emergency fund contribution", "Check the small recurring card payments", "Write a short summary for the month"
        )),
        ProjectPlan("sample_project_fitness_routine", "Build a balanced weekly fitness routine", "Keep movement consistent with short sessions that fit around school and work.", "#C06C59", "MEDIUM", "Noah", listOf(
            "Choose two days for a short strength session", "Find the resistance bands in the storage box", "Plan an easy route for the morning walk", "Replace the worn water bottle lid", "Save a ten-minute mobility routine", "Check the community pool timetable", "Lay out trainers before the walk", "Write down a comfortable starting pace", "Add a rest day after the longer session", "Book a beginner class for next week", "Take a morning walk before breakfast", "Try the new mobility routine after class", "Pack a towel and clean shirt for the pool", "Track how the knee feels after the walk", "Refill the bottle before leaving home", "Choose a simple recovery snack", "Look up the class cancellation policy", "Stretch for a few minutes after the ride", "Set out clothes for the weekend walk", "Review which sessions felt manageable"
        )),
        ProjectPlan("sample_project_balcony_garden", "Make the balcony garden easier to care for", "Choose suitable containers and set a simple watering routine for the season.", "#6D946D", "LOW", "Ira", listOf(
            "Check which balcony corners get morning sun", "Measure the space beside the door", "Look up herbs that grow well in containers", "Find the small watering can", "Ask the nursery about a hardy rosemary plant", "Choose pots with drainage holes", "Clear the dry leaves from the railing box", "Save the plant care labels together", "Check whether the shelf is level", "Sketch a layout for the herb pots", "Buy potting mix for the new containers", "Plant the mint in its own pot", "Move the basil away from the cold glass", "Set a reminder to check soil moisture", "Find a tray for water runoff", "Trim the dry stems from the lavender", "Ask the neighbor to water plants on Sunday", "Take a photo to track new growth", "Move the pots before the windy weather", "Review which herbs need more light"
        )),
        ProjectPlan("sample_project_neighbors_dinner", "Host a relaxed dinner with friends", "Plan a simple menu and make sure everyone has the details they need.", "#B27A4F", "MEDIUM", "Dev", listOf(
            "Check which evening works for everyone", "Ask about allergies before choosing the menu", "Choose one main dish that can be prepared early", "Count the chairs around the dining table", "Find the extra serving bowl", "Make a short grocery list", "Check the oven tray is clean", "Choose a playlist for the evening", "Send the building entry instructions", "Set a reminder to chill the drinks", "Buy vegetables for the roast", "Prepare the sauce the night before", "Borrow two extra chairs from downstairs", "Set out plates and glasses", "Put a note by the door for deliveries", "Clear a shelf for guests' coats", "Check the dinner timing with the kitchen", "Pack leftovers into containers", "Send a thank-you message the next day", "Save the menu that worked well"
        )),
        ProjectPlan("sample_project_home_admin", "Take care of home and personal admin", "Keep appointments, small repairs, and important documents organized.", "#667C91", "MEDIUM", "Maya", listOf(
            "Book a dentist appointment", "Renew the library card details", "Find the warranty for the kettle", "Ask the building manager about the hallway light", "Sort the post into action and keep piles", "Check the next eye appointment date", "Save the plumber's contact details", "Replace the batteries in the door sensor", "Scan the signed tenancy document", "Add the bin schedule to the household calendar", "Call the clinic after school", "Pick up the parcel from the collection point", "Check the smoke alarm test date", "Move the passport copies to the secure folder", "Set aside the return label for the shoes", "Ask the repair shop for an update", "Put the spare keys in the labeled drawer", "Update the emergency contact list", "Make a note of the next appointment", "Clear the small admin list before Friday"
        ))
    )

    val projectIds: List<String> = plans.map { it.id }
    val taskIds: List<String> = plans.flatMapIndexed { projectIndex, plan ->
        plan.tasks.indices.map { taskIndex -> taskId(projectIndex, taskIndex) }
    }
    val noteIds: List<String> = plans.flatMapIndexed { projectIndex, _ ->
        (0 until 4).map { noteId(projectIndex, it) }
    }
    val habitIds = listOf("sample_habit_morning_walk", "sample_habit_reading", "sample_habit_water")

    fun projects(today: LocalDate, now: Long): List<Project> = plans.mapIndexed { index, plan ->
        Project(
            id = plan.id,
            name = plan.name,
            description = plan.description,
            colorHex = plan.color,
            iconName = when (index) {
                0 -> "home"
                1 -> "book"
                2 -> "checklist"
                else -> "project"
            },
            startDate = today.minusDays(30).toString(),
            endDate = today.plusDays(14 + index.toLong()).toString(),
            priority = plan.priority,
            status = "IN_PROGRESS",
            createdTime = now,
            lastEditedTime = now,
            isPinned = index < 2
        )
    }

    fun tasks(today: LocalDate, now: Long): List<Task> = plans.flatMapIndexed { projectIndex, plan ->
        plan.tasks.mapIndexed { taskIndex, title ->
            val dayOffset = when (taskIndex) {
                0 -> -30L
                1 -> -14L
                2 -> -7L
                3 -> -3L
                4 -> -14L
                5 -> -7L
                6 -> -2L
                7 -> -1L
                8, 9 -> 0L
                10 -> 1L
                11 -> 2L
                12 -> 4L
                13 -> 7L
                else -> Long.MIN_VALUE
            }
            val date = if (dayOffset == Long.MIN_VALUE) null else today.plusDays(dayOffset).toString()
            val isCompleted = taskIndex in 0..3 || taskIndex == 8
            val priority = when ((projectIndex + taskIndex) % 3) {
                0 -> "High"
                1 -> "Medium"
                else -> "Low"
            }
            val timed = date != null && when (taskIndex) {
                0, 2, 4, 6, 8, 9, 10, 12 -> true
                1, 3, 5, 7, 11, 13 -> projectIndex % 2 == 0
                else -> false
            }
            val startMinutes = 8 * 60 + ((projectIndex * 83 + taskIndex * 47) % (11 * 60))
            val startTime = if (timed) "%02d:%02d".format(startMinutes / 60, startMinutes % 60) else null
            val endMinutes = (startMinutes + 30).coerceAtMost(23 * 60 + 30)
            val endTime = if (timed) "%02d:%02d".format(endMinutes / 60, endMinutes % 60) else null
            val status = when {
                isCompleted -> "Done"
                taskIndex == 9 && projectIndex == 2 -> "In progress"
                else -> "Not started"
            }
            Task(
                id = taskId(projectIndex, taskIndex),
                taskName = title,
                taskDescription = taskDescription(title, plan.name, taskIndex),
                status = status,
                priority = priority,
                dueStartDate = date,
                dueEndDate = date,
                projectId = plan.id,
                createdTime = now - (projectIndex * 20L + taskIndex) * 3_600_000L,
                lastEditedTime = now,
                startTime = startTime,
                endTime = endTime,
                completedAt = if (isCompleted) now - ((-dayOffset).coerceAtLeast(0) * 86_400_000L) else null
            )
        }
    }

    fun notes(now: Long): List<Note> = plans.flatMapIndexed { projectIndex, plan ->
        val firstTaskId = taskId(projectIndex, 0)
        val secondTaskId = taskId(projectIndex, 1)
        val noteContent = listOf(
            "${plan.description}\n\nKeep the next step small and confirm the date before making any bookings.",
            "Useful detail\n${plan.tasks[0]}\n${plan.tasks[1]}\n\nCheck these details before the next planning session.",
            "People and coordination\nMain contact: ${plan.contact}\n\nShare changes early and keep the latest plan in this note.",
            "Next steps\n• ${plan.tasks[2]}\n• ${plan.tasks[3]}\n• ${plan.tasks[4]}\n\nReview after the first two items are complete."
        )
        val titles = listOf("Project brief", "Useful details", "People and coordination", "Next steps")
        (0 until 4).map { noteIndex ->
            val linkedTaskId = if (noteIndex % 2 == 0) firstTaskId else secondTaskId
            Note(
                id = noteId(projectIndex, noteIndex),
                title = titles[noteIndex],
                content = noteContent[noteIndex],
                projectId = plan.id,
                taskId = linkedTaskId,
                taskIdsJson = "[\"$linkedTaskId\"]",
                isPinned = projectIndex == 0 && noteIndex == 0,
                createdTime = now - noteIndex * 86_400_000L,
                lastEditedTime = now - noteIndex * 60_000L
            )
        }
    }

    fun habits(today: LocalDate): List<Habit> = listOf(
        Habit(id = habitIds[0], name = "Take a morning walk", streak = 4, maximumStreak = 9, lastCompletionDate = today.minusDays(1).toString()),
        Habit(id = habitIds[1], name = "Read for 20 minutes", streak = 2, maximumStreak = 6, lastCompletionDate = today.minusDays(1).toString()),
        Habit(id = habitIds[2], name = "Fill the water bottle", streak = 0, maximumStreak = 5)
    )

    private fun taskId(projectIndex: Int, taskIndex: Int): String = when (projectIndex to taskIndex) {
        0 to 0 -> "sample_task_plan_room"
        0 to 4 -> "sample_task_choose_paint"
        0 to 9 -> "sample_task_send_invite"
        0 to 14 -> "sample_task_unscheduled_idea"
        1 to 10 -> "sample_task_reading_list"
        2 to 9 -> "sample_task_review_launch"
        9 to 10 -> "sample_task_book_dentist"
        else -> "sample_task_${projectIndex + 1}_${taskIndex + 1}"
    }

    private fun noteId(projectIndex: Int, noteIndex: Int): String = when (projectIndex to noteIndex) {
        0 to 0 -> "sample_note_room_measurements"
        0 to 1 -> "sample_note_housewarming_list"
        1 to 0 -> "sample_note_reading_queue"
        else -> "sample_note_${projectIndex + 1}_${noteIndex + 1}"
    }

    private fun taskDescription(title: String, projectName: String, index: Int): String = when (index % 4) {
        0 -> "Part of $projectName. Gather what is needed before getting started."
        1 -> "Check the details, then update the project note with the result."
        2 -> "Allow a little time for this and share any change with the people involved."
        else -> "Keep this practical and mark the next action once it is ready."
    }
}
