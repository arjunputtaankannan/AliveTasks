package com.example.alivetasks.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.core.content.FileProvider
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.reminder.ReminderManager
import com.example.alivetasks.data.model.ProjectAttachment
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.dao.normalizeIncomingPriority
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appDatabase: AppDatabase
) {

    // --- 1. FULL JSON BACKUP EXPORT ---
    suspend fun exportBackupJson(): Pair<String, File?> = withContext(Dispatchers.IO) {
        val projects = appDatabase.projectDao().getAllProjectsDirect()
        val tasks = appDatabase.taskDao().getAllTasksWithRelatedNamesDirect().map { it.task }
        val notes = appDatabase.noteDao().getAllNotesWithRelatedNamesDirect().map { it.note }
        val habits = appDatabase.habitDao().getAllHabitsDirect()

        val root = JSONObject().apply {
            put("version", 1)
            put("appName", "AliveTasks")
            put("exportTimestamp", System.currentTimeMillis())
            put("exportDate", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))

            val projArr = JSONArray()
            projects.forEach { p ->
                projArr.put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("description", p.description ?: "")
                    put("colorHex", p.colorHex ?: "")
                    put("iconName", p.iconName ?: "")
                    put("emoji", p.emoji ?: "")
                    put("startDate", p.startDate ?: "")
                    put("endDate", p.endDate ?: "")
                    put("priority", p.priority ?: "MEDIUM")
                    put("status", p.status)
                    put("isPinned", p.isPinned)
                    put("archivedAt", p.archivedAt ?: JSONObject.NULL)
                    put("deletedAt", p.deletedAt ?: JSONObject.NULL)
                    put("reminderTimeMillis", p.reminderTimeMillis ?: JSONObject.NULL)
                    put("reminderMode", p.reminderMode)
                    put("reminderRulesJson", p.reminderRulesJson ?: JSONObject.NULL)
                    put("createdTime", p.createdTime)
                    put("lastEditedTime", p.lastEditedTime)
                })
            }
            put("projects", projArr)

            val milestoneArr = JSONArray()
            projects.forEach { project ->
                appDatabase.projectMilestoneDao().getForProject(project.id).forEach { milestone ->
                    milestoneArr.put(JSONObject().apply {
                        put("id", milestone.id)
                        put("projectId", milestone.projectId)
                        put("title", milestone.title)
                        put("plannedAt", milestone.plannedAt ?: "")
                        put("completedAt", milestone.completedAt ?: JSONObject.NULL)
                        put("linkedTaskIdsJson", milestone.linkedTaskIdsJson ?: "")
                        put("autoCompleted", milestone.autoCompleted)
                        put("position", milestone.position)
                    })
                }
            }
            put("projectMilestones", milestoneArr)

            val attachmentArr = JSONArray()
            projects.forEach { project ->
                appDatabase.projectAttachmentDao().observeForProject(project.id).first().forEach { attachment ->
                    attachmentArr.put(JSONObject().apply {
                        put("id", attachment.id)
                        put("projectId", attachment.projectId)
                        put("kind", attachment.kind)
                        put("uriOrUrl", attachment.uriOrUrl)
                        put("name", attachment.name)
                        put("sizeBytes", attachment.sizeBytes ?: JSONObject.NULL)
                        put("addedAt", attachment.addedAt)
                    })
                }
            }
            put("projectAttachments", attachmentArr)

            val taskArr = JSONArray()
            tasks.forEach { t ->
                taskArr.put(JSONObject().apply {
                    put("id", t.id)
                    put("taskName", t.taskName)
                    put("emoji", t.emoji ?: "")
                    put("taskDescription", t.taskDescription ?: "")
                    put("status", t.status)
                    put("priority", t.priority)
                    put("dueStartDate", t.dueStartDate ?: "")
                    put("dueEndDate", t.dueEndDate ?: "")
                    put("projectId", t.projectId ?: "")
                    put("subtasksJson", t.subtasksJson ?: "")
                    put("startTime", t.startTime ?: "")
                    put("endTime", t.endTime ?: "")
                    put("rescheduleCount", t.rescheduleCount)
                    put("recurrenceRule", t.recurrenceRule ?: "")
                    put("reminderTimeMillis", t.reminderTimeMillis ?: JSONObject.NULL)
                    put("reminderMode", t.reminderMode)
                    put("reminderRulesJson", t.reminderRulesJson ?: JSONObject.NULL)
                    put("deletedAt", t.deletedAt ?: JSONObject.NULL)
                    put("createdTime", t.createdTime)
                    put("lastEditedTime", t.lastEditedTime)
                })
            }
            put("tasks", taskArr)

            val noteArr = JSONArray()
            notes.forEach { n ->
                noteArr.put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("content", n.content)
                    put("projectId", n.projectId ?: "")
                    put("taskId", n.taskId ?: "")
                    put("taskIdsJson", n.taskIdsJson ?: "")
                    put("colorHex", n.colorHex ?: "")
                    put("typeName", n.typeName ?: "")
                    put("isPinned", n.isPinned)
                    put("isEncrypted", n.isEncrypted)
                    put("emoji", n.emoji ?: "")
                    put("deletedAt", n.deletedAt ?: JSONObject.NULL)
                    put("createdTime", n.createdTime)
                    put("lastEditedTime", n.lastEditedTime)
                })
            }
            put("notes", noteArr)

            val habitArr = JSONArray()
            habits.forEach { h ->
                habitArr.put(JSONObject().apply {
                    put("id", h.id)
                    put("name", h.name)
                    put("streak", h.streak)
                    put("maximumStreak", h.maximumStreak)
                    put("lastCompletionDate", h.lastCompletionDate ?: "")
                })
            }
            put("habits", habitArr)
        }

        val jsonString = root.toString(2)
        val file = saveStringToDownloads("AliveTasks_Backup_${System.currentTimeMillis()}.json", jsonString)
        Pair(jsonString, file)
    }

    // --- 2. RESTORE FROM JSON BACKUP ---
    suspend fun restoreFromJson(jsonString: String): String = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonString)
            val projArr = root.optJSONArray("projects") ?: JSONArray()
            val taskArr = root.optJSONArray("tasks") ?: JSONArray()
            val noteArr = root.optJSONArray("notes") ?: JSONArray()
            val habitArr = root.optJSONArray("habits") ?: JSONArray()
            val milestoneArr = root.optJSONArray("projectMilestones") ?: JSONArray()
            val attachmentArr = root.optJSONArray("projectAttachments") ?: JSONArray()

            val projects = mutableListOf<Project>()
            for (i in 0 until projArr.length()) {
                val obj = projArr.getJSONObject(i)
                projects.add(
                    Project(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = obj.getString("name"),
                        description = obj.optString("description").ifBlank { null },
                        colorHex = obj.optString("colorHex").ifBlank { null },
                        iconName = obj.optString("iconName").ifBlank { null },
                        emoji = obj.optString("emoji").ifBlank { null },
                        startDate = obj.optString("startDate").ifBlank { null },
                        endDate = obj.optString("endDate").ifBlank { null },
                        priority = obj.optString("priority", "MEDIUM"),
                        status = obj.optString("status", "IN_PROGRESS"),
                        isPinned = obj.optBoolean("isPinned", false),
                        archivedAt = if (obj.has("archivedAt") && !obj.isNull("archivedAt")) obj.optLong("archivedAt") else null,
                        deletedAt = if (obj.has("deletedAt") && !obj.isNull("deletedAt")) obj.optLong("deletedAt") else null,
                        reminderTimeMillis = obj.optLong("reminderTimeMillis").takeIf { it > 0 },
                        reminderMode = obj.optString("reminderMode", "NOTIFICATION"),
                        reminderRulesJson = obj.optString("reminderRulesJson").takeUnless { it.isBlank() || obj.isNull("reminderRulesJson") },
                        createdTime = obj.optLong("createdTime", System.currentTimeMillis()),
                        lastEditedTime = obj.optLong("lastEditedTime", System.currentTimeMillis())
                    )
                )
            }

            val tasks = mutableListOf<Task>()
            for (i in 0 until taskArr.length()) {
                val obj = taskArr.getJSONObject(i)
                tasks.add(
                    Task(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        taskName = obj.getString("taskName"),
                        emoji = obj.optString("emoji").ifBlank { null },
                        taskDescription = obj.optString("taskDescription").ifBlank { null },
                        status = obj.optString("status", "Not started"),
                        priority = obj.optString("priority", Task.NO_PRIORITY).ifBlank { Task.NO_PRIORITY },
                        dueStartDate = obj.optString("dueStartDate").ifBlank { null },
                        dueEndDate = obj.optString("dueEndDate").ifBlank { null },
                        projectId = obj.optString("projectId").ifBlank { null },
                        createdTime = obj.optLong("createdTime", System.currentTimeMillis()),
                        lastEditedTime = obj.optLong("lastEditedTime", System.currentTimeMillis()),
                        subtasksJson = obj.optString("subtasksJson").ifBlank { null },
                        startTime = obj.optString("startTime").ifBlank { null },
                        endTime = obj.optString("endTime").ifBlank { null },
                        rescheduleCount = obj.optInt("rescheduleCount", 0),
                        recurrenceRule = obj.optString("recurrenceRule").ifBlank { null },
                        reminderTimeMillis = obj.optLong("reminderTimeMillis").takeIf { it > 0 },
                        reminderMode = obj.optString("reminderMode", ReminderManager.MODE_NOTIFICATION),
                        isMockCall = obj.optString("reminderMode") == ReminderManager.MODE_CALL,
                        reminderRulesJson = obj.optString("reminderRulesJson").takeUnless { it.isBlank() || obj.isNull("reminderRulesJson") },
                        deletedAt = if (obj.has("deletedAt") && !obj.isNull("deletedAt")) obj.optLong("deletedAt") else null
                    )
                )
            }

            val notes = mutableListOf<Note>()
            for (i in 0 until noteArr.length()) {
                val obj = noteArr.getJSONObject(i)
                notes.add(
                    Note(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = obj.optString("title", ""),
                        content = obj.optString("content", ""),
                        projectId = obj.optString("projectId").ifBlank { null },
                        taskId = obj.optString("taskId").ifBlank { null },
                        taskIdsJson = obj.optString("taskIdsJson").ifBlank { null },
                        colorHex = obj.optString("colorHex").ifBlank { null },
                        typeName = obj.optString("typeName").ifBlank { null },
                        isPinned = obj.optBoolean("isPinned", false),
                        isEncrypted = obj.optBoolean("isEncrypted", false),
                        emoji = obj.optString("emoji").ifBlank { null },
                        createdTime = obj.optLong("createdTime", System.currentTimeMillis()),
                        lastEditedTime = obj.optLong("lastEditedTime", System.currentTimeMillis()),
                        deletedAt = if (obj.has("deletedAt") && !obj.isNull("deletedAt")) obj.optLong("deletedAt") else null
                    )
                )
            }

            val habits = mutableListOf<Habit>()
            for (i in 0 until habitArr.length()) {
                val obj = habitArr.getJSONObject(i)
                habits.add(
                    Habit(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = obj.getString("name"),
                        streak = obj.optInt("streak", 0),
                        maximumStreak = obj.optInt("maximumStreak", 0),
                        lastCompletionDate = obj.optString("lastCompletionDate").ifBlank { null }
                    )
                )
            }

            val milestones = mutableListOf<ProjectMilestone>()
            for (i in 0 until milestoneArr.length()) {
                val obj = milestoneArr.getJSONObject(i)
                milestones += ProjectMilestone(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    projectId = obj.getString("projectId"),
                    title = obj.optString("title"),
                    plannedAt = obj.optString("plannedAt").ifBlank { null },
                    completedAt = if (obj.has("completedAt") && !obj.isNull("completedAt")) obj.optLong("completedAt") else null,
                    linkedTaskIdsJson = obj.optString("linkedTaskIdsJson").ifBlank { null },
                    autoCompleted = obj.optBoolean("autoCompleted", false),
                    position = obj.optInt("position", i)
                )
            }
            val attachments = mutableListOf<ProjectAttachment>()
            for (i in 0 until attachmentArr.length()) {
                val obj = attachmentArr.getJSONObject(i)
                attachments += ProjectAttachment(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    projectId = obj.getString("projectId"),
                    kind = obj.optString("kind", "FILE"),
                    uriOrUrl = obj.optString("uriOrUrl"),
                    name = obj.optString("name"),
                    sizeBytes = if (obj.has("sizeBytes") && !obj.isNull("sizeBytes")) obj.optLong("sizeBytes") else null,
                    addedAt = obj.optLong("addedAt", System.currentTimeMillis())
                )
            }

            // Save to database
            projects.forEach { appDatabase.projectDao().insertProject(it) }
            milestones.forEach { appDatabase.projectMilestoneDao().insert(it) }
            attachments.forEach { appDatabase.projectAttachmentDao().insert(it) }
            appDatabase.withTransaction {
                val taskDao = appDatabase.taskDao()
                tasks.forEach { taskDao.insertTask(taskDao.normalizeIncomingPriority(it)) }
            }
            notes.forEach { appDatabase.noteDao().insertNote(it) }
            habits.forEach { appDatabase.habitDao().insertHabit(it) }
            projects.forEach { ReminderManager.syncProjectReminder(context, it) }
            val projectNames = projects.associate { it.id to it.name }
            tasks.filter { it.reminderRulesJson != null }.forEach {
                ReminderManager.syncTaskRules(context, it, projectNames[it.projectId])
            }

            "Successfully restored ${projects.size} projects, ${tasks.size} tasks, ${notes.size} notes, and ${habits.size} habits!"
        } catch (e: Exception) {
            Log.e("DataBackupManager", "Error restoring backup", e)
            throw IllegalArgumentException("Invalid backup data: ${e.localizedMessage}")
        }
    }

    // --- 3. CLEAN HUMAN-READABLE TEXT / MARKDOWN EXPORT ---
    suspend fun exportReadableText(): Pair<String, File?> = withContext(Dispatchers.IO) {
        val projects = appDatabase.projectDao().getAllProjectsDirect()
        val tasksWithRelated = appDatabase.taskDao().getAllTasksWithRelatedNamesDirect()
        val notesWithRelated = appDatabase.noteDao().getAllNotesWithRelatedNamesDirect()
        val habits = appDatabase.habitDao().getAllHabitsDirect()
        val dateStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())

        val sb = StringBuilder()
        sb.appendLine("=========================================")
        sb.appendLine("  ALIVETASKS - PERSONAL BACKUP EXPORT")
        sb.appendLine("  Export Date: $dateStr")
        sb.appendLine("=========================================\n")

        sb.appendLine("📁 PROJECTS (${projects.size})")
        sb.appendLine("-----------------------------------------")
        if (projects.isEmpty()) {
            sb.appendLine("No projects.")
        } else {
            projects.forEach { p ->
                sb.appendLine("• ${p.name}")
                if (!p.description.isNullOrBlank()) sb.appendLine("  Description: ${p.description}")
            }
        }
        sb.appendLine()

        sb.appendLine("✅ TODOS & TASKS (${tasksWithRelated.size})")
        sb.appendLine("-----------------------------------------")
        if (tasksWithRelated.isEmpty()) {
            sb.appendLine("No tasks.")
        } else {
            tasksWithRelated.forEach { item ->
                val check = if (item.task.status == "Done") "[X]" else "[ ]"
                val projInfo = if (item.projectName != null) " (Project: ${item.projectName})" else ""
                val prioInfo = " [${item.task.priority}]"
                val dateInfo = if (!item.task.dueStartDate.isNullOrBlank()) " Due: ${item.task.dueStartDate}" else ""
                sb.appendLine("$check ${item.task.taskName}$prioInfo$projInfo$dateInfo")
                if (!item.task.taskDescription.isNullOrBlank()) {
                    sb.appendLine("    Note: ${item.task.taskDescription}")
                }
                if (item.task.subtasks.isNotEmpty()) {
                    item.task.subtasks.forEach { st ->
                        val subCheck = if (st.isDone) "[x]" else "[ ]"
                        sb.appendLine("    $subCheck ${st.title}")
                    }
                }
            }
        }
        sb.appendLine()

        sb.appendLine("📝 NOTES (${notesWithRelated.size})")
        sb.appendLine("-----------------------------------------")
        if (notesWithRelated.isEmpty()) {
            sb.appendLine("No notes.")
        } else {
            notesWithRelated.forEach { n ->
                val pin = if (n.note.isPinned) "[PINNED] " else ""
                val proj = if (n.projectName != null) " (Project: ${n.projectName})" else ""
                val title = if (n.note.title.isBlank()) "Untitled Note" else n.note.title
                sb.appendLine("$pin$title$proj")
                sb.appendLine(n.note.content)
                sb.appendLine("-----------------------------------------")
            }
        }
        sb.appendLine()

        sb.appendLine("🔥 DAILY HABITS (${habits.size})")
        sb.appendLine("-----------------------------------------")
        if (habits.isEmpty()) {
            sb.appendLine("No habits.")
        } else {
            habits.forEach { h ->
                sb.appendLine("• ${h.name} — Current Streak: ${h.streak} days (All-Time Best: ${h.maximumStreak})")
            }
        }

        val text = sb.toString()
        val file = saveStringToDownloads("AliveTasks_Export_${System.currentTimeMillis()}.txt", text)
        Pair(text, file)
    }

    // --- 4. EXCEL / CSV EXPORT ---
    suspend fun exportTasksCsv(): Pair<String, File?> = withContext(Dispatchers.IO) {
        val tasksWithRelated = appDatabase.taskDao().getAllTasksWithRelatedNamesDirect()
        val sb = StringBuilder()
        sb.appendLine("Task Name,Status,Priority,Project,Due Date,Description")

        tasksWithRelated.forEach { item ->
            val name = escapeCsv(item.task.taskName)
            val status = escapeCsv(item.task.status)
            val priority = escapeCsv(item.task.priority)
            val project = escapeCsv(item.projectName ?: "")
            val due = escapeCsv(item.task.dueStartDate ?: "")
            val desc = escapeCsv(item.task.taskDescription ?: "")
            sb.appendLine("$name,$status,$priority,$project,$due,$desc")
        }

        val csv = sb.toString()
        val file = saveStringToDownloads("AliveTasks_Tasks_${System.currentTimeMillis()}.csv", csv)
        Pair(csv, file)
    }

    private fun escapeCsv(str: String): String {
        return if (str.contains(",") || str.contains("\"") || str.contains("\n")) {
            "\"${str.replace("\"", "\"\"")}\""
        } else {
            str
        }
    }

    private fun saveStringToDownloads(fileName: String, content: String): File? {
        return try {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            val file = File(dir, fileName)
            FileOutputStream(file).use { fos ->
                fos.write(content.toByteArray(Charsets.UTF_8))
            }
            file
        } catch (e: Exception) {
            Log.e("DataBackupManager", "Error saving file $fileName", e)
            null
        }
    }

    private fun saveBytesToDownloads(fileName: String, bytes: ByteArray): File? {
        return try {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { fos ->
                fos.write(bytes)
            }
            file
        } catch (e: Exception) {
            Log.e("DataBackupManager", "Error saving binary file $fileName", e)
            null
        }
    }

    // --- 5. ZERO-KNOWLEDGE ENCRYPTED VAULT (.alivevault) ---
    suspend fun exportEncryptedVault(passphrase: String): Pair<File?, String> = withContext(Dispatchers.IO) {
        val (jsonString, _) = exportBackupJson()
        val encryptedBytes = com.example.alivetasks.data.crypto.VaultCryptoManager.encryptVaultPayload(jsonString, passphrase)
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "AliveTasks_Vault_$timeStamp.alivevault"
        val file = saveBytesToDownloads(fileName, encryptedBytes)
        Pair(file, fileName)
    }

    suspend fun restoreFromEncryptedVault(vaultBytes: ByteArray, passphrase: String): String = withContext(Dispatchers.IO) {
        val decryptedJson = com.example.alivetasks.data.crypto.VaultCryptoManager.decryptVaultPayload(vaultBytes, passphrase)
        restoreFromJson(decryptedJson)
    }

    fun shareVaultFile(file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "AliveTasks Encrypted Vault: ${file.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(Intent.createChooser(intent, "Save / Upload Cloud Vault via").apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            })
        } catch (e: Exception) {
            Log.e("DataBackupManager", "Error sharing vault file", e)
        }
    }

    fun shareText(title: String, content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(Intent.createChooser(intent, "Share Export via").apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        })
    }
}
