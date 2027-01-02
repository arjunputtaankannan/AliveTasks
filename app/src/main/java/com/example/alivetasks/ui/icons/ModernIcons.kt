package com.example.alivetasks.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Super-clean, rounded outline icons matching modern iOS / Dribbble design aesthetics
 * (stroke width ~1.9dp - 2.2dp, smooth rounded caps & joins, friendly organic curves).
 */
object ModernIcons {
    private fun controlIcon(name: String, outline: String = "", silhouette: String = "", strokeWidth: Float = 1.9f): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            if (silhouette.isNotEmpty()) addPath(
                pathData = PathParser().parsePathString(silhouette).toNodes(),
                pathFillType = PathFillType.EvenOdd, fill = SolidColor(Color.Black)
            )
            if (outline.isNotEmpty()) addPath(
                pathData = PathParser().parsePathString(outline).toNodes(),
                stroke = SolidColor(Color.Black), strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
            )
        }.build()

    val Filter by lazy { controlIcon("Filter", "M4 6 H20 M7 12 H17 M10 18 H14") }
    val GridView by lazy { controlIcon("GridView",
        "M4 4 H10 V10 H4 Z M14 4 H20 V10 H14 Z M4 14 H10 V20 H4 Z M14 14 H20 V20 H14 Z") }
    val ListView by lazy { controlIcon("ListView",
        "M4 6 H4.1 M4 12 H4.1 M4 18 H4.1 M8 6 H20 M8 12 H20 M8 18 H20") }
    val Preview by lazy { controlIcon("Preview", "M2 12 Q7 5 12 5 Q17 5 22 12 Q17 19 12 19 Q7 19 2 12 Z M12 9 A3 3 0 1 0 12 15 A3 3 0 1 0 12 9") }
    val HidePreview by lazy { controlIcon("HidePreview",
        "M3 3 L21 21 M10 5.4 Q11 5 12 5 Q17 5 22 12 Q20.6 14 19 15.5 M16.4 17.6 Q14 19 12 19 Q7 19 2 12 Q4 9.3 6 7.6 M10 10 A3 3 0 0 0 14 14") }
    val FileExport by lazy { controlIcon("FileExport",
        "M13 21 H6 Q4 21 4 19 V5 Q4 3 6 3 H13 L18 8 V10 M13 3 V8 H18 M11 15 H22 M18 11 L22 15 L18 19") }
    val EncryptedBackup by lazy { controlIcon("EncryptedBackup",
        "M12 3 L20 6 V11 Q20 17 12 21 Q4 17 4 11 V6 Z M9 11 H15 V16 H9 Z M10 11 V9 A2 2 0 0 1 14 9 V11") }
    val BackupImport by lazy { controlIcon("BackupImport",
        "M12 3 V14 M8 10 L12 14 L16 10 M4 14 V19 Q4 21 6 21 H18 Q20 21 20 19 V14") }
    val Autofill by lazy { controlIcon("Autofill",
        "M5 7 H19 Q21 7 21 9 V16 Q21 18 19 18 H5 Q3 18 3 16 V9 Q3 7 5 7 Z M7 11 H7.1 M12 11 H12.1 M17 11 H17.1 M8 15 H16") }
    val LogOut by lazy { controlIcon("LogOut",
        "M13 4 H6 Q4 4 4 6 V18 Q4 20 6 20 H13 M10 12 H22 M18 8 L22 12 L18 16") }
    val MilestonePin by lazy { controlIcon("MilestonePin",
        "M20 10 C20 15.5 12 22 12 22 C12 22 4 15.5 4 10 A8 8 0 1 1 20 10 Z " +
            "M15 10 A3 3 0 1 1 9 10 A3 3 0 1 1 15 10 Z") }
    val NoteTemplate by lazy { controlIcon("NoteTemplate",
        "M8 3 H17 Q21 3 21 7 V17 M5 7 H14 Q17 7 17 10 V18 Q17 21 14 21 H5 Q3 21 3 19 V9 Q3 7 5 7 Z M7 12 H13 M7 16 H11") }
    val NoteTemplateFilled by lazy { controlIcon("NoteTemplateFilled",
        outline = "M8 3 H17 Q21 3 21 7 V17",
        silhouette = "M5 7 H14 Q17 7 17 10 V18 Q17 21 14 21 H5 Q3 21 3 19 V9 Q3 7 5 7 Z M6 11 H14 V13 H6 Z M6 15 H12 V17 H6 Z") }
    val Project by lazy { controlIcon("Project",
        "M2 7.1 Q2 5 4.5 5 H9.5 L12 7.1 H19.5 Q22 7.1 22 9.3 V17.9 Q22 20 19.5 20 H4.5 Q2 20 2 17.9 Z M12 11.4 H17 M12 15.7 H17 M7 11.4 H7.1 M7 15.7 H7.1") }
    val ProjectTemplate get() = RoundedFolder
    val ProjectFilled by lazy { controlIcon("ProjectFilled", silhouette =
        "M2 7.1 Q2 5 4.5 5 H9.5 L12 7.1 H19.5 Q22 7.1 22 9.3 V17.9 Q22 20 19.5 20 H4.5 Q2 20 2 17.9 Z M5.75 10.4 H8.25 V12.5 H5.75 Z M10.75 10.4 H18.25 V12.5 H10.75 Z M5.75 14.6 H8.25 V16.8 H5.75 Z M10.75 14.6 H18.25 V16.8 H10.75 Z") }
    val Description by lazy {
        controlIcon("Description", "M4 5 H20 M4 10 H17 M4 15 H20 M4 20 H12")
    }
    val EmojiPicker by lazy { controlIcon("EmojiPicker",
        "M12 21 A9 9 0 1 0 12 3 A9 9 0 1 0 12 21 Z M8 10 H8.1 M16 10 H16.1 M8 14 Q12 18 16 14") }
    val AllPairs by lazy { controlIcon("AllPairs",
        "M7 4 H17 Q21 4 21 8 V15 M6 7 H15 Q18 7 18 10 V17 Q18 20 15 20 H6 Q3 20 3 17 V10 Q3 7 6 7 Z M7 12 H8 M11 12 H14 M7 16 H8 M11 16 H14") }
    val AllPairsFilled by lazy { controlIcon("AllPairsFilled", "M7 4 H17 Q21 4 21 8 V15",
        "M6 7 H15 Q18 7 18 10 V17 Q18 20 15 20 H6 Q3 20 3 17 V10 Q3 7 6 7 Z M6 11 V13 H8 V11 Z M10 11 V13 H15 V11 Z M6 15 V17 H8 V15 Z M10 15 V17 H15 V15 Z") }
    val Sort by lazy { controlIcon("Sort", "M7 4 V19 M4 16 L7 19 L10 16 M13 5 H20 M13 10 H18 M13 15 H16") }
    val Alphabetical by lazy { controlIcon("Alphabetical", "M3 15 L7 5 L11 15 M5 11 H9 M13 9 H20 L13 19 H20") }
    val Tune by lazy { controlIcon("Tune", "M4 6 H8 M12 6 H20 M4 12 H14 M18 12 H20 M4 18 H7 M11 18 H20 M10 4 V8 M16 10 V14 M9 16 V20") }
    val Layers by lazy { controlIcon("Layers", "M3 10 L12 4 L21 10 L12 16 Z M4 15 L12 20 L20 15") }
    val Flag by lazy { controlIcon("Flag", "M6 21 V4 C10 1 14 8 20 4 V13 C14 17 10 10 6 13") }
    val CircledClose by lazy { controlIcon("CircledClose",
        "M12 21 A9 9 0 1 0 12 3 A9 9 0 1 0 12 21 Z M9 9 L15 15 M15 9 L9 15", strokeWidth = 1.6f) }
    val ArrowOutward by lazy { controlIcon("ArrowOutward", "M5 19 L19 5 M8 5 H19 V16") }
    val Palette by lazy { controlIcon("Palette", "M12 3 C7 3 3 7 3 12 C3 17 7 21 12 21 H14 C16 21 17 19 16 17 C15 15 16 14 18 14 H19 C20 14 21 13 21 12 C21 7 17 3 12 3 Z M7 11 H7.5 M10 7 H10.5 M15 7 H15.5 M18 10 H18.5") }
    val Link by lazy { controlIcon("Link",
        "M9 14 L15 8 M8 16 L6 18 A3.5 3.5 0 0 1 1 13 L6 8 A3.5 3.5 0 0 1 11 8 M16 8 L18 6 A3.5 3.5 0 0 1 23 11 L18 16 A3.5 3.5 0 0 1 13 16") }
    val Image by lazy { controlIcon("Image",
        "M5 4 H19 Q21 4 21 6 V18 Q21 20 19 20 H5 Q3 20 3 18 V6 Q3 4 5 4 Z M3 16 L8 11 L13 16 L16 13 L21 18 M15 8 H15.1") }
    val Profile by lazy { controlIcon("Profile",
        "M12 4 A4 4 0 1 0 12 12 A4 4 0 1 0 12 4 Z M4 20 V19 Q4 15 9 15 H15 Q20 15 20 19 V20") }
    val ProfileFilled by lazy { controlIcon("ProfileFilled", silhouette =
        "M12 3.5 A4.5 4.5 0 1 0 12 12.5 A4.5 4.5 0 1 0 12 3.5 Z M3.5 20 V19 Q3.5 14.5 9 14.5 H15 Q20.5 14.5 20.5 19 V20 Q20.5 21 19.5 21 H4.5 Q3.5 21 3.5 20 Z") }
    val ProfileQr by lazy { controlIcon("ProfileQr",
        outline = "M3 8 V5 Q3 3 5 3 H8 M16 3 H19 Q21 3 21 5 V8 M21 16 V19 Q21 21 19 21 H16 M8 21 H5 Q3 21 3 19 V16",
        silhouette = "M7 7 H11 V11 H7 Z M13 7 H17 V11 H13 Z M7 13 H11 V17 H7 Z M13 13 H16 V16 H13 Z M16 16 H18 V18 H16 Z") }
    val ProfileEmail by lazy { controlIcon("ProfileEmail",
        "M5 5 H19 Q21 5 21 7 V17 Q21 19 19 19 H5 Q3 19 3 17 V7 Q3 5 5 5 Z M4 7 L12 13 L20 7") }
    val Coffee by lazy { controlIcon("Coffee",
        "M4 8 H16 V12 A6 6 0 0 1 4 12 Z M16 9 H18 A2.5 2.5 0 0 1 18 14 H16 M3 21 H19 M7 3 V5 M11 3 V5") }
    val ProfileBloodGroup by lazy { controlIcon("ProfileBloodGroup",
        "M12 3 Q18 10 18 14 A6 6 0 0 1 6 14 Q6 10 12 3 Z M9 14 Q9 17 12 17") }
    val ProfileEmergency by lazy { controlIcon("ProfileEmergency",
        "M12 4 V20 M5 8 L19 16 M5 16 L19 8") }
    val Instagram by lazy { controlIcon("Instagram",
        "M8 3 H16 Q21 3 21 8 V16 Q21 21 16 21 H8 Q3 21 3 16 V8 Q3 3 8 3 Z M12 8 A4 4 0 1 0 12 16 A4 4 0 1 0 12 8 M17 7 H17.1") }
    val LinkedIn by lazy { controlIcon("LinkedIn",
        "M6 3 H18 Q21 3 21 6 V18 Q21 21 18 21 H6 Q3 21 3 18 V6 Q3 3 6 3 Z M8 11 V17 M8 7.5 H8.1 M12 17 V11 M12 13 Q12 11 14.5 11 Q17 11 17 14 V17") }
    val Telegram by lazy { controlIcon("Telegram",
        "M3 11 L21 4 L17 20 L12 15 L9 18 L8 13 Z M8 13 L17 8 L12 15") }
    val YouTube by lazy { controlIcon("YouTube",
        "M6 5 H18 Q21 5 21 9 V15 Q21 19 18 19 H6 Q3 19 3 15 V9 Q3 5 6 5 Z M10 9 L15 12 L10 15 Z") }
    val Facebook by lazy { controlIcon("Facebook",
        "M6 3 H18 Q21 3 21 6 V18 Q21 21 18 21 H6 Q3 21 3 18 V6 Q3 3 6 3 Z M13 21 V10 Q13 7 16 7 H17 M10 13 H17") }
    val WhatsApp by lazy { controlIcon("WhatsApp",
        "M5 17 L3 21 L8 20 Q10 21 12 21 A9 9 0 1 0 3 12 Q3 15 5 17 Z M9 8 Q8 8 8 10 Q10 15 15 16 Q17 16 17 14 L14 13 L13 14 Q11 13 10 11 L11 10 Z") }
    val AlarmClock by lazy { controlIcon("AlarmClock",
        "M12 5 A7 7 0 1 0 12 19 A7 7 0 1 0 12 5 M12 8 V12 L15 14 M3 6 L6 3 M18 3 L21 6 M7 18 L5 21 M17 18 L19 21") }
    val PhoneAnswerFilled by lazy { controlIcon("PhoneAnswerFilled", silhouette =
        "M5 3 H8 Q9 3 9.3 4 L10.4 7.1 Q10.7 8 9.9 8.6 L8.2 10 A13 13 0 0 0 14 15.8 L15.4 14.1 Q16 13.3 16.9 13.6 L20 14.7 Q21 15 21 16 V19 Q21 21 19 21 C10.6 20.6 3.4 13.4 3 5 Q3 3 5 3 Z") }
    val Microphone by lazy { controlIcon("Microphone",
        "M9 6 A3 3 0 0 1 15 6 V12 A3 3 0 0 1 9 12 Z M6 11 V12 A6 6 0 0 0 18 12 V11 M12 18 V22 M9 22 H15") }
    val PhoneDown by lazy { controlIcon("PhoneDown", silhouette =
        "M3 13 Q3 8 12 8 Q21 8 21 13 V15 Q21 16 20 16 H17 Q16 16 16 15 V12 Q12 10 8 12 V15 Q8 16 7 16 H4 Q3 16 3 15 Z") }
    val ArrowUp by lazy { controlIcon("ArrowUp", "M12 20 V4 M6 10 L12 4 L18 10") }
    val ArrowDown by lazy { controlIcon("ArrowDown", "M12 4 V20 M6 14 L12 20 L18 14") }
    val ChevronDown by lazy { controlIcon("ChevronDown", "M6 9 L12 15 L18 9") }
    val ChevronUp by lazy { controlIcon("ChevronUp", "M6 15 L12 9 L18 15") }
    val CompactMore by lazy { controlIcon("CompactMore", silhouette =
        "M6.4 10.65 A1.35 1.35 0 1 0 6.4 13.35 A1.35 1.35 0 1 0 6.4 10.65 Z " +
            "M12 10.65 A1.35 1.35 0 1 0 12 13.35 A1.35 1.35 0 1 0 12 10.65 Z " +
            "M17.6 10.65 A1.35 1.35 0 1 0 17.6 13.35 A1.35 1.35 0 1 0 17.6 10.65 Z") }
    val Collapse by lazy { controlIcon("Collapse", "M7 4 L12 9 L17 4 M7 20 L12 15 L17 20") }
    val SaveView by lazy { controlIcon("SaveView", "M6 3 H17 Q19 3 19 5 V21 L12 17 L5 21 V5 Q5 3 6 3 Z M9 9 H15 M12 6 V12") }
    val Save by lazy { controlIcon("Save",
        "M6 3 H16 Q17 3 17.7 3.7 L20.3 6.3 Q21 7 21 8 V18 Q21 21 18 21 H6 Q3 21 3 18 V6 Q3 3 6 3 Z " +
            "M8 3 V7.5 Q8 9 9.5 9 H14.5 Q16 9 16 7.5 V3 " +
            "M7.5 21 V15 Q7.5 13 9.5 13 H14.5 Q16.5 13 16.5 15 V21") }
    val SubtaskAdd by lazy { controlIcon("SubtaskAdd", "M4 6 H13 M4 11 H13 M4 16 H10 M17 13 V21 M13 17 H21") }
    val FocusPlay by lazy { controlIcon("FocusPlay", "M7 5 Q6 4.5 6 6 V18 Q6 19.5 7 19 L18 13 Q20 12 18 11 Z") }
    val FocusPause by lazy { controlIcon("FocusPause", "M9 5 V19 M15 5 V19") }
    val FocusStop by lazy { controlIcon("FocusStop", "M7 5 H17 Q19 5 19 7 V17 Q19 19 17 19 H7 Q5 19 5 17 V7 Q5 5 7 5 Z") }
    val LoadView by lazy { controlIcon("LoadView", "M3 10 V6 Q3 4 5 4 H9 L12 7 H19 Q21 7 21 9 V17 Q21 20 18 20 H6 Q3 20 3 17 V14 M8 13 H15 M12 10 L15 13 L12 16") }
    val More by lazy { controlIcon("More", silhouette = "M6 10.5 A1.5 1.5 0 1 0 6 13.5 A1.5 1.5 0 1 0 6 10.5 M12 10.5 A1.5 1.5 0 1 0 12 13.5 A1.5 1.5 0 1 0 12 10.5 M18 10.5 A1.5 1.5 0 1 0 18 13.5 A1.5 1.5 0 1 0 18 10.5") }
    val OpenStatus by lazy { controlIcon("OpenStatus", "M12 3 A9 9 0 1 0 12 21 A9 9 0 1 0 12 3") }
    val OpenStatusFilled by lazy { controlIcon("OpenStatusFilled", "M12 3 A9 9 0 1 0 12 21 A9 9 0 1 0 12 3",
        "M12 7 A5 5 0 1 0 12 17 A5 5 0 1 0 12 7") }
    val DoneStatus by lazy { controlIcon("DoneStatus", "M12 3 A9 9 0 1 0 12 21 A9 9 0 1 0 12 3 M8 12 L11 15 L16 9") }
    val PauseFilled by lazy { controlIcon("PauseFilled", silhouette =
        "M8 5 Q6 5 6 7 V17 Q6 19 8 19 Q10 19 10 17 V7 Q10 5 8 5 Z M16 5 Q14 5 14 7 V17 Q14 19 16 19 Q18 19 18 17 V7 Q18 5 16 5 Z") }
    val ActiveStatus by lazy { controlIcon("ActiveStatus", "M12 3 A9 9 0 1 0 12 21 A9 9 0 1 0 12 3 M10 8 L16 12 L10 16 Z") }
    val ActiveStatusFilled by lazy { controlIcon("ActiveStatusFilled", silhouette =
        "M12 2 A10 10 0 1 0 12 22 A10 10 0 1 0 12 2 Z M9 7 V17 L17 12 Z") }
    val Archive by lazy { controlIcon("Archive", "M4 9 V19 Q4 21 6 21 H18 Q20 21 20 19 V9 M9 13 H15 M3 5 Q3 4 4 4 H20 Q21 4 21 5 V8 Q21 9 20 9 H4 Q3 9 3 8 Z") }
    val ArchiveFilled by lazy { controlIcon("ArchiveFilled", "M4 4 H20 Q21 4 21 5 V7 H3 V5 Q3 4 4 4 Z",
        "M4 9 H20 V19 Q20 21 18 21 H6 Q4 21 4 19 Z M9 13 V15 H15 V13 Z") }
    val Inbox by lazy { controlIcon("Inbox", "M3 13 L6 5 Q6.5 4 8 4 H16 Q17.5 4 18 5 L21 13 V18 Q21 20 19 20 H5 Q3 20 3 18 Z M3 13 H8 L10 16 H14 L16 13 H21") }
    val InboxFilled by lazy { controlIcon("InboxFilled", silhouette =
        "M3 13 L6 5 Q6.5 4 8 4 H16 Q17.5 4 18 5 L21 13 V18 Q21 20 19 20 H5 Q3 20 3 18 Z M6 12 H9 L11 15 H13 L15 12 H18 L16 6 H8 Z") }
    private const val StarPath = "M12 3 L14.8 8.7 L21 9.6 L16.5 14 L17.6 20.5 L12 17.4 L6.4 20.5 L7.5 14 L3 9.6 L9.2 8.7 Z"
    val Favorite by lazy { controlIcon("Favorite", StarPath) }
    val FavoriteFilled by lazy { controlIcon("FavoriteFilled", outline = StarPath, silhouette = StarPath) }
    val CalendarFilled by lazy { controlIcon("CalendarFilled", "M8 3 V6 M16 3 V6",
        "M3 7 Q3 5 5 5 H19 Q21 5 21 7 V19 Q21 21 19 21 H5 Q3 21 3 19 Z M6 10 V12 H18 V10 Z M7 15 V17 H10 V15 Z") }
    val TasksFilled by lazy { controlIcon("TasksFilled", silhouette =
        "M5 3 H19 Q21 3 21 5 V19 Q21 21 19 21 H5 Q3 21 3 19 V5 Q3 3 5 3 Z M6 10 L9 13 L14 8 L12.6 6.6 L9 10.2 L7.4 8.6 Z M6 16 V18 H17 V16 Z") }
    val FolderFilled by lazy { controlIcon("FolderFilled", silhouette =
        "M3 7 Q3 5 5 5 H9 L12 8 H19 Q21 8 21 10 V18 Q21 20 19 20 H5 Q3 20 3 18 Z") }
    val NoteFilled by lazy { controlIcon("NoteFilled", silhouette =
        "M5 3 H15 L20 8 V19 Q20 21 18 21 H5 Q3 21 3 19 V5 Q3 3 5 3 Z M14 5 V9 H18 Z M7 12 V14 H16 V12 Z M7 16 V18 H13 V16 Z") }
    val ClockFilled by lazy { controlIcon("ClockFilled", silhouette =
        "M12 2 A10 10 0 1 0 12 22 A10 10 0 1 0 12 2 Z M11 6 V13 L16 16 L17 14 L13 12 V6 Z") }
    val Globe by lazy { controlIcon("Globe", "M12 3 A9 9 0 1 0 12 21 A9 9 0 1 0 12 3 M3 12 H21 M12 3 C7 7 7 17 12 21 C17 17 17 7 12 3") }
    val Smile by lazy { controlIcon("Smile", "M12 3 A9 9 0 1 0 12 21 A9 9 0 1 0 12 3 M8 10 H8.1 M16 10 H16.1 M8 14 Q12 18 16 14") }

    /**
     * Modern Rounded Pentagon Home (exact match to icon #1 in reference photo!)
     */
    val RoundedHome: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Smooth pitched roof with rounded peak and base
                moveTo(12f, 3.2f)
                curveTo(12.6f, 3.2f, 13.2f, 3.5f, 13.6f, 3.9f)
                lineTo(20.4f, 10.3f)
                curveTo(20.8f, 10.7f, 21f, 11.3f, 21f, 12f)
                lineTo(21f, 18.2f)
                curveTo(21f, 19.8f, 19.8f, 21f, 18.2f, 21f)
                lineTo(5.8f, 21f)
                curveTo(4.2f, 21f, 3f, 19.8f, 3f, 18.2f)
                lineTo(3f, 12f)
                curveTo(3f, 11.3f, 3.2f, 10.7f, 3.6f, 10.3f)
                lineTo(10.4f, 3.9f)
                curveTo(10.8f, 3.5f, 11.4f, 3.2f, 12f, 3.2f)
                close()
            }
        }.build()
    }

    /**
     * Rounded Checklist / Tasks Icon with Checkmark
     */
    val RoundedTasks: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedTasks",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Rounded check badge / card
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 3.5f)
                lineTo(15.5f, 3.5f)
                curveTo(18.5f, 3.5f, 20.5f, 5.5f, 20.5f, 8.5f)
                lineTo(20.5f, 15.5f)
                curveTo(20.5f, 18.5f, 18.5f, 20.5f, 15.5f, 20.5f)
                lineTo(8.5f, 20.5f)
                curveTo(5.5f, 20.5f, 3.5f, 18.5f, 3.5f, 15.5f)
                lineTo(3.5f, 8.5f)
                curveTo(3.5f, 5.5f, 5.5f, 3.5f, 8.5f, 3.5f)
                close()
            }
            // Checkmark inside
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.2f, 12.2f)
                lineTo(10.8f, 14.8f)
                lineTo(15.8f, 9.2f)
            }
        }.build()
    }

    /**
     * Rounded Chat/Message Bubble with interior lines (matches icon #2 in reference photo!)
     */
    val RoundedChat: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedChat",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 4f)
                lineTo(16.5f, 4f)
                curveTo(19.2f, 4f, 21f, 5.8f, 21f, 8.5f)
                lineTo(21f, 14f)
                curveTo(21f, 16.8f, 19.2f, 18.5f, 16.5f, 18.5f)
                lineTo(8.2f, 18.5f)
                curveTo(7.8f, 18.5f, 7.4f, 18.7f, 7.1f, 19.0f)
                lineTo(4.4f, 21.3f)
                curveTo(3.9f, 21.7f, 3.2f, 21.3f, 3.2f, 20.6f)
                lineTo(3.2f, 8.5f)
                curveTo(3.2f, 5.8f, 5.0f, 4f, 7.5f, 4f)
                close()
            }
            // 2 text lines inside bubble
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(7.8f, 10f); lineTo(16.2f, 10f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(7.8f, 13.8f); lineTo(13.2f, 13.8f)
            }
        }.build()
    }

    /**
     * Rounded Calendar Date Badge (matches the active "Tours" button in reference photo!)
     */
    val RoundedCalendar: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedCalendar",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Calendar Body
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 4.5f)
                lineTo(16f, 4.5f)
                curveTo(18.8f, 4.5f, 20.5f, 6.2f, 20.5f, 9f)
                lineTo(20.5f, 16f)
                curveTo(20.5f, 18.8f, 18.8f, 20.5f, 16f, 20.5f)
                lineTo(8f, 20.5f)
                curveTo(5.2f, 20.5f, 3.5f, 18.8f, 3.5f, 16f)
                lineTo(3.5f, 9f)
                curveTo(3.5f, 6.2f, 5.2f, 4.5f, 8f, 4.5f)
                close()
            }
            // Binder loops on top
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(8f, 2.5f); lineTo(8f, 5.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(16f, 2.5f); lineTo(16f, 5.5f)
            }
            // Header divider line
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 9.8f); lineTo(20f, 9.8f)
            }
            // Mini schedule dots
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(8f, 13.5f); lineTo(8.1f, 13.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 13.5f); lineTo(12.1f, 13.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(16f, 13.5f); lineTo(16.1f, 13.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(8f, 17f); lineTo(8.1f, 17f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 17f); lineTo(12.1f, 17f)
            }
        }.build()
    }

    /**
     * Rounded Folder / Projects Hub
     */
    val RoundedFolder: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedFolder",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 20f)
                curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f)
                lineTo(2f, 7f)
                curveTo(2f, 5.9f, 2.9f, 5f, 4f, 5f)
                lineTo(8.6f, 5f)
                curveTo(9.4f, 5f, 10.1f, 5.4f, 10.6f, 6.1f)
                lineTo(11.8f, 7.9f)
                curveTo(12.3f, 8.6f, 13f, 9f, 13.8f, 9f)
                lineTo(20f, 9f)
                curveTo(21.1f, 9f, 22f, 9.9f, 22f, 11f)
                lineTo(22f, 18f)
                curveTo(22f, 19.1f, 21.1f, 20f, 20f, 20f)
                close()
            }
        }.build()
    }

    /**
     * Rounded Note / Document with folded top corner
     */
    val RoundedNote: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedNote",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 3.5f)
                lineTo(6.5f, 3.5f)
                curveTo(4.8f, 3.5f, 3.5f, 4.8f, 3.5f, 6.5f)
                lineTo(3.5f, 17.5f)
                curveTo(3.5f, 19.2f, 4.8f, 20.5f, 6.5f, 20.5f)
                lineTo(17.5f, 20.5f)
                curveTo(19.2f, 20.5f, 20.5f, 19.2f, 20.5f, 17.5f)
                lineTo(20.5f, 10f)
                lineTo(14f, 3.5f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 3.5f)
                lineTo(14f, 8.2f)
                curveTo(14f, 9.2f, 14.8f, 10f, 15.8f, 10f)
                lineTo(20.5f, 10f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(7.8f, 14f); lineTo(16.2f, 14f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(7.8f, 17.2f); lineTo(13f, 17.2f)
            }
        }.build()
    }

    /** Rounded key for Alive Secrets pairs. */
    val RoundedPair: ImageVector by lazy {
        ImageVector.Builder("RoundedPair", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12.2f, 11.8f)
                curveTo(11.3f, 13f, 9.9f, 13.7f, 8.4f, 13.7f)
                curveTo(5.7f, 13.7f, 3.5f, 11.5f, 3.5f, 8.8f)
                curveTo(3.5f, 6.1f, 5.7f, 4f, 8.4f, 4f)
                curveTo(11.1f, 4f, 13.3f, 6.1f, 13.3f, 8.8f)
                curveTo(13.3f, 9.8f, 12.9f, 10.9f, 12.2f, 11.8f)
                lineTo(20f, 19.6f)
                lineTo(17.2f, 19.6f)
                lineTo(17.2f, 17f)
                lineTo(14.6f, 17f)
                lineTo(14.6f, 14.4f)
            }
        }.build()
    }

    /** Rounded folder with a plus for creating a secrets group. */
    val RoundedGroup: ImageVector by lazy {
        ImageVector.Builder("RoundedGroup", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 7f)
                curveTo(3f, 5.9f, 3.9f, 5f, 5f, 5f)
                lineTo(9f, 5f)
                lineTo(11f, 7f)
                lineTo(19f, 7f)
                curveTo(20.1f, 7f, 21f, 7.9f, 21f, 9f)
                lineTo(21f, 17f)
                curveTo(21f, 18.1f, 20.1f, 19f, 19f, 19f)
                lineTo(5f, 19f)
                curveTo(3.9f, 19f, 3f, 18.1f, 3f, 17f)
                close()
                moveTo(9.5f, 13f)
                lineTo(14.5f, 13f)
                moveTo(12f, 10.5f)
                lineTo(12f, 15.5f)
            }
        }.build()
    }

    /** Rounded open book, drawn with the same quiet outlined weight as the app icons. */
    val RoundedBook: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedBook",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 6.8f)
                curveTo(9.8f, 4.9f, 6.7f, 4.5f, 3.8f, 5.5f)
                curveTo(3.3f, 5.7f, 3f, 6.2f, 3f, 6.7f)
                lineTo(3f, 18.1f)
                curveTo(3f, 18.9f, 3.8f, 19.5f, 4.6f, 19.2f)
                curveTo(7.2f, 18.3f, 10f, 18.7f, 12f, 20.5f)
                curveTo(14f, 18.7f, 16.8f, 18.3f, 19.4f, 19.2f)
                curveTo(20.2f, 19.5f, 21f, 18.9f, 21f, 18.1f)
                lineTo(21f, 6.7f)
                curveTo(21f, 6.2f, 20.7f, 5.7f, 20.2f, 5.5f)
                curveTo(17.3f, 4.5f, 14.2f, 4.9f, 12f, 6.8f)
                close()
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 6.8f)
                lineTo(12f, 20.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 9f); curveTo(7.7f, 8.7f, 9.2f, 9f, 10.3f, 9.7f)
                moveTo(6f, 12f); curveTo(7.7f, 11.7f, 9.2f, 12f, 10.3f, 12.7f)
                moveTo(14f, 9.7f); curveTo(15.3f, 9f, 16.7f, 8.7f, 18f, 9f)
                moveTo(14f, 12.7f); curveTo(15.3f, 12f, 16.7f, 11.7f, 18f, 12f)
            }
        }.build()
    }

    /** Pair of expressive opening quotation marks, matched to the rounded task icons. */
    val RoundedQuote: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedQuote",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.5f, 7f)
                curveTo(6.4f, 8.6f, 5f, 10.7f, 5f, 13.4f)
                lineTo(5f, 15.5f)
                curveTo(5f, 16.5f, 5.5f, 17f, 6.5f, 17f)
                lineTo(8.5f, 17f)
                curveTo(9.5f, 17f, 10f, 16.5f, 10f, 15.5f)
                lineTo(10f, 13.5f)
                curveTo(10f, 12.5f, 9.5f, 12f, 8.5f, 12f)
                lineTo(5.2f, 12f)
                moveTo(18.5f, 7f)
                curveTo(15.4f, 8.6f, 14f, 10.7f, 14f, 13.4f)
                lineTo(14f, 15.5f)
                curveTo(14f, 16.5f, 14.5f, 17f, 15.5f, 17f)
                lineTo(17.5f, 17f)
                curveTo(18.5f, 17f, 19f, 16.5f, 19f, 15.5f)
                lineTo(19f, 13.5f)
                curveTo(19f, 12.5f, 18.5f, 12f, 17.5f, 12f)
                lineTo(14.2f, 12f)
            }
        }.build()
    }

    /**
     * Modern 3 Horizontal Lines (Hamburger/More menu - matches icon #5 in reference photo!)
     */
    val RoundedMenu: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedMenu",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4.5f, 7f); lineTo(19.5f, 7f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4.5f, 12f); lineTo(19.5f, 12f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4.5f, 17f); lineTo(19.5f, 17f)
            }
        }.build()
    }

    /**
     * Rounded Action Plus (+) for the floating Quick Add FAB
     */
    val RoundedPlus: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedPlus",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5.5f); lineTo(12f, 18.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                moveTo(5.5f, 12f); lineTo(18.5f, 12f)
            }
        }.build()
    }

    /**
     * Modern 4-Point Sparkle / AI Star (smart universal creation symbol)
     */
    val Sparkle: ImageVector by lazy {
        ImageVector.Builder(
            name = "Sparkle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                curveTo(12f, 8.2f, 15.8f, 12f, 20.8f, 12f)
                curveTo(15.8f, 12f, 12f, 15.8f, 12f, 20.8f)
                curveTo(12f, 15.8f, 8.2f, 12f, 3.2f, 12f)
                curveTo(8.2f, 12f, 12f, 8.2f, 12f, 3.2f)
                close()
            }
        }.build()
    }

    /** Two-star sparkle mark used by the shared bottom dock assistant button. */
    val Sparkles: ImageVector by lazy {
        ImageVector.Builder(
            name = "Sparkles",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 3.5f)
                curveTo(10.2f, 8.4f, 11.6f, 9.8f, 16.5f, 10.5f)
                curveTo(11.6f, 11.2f, 10.2f, 12.6f, 9.5f, 17.5f)
                curveTo(8.8f, 12.6f, 7.4f, 11.2f, 2.5f, 10.5f)
                curveTo(7.4f, 9.8f, 8.8f, 8.4f, 9.5f, 3.5f)
                close()
                moveTo(19f, 14f)
                curveTo(19.4f, 16.5f, 20.2f, 17.3f, 22.5f, 17.7f)
                curveTo(20.2f, 18.1f, 19.4f, 18.9f, 19f, 21.5f)
                curveTo(18.6f, 18.9f, 17.8f, 18.1f, 15.5f, 17.7f)
                curveTo(17.8f, 17.3f, 18.6f, 16.5f, 19f, 14f)
                close()
            }
        }.build()
    }

    /**
     * Modern Stylus / Pen Nib (Things 3 / Craft style task & thought creation)
     */
    val PenNib: ImageVector by lazy {
        ImageVector.Builder(
            name = "PenNib",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.8f, 3.8f)
                curveTo(18.6f, 3f, 19.9f, 3f, 20.7f, 3.8f)
                curveTo(21.5f, 4.6f, 21.5f, 5.9f, 20.7f, 6.7f)
                lineTo(8.5f, 18.9f)
                lineTo(3.8f, 20.2f)
                lineTo(5.1f, 15.5f)
                close()
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(14.8f, 6.8f); lineTo(17.7f, 9.7f)
            }
        }.build()
    }

    /**
     * Modern Rounded Settings / Gear Icon
     */
    /**
     * Modern Rounded Settings / Gear Icon (Mathematically symmetric 8-tooth gear)
     */
    val RoundedSettings: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedSettings",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Central inner circle opening
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 9f)
                curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f)
                curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f)
                close()
            }
            // Symmetrical 8-lobe gear teeth with smooth rounded joints
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.66f, 10.64f)
                lineTo(21.02f, 10.17f)
                lineTo(21.02f, 13.83f)
                lineTo(18.66f, 13.36f)
                lineTo(17.67f, 15.75f)
                lineTo(19.67f, 17.08f)
                lineTo(17.08f, 19.67f)
                lineTo(15.75f, 17.67f)
                lineTo(13.36f, 18.66f)
                lineTo(13.83f, 21.02f)
                lineTo(10.17f, 21.02f)
                lineTo(10.64f, 18.66f)
                lineTo(8.25f, 17.67f)
                lineTo(6.92f, 19.67f)
                lineTo(4.33f, 17.08f)
                lineTo(6.33f, 15.75f)
                lineTo(5.34f, 13.36f)
                lineTo(2.98f, 13.83f)
                lineTo(2.98f, 10.17f)
                lineTo(5.34f, 10.64f)
                lineTo(6.33f, 8.25f)
                lineTo(4.33f, 6.92f)
                lineTo(6.92f, 4.33f)
                lineTo(8.25f, 6.33f)
                lineTo(10.64f, 5.34f)
                lineTo(10.17f, 2.98f)
                lineTo(13.83f, 2.98f)
                lineTo(13.36f, 5.34f)
                lineTo(15.75f, 6.33f)
                lineTo(17.08f, 4.33f)
                lineTo(19.67f, 6.92f)
                lineTo(17.67f, 8.25f)
                close()
            }
        }.build()
    }

    /**
     * Precision Focus Target (concentric bullseye + crosshair ticks for Focus Mode)
     */
    val FocusTarget: ImageVector by lazy {
        ImageVector.Builder(
            name = "FocusTarget",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Outer targeting circle
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.8f)
                curveTo(16.53f, 3.8f, 20.2f, 7.47f, 20.2f, 12f)
                curveTo(20.2f, 16.53f, 16.53f, 20.2f, 12f, 20.2f)
                curveTo(7.47f, 20.2f, 3.8f, 16.53f, 3.8f, 12f)
                curveTo(3.8f, 7.47f, 7.47f, 3.8f, 12f, 3.8f)
                close()
            }
            // Center bullseye focus target
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 0.5f
            ) {
                moveTo(12f, 9.8f)
                curveTo(13.21f, 9.8f, 14.2f, 10.79f, 14.2f, 12f)
                curveTo(14.2f, 13.21f, 13.21f, 14.2f, 12f, 14.2f)
                curveTo(10.79f, 14.2f, 9.8f, 13.21f, 9.8f, 12f)
                curveTo(9.8f, 10.79f, 10.79f, 9.8f, 12f, 9.8f)
                close()
            }
            // Precision crosshair tick marks
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 1.8f); lineTo(12f, 3.5f)
                moveTo(12f, 20.5f); lineTo(12f, 22.2f)
                moveTo(1.8f, 12f); lineTo(3.5f, 12f)
                moveTo(20.5f, 12f); lineTo(22.2f, 12f)
            }
        }.build()
    }

    /**
     * Modern Rounded Fire / Flame Icon (Habit streak)
     */
    val RoundedFlame: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedFlame",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.5f)
                curveTo(12f, 2.5f, 7f, 7.5f, 7f, 13.5f)
                curveTo(7f, 16.3f, 9.2f, 18.5f, 12f, 18.5f)
                curveTo(14.8f, 18.5f, 17f, 16.3f, 17f, 13.5f)
                curveTo(17f, 11f, 15.5f, 9f, 15.5f, 9f)
                curveTo(15.5f, 9f, 15f, 11.5f, 13.5f, 12.5f)
                curveTo(12f, 13.5f, 11f, 12.5f, 11f, 11f)
                curveTo(11f, 8.5f, 12.5f, 6f, 12f, 2.5f)
                close()
            }
        }.build()
    }

    /**
     * Modern Forward Chevron
     */
    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChevronRight",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }.build()
    }

    /**
     * Modern Quick Capture Bolt (Lightning action)
     */
    val Zap: ImageVector by lazy {
        ImageVector.Builder(
            name = "Zap",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 2.8f)
                lineTo(4.5f, 13f)
                lineTo(11.5f, 13f)
                lineTo(10.5f, 21.2f)
                lineTo(19.5f, 11f)
                lineTo(12.5f, 11f)
                close()
            }
        }.build()
    }

    /**
     * Sculpted 6-Point Starburst / Asterisk (Arc Browser / Raycast style)
     */
    val Asterisk: ImageVector by lazy {
        ImageVector.Builder(
            name = "Asterisk",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 4f); lineTo(12f, 20f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round) {
                moveTo(5.07f, 8f); lineTo(18.93f, 16f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round) {
                moveTo(5.07f, 16f); lineTo(18.93f, 8f)
            }
        }.build()
    }

    /**
     * Modern Rounded Back Arrow
     */
    val ArrowLeft: ImageVector by lazy {
        ImageVector.Builder(
            name = "ArrowLeft",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 12f); lineTo(5f, 12f)
                moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
            }
        }.build()
    }

    /**
     * Modern Rounded Padlock (AES Encrypted Vault)
     */
    val Lock: ImageVector by lazy {
        ImageVector.Builder(
            name = "Lock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Shackle
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.5f, 10f)
                lineTo(7.5f, 7f)
                curveTo(7.5f, 4.5f, 9.5f, 2.5f, 12f, 2.5f)
                curveTo(14.5f, 2.5f, 16.5f, 4.5f, 16.5f, 7f)
                lineTo(16.5f, 10f)
            }
            // Lock Body
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 10f)
                lineTo(17.5f, 10f)
                curveTo(19f, 10f, 20f, 11f, 20f, 12.5f)
                lineTo(20f, 18.5f)
                curveTo(20f, 20f, 19f, 21f, 17.5f, 21f)
                lineTo(6.5f, 21f)
                curveTo(5f, 21f, 4f, 20f, 4f, 18.5f)
                lineTo(4f, 12.5f)
                curveTo(4f, 11f, 5f, 10f, 6.5f, 10f)
                close()
            }
            // Keyhole
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 14f); lineTo(12f, 17f)
            }
        }.build()
    }

    /**
     * Modern Rounded Open Padlock
     */
    val LockOpen: ImageVector by lazy {
        ImageVector.Builder(
            name = "LockOpen",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Open Shackle
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.5f, 10f)
                lineTo(7.5f, 6.5f)
                curveTo(7.5f, 4f, 9.5f, 2f, 12f, 2f)
                curveTo(14.5f, 2f, 16.5f, 4f, 16.5f, 6.5f)
                lineTo(16.5f, 7.5f)
            }
            // Lock Body
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 10f)
                lineTo(17.5f, 10f)
                curveTo(19f, 10f, 20f, 11f, 20f, 12.5f)
                lineTo(20f, 18.5f)
                curveTo(20f, 20f, 19f, 21f, 17.5f, 21f)
                lineTo(6.5f, 21f)
                curveTo(5f, 21f, 4f, 20f, 4f, 18.5f)
                lineTo(4f, 12.5f)
                curveTo(4f, 11f, 5f, 10f, 6.5f, 10f)
                close()
            }
            // Keyhole
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 14f); lineTo(12f, 17f)
            }
        }.build()
    }

    /**
     * Modern Speaker Audio Wave (for Note TTS Voice reader)
     */
    val Speaker: ImageVector by lazy {
        ImageVector.Builder(
            name = "Speaker",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Speaker cone
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 9f)
                lineTo(8f, 9f)
                lineTo(13.5f, 4.5f)
                lineTo(13.5f, 19.5f)
                lineTo(8f, 15f)
                lineTo(4f, 15f)
                close()
            }
            // Sound wave 1
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(17f, 9f)
                curveTo(18.2f, 10.2f, 18.2f, 13.8f, 17f, 15f)
            }
            // Sound wave 2
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round) {
                moveTo(20f, 6.5f)
                curveTo(22f, 8.5f, 22f, 15.5f, 20f, 17.5f)
            }
        }.build()
    }

    /**
     * Modern Trash / Delete Icon (Refined minimalist design with crisp geometry)
     */
    val Trash: ImageVector by lazy {
        ImageVector.Builder(
            name = "Trash",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Top lid bar
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round) {
                moveTo(4.5f, 6.5f); lineTo(19.5f, 6.5f)
            }
            // Lid handle
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.5f, 6.5f)
                lineTo(9.5f, 4.2f)
                curveTo(9.5f, 3.8f, 9.8f, 3.5f, 10.2f, 3.5f)
                lineTo(13.8f, 3.5f)
                curveTo(14.2f, 3.5f, 14.5f, 3.8f, 14.5f, 4.2f)
                lineTo(14.5f, 6.5f)
            }
            // Can outline
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6.5f, 6.5f)
                lineTo(7.4f, 18.2f)
                curveTo(7.5f, 19.5f, 8.6f, 20.5f, 9.9f, 20.5f)
                lineTo(14.1f, 20.5f)
                curveTo(15.4f, 20.5f, 16.5f, 19.5f, 16.6f, 18.2f)
                lineTo(17.5f, 6.5f)
            }
            // Inner ribs
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round) {
                moveTo(10.2f, 10.2f); lineTo(10.2f, 16.5f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round) {
                moveTo(13.8f, 10.2f); lineTo(13.8f, 16.5f)
            }
        }.build()
    }

    /**
     * Modern Restore / Undo Counter-Clockwise Arrow Icon
     */
    val Restore: ImageVector by lazy {
        ImageVector.Builder(
            name = "Restore",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 12f)
                curveTo(4f, 7.6f, 7.6f, 4f, 12f, 4f)
                curveTo(16.4f, 4f, 20f, 7.6f, 20f, 12f)
                curveTo(20f, 16.4f, 16.4f, 20f, 12f, 20f)
                curveTo(9.5f, 20f, 7.3f, 18.8f, 5.8f, 17f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f)
                lineTo(4f, 12f)
                lineTo(9f, 12f)
            }
        }.build()
    }

    /**
     * Modern Share Icon (Upward arrow leaving curved tray)
     */
    val Share: ImageVector by lazy {
        ImageVector.Builder(
            name = "Share",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 13f)
                lineTo(4f, 18f)
                curveTo(4f, 19.5f, 5.2f, 20.5f, 6.7f, 20.5f)
                lineTo(17.3f, 20.5f)
                curveTo(18.8f, 20.5f, 20f, 19.5f, 20f, 18f)
                lineTo(20f, 13f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f); lineTo(12f, 15f)
                moveTo(7.5f, 8f); lineTo(12f, 3.5f); lineTo(16.5f, 8f)
            }
        }.build()
    }

    /**
     * Modern Copy Icon (Rounded duplicated cards)
     */
    val Copy: ImageVector by lazy {
        ImageVector.Builder(
            name = "Copy",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8.5f, 4f)
                lineTo(17f, 4f)
                curveTo(18.5f, 4f, 19.5f, 5f, 19.5f, 6.5f)
                lineTo(19.5f, 15f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.5f, 8f)
                lineTo(14.5f, 8f)
                curveTo(16f, 8f, 17f, 9f, 17f, 10.5f)
                lineTo(17f, 19.5f)
                curveTo(17f, 21f, 16f, 22f, 14.5f, 22f)
                lineTo(5.5f, 22f)
                curveTo(4f, 22f, 3f, 21f, 3f, 19.5f)
                lineTo(3f, 10.5f)
                curveTo(3f, 9f, 4f, 8f, 5.5f, 8f)
                close()
            }
        }.build()
    }

    /**
     * Modern Clock Icon (Circle with hour & minute hand)
     */
    val Clock: ImageVector by lazy {
        ImageVector.Builder(
            name = "Clock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                curveTo(7.3f, 3.5f, 3.5f, 7.3f, 3.5f, 12f)
                curveTo(3.5f, 16.7f, 7.3f, 20.5f, 12f, 20.5f)
                curveTo(16.7f, 20.5f, 20.5f, 16.7f, 20.5f, 12f)
                curveTo(20.5f, 7.3f, 16.7f, 3.5f, 12f, 3.5f)
                close()
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 7.5f)
                lineTo(12f, 12f)
                lineTo(15.5f, 14f)
            }
        }.build()
    }

    /**
     * Chevron Left (<)
     */
    val ChevronLeft: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChevronLeft",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 5.5f)
                lineTo(8.5f, 12f)
                lineTo(15f, 18.5f)
            }
        }.build()
    }

    /**
     * Rounded Repeat / Reschedule Icon
     */
    val Ritual by lazy { controlIcon("Ritual", "M2 8 l3-3 3 3 M13 19H7a2 2 0 0 1-2-2V5 M22 16 l-3 3-3-3 M11 5h6a2 2 0 0 1 2 2v12", strokeWidth = 2f) }

    val RoundedRepeat: ImageVector by lazy {
        ImageVector.Builder(
            name = "RoundedRepeat",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(17f, 4f)
                lineTo(20f, 7f)
                lineTo(17f, 10f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 11f)
                curveTo(4f, 8.8f, 5.8f, 7f, 8f, 7f)
                lineTo(20f, 7f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 20f)
                lineTo(4f, 17f)
                lineTo(7f, 14f)
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 13f)
                curveTo(20f, 15.2f, 18.2f, 17f, 16f, 17f)
                lineTo(4f, 17f)
            }
        }.build()
    }

    /**
     * Modern Bell (Notification alert)
     */
    val Bell: ImageVector by lazy {
        ImageVector.Builder(
            name = "Bell",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 8f)
                curveTo(18f, 4.7f, 15.3f, 2f, 12f, 2f)
                curveTo(8.7f, 2f, 6f, 4.7f, 6f, 8f)
                curveTo(6f, 15f, 3.5f, 17f, 3.5f, 17f)
                lineTo(20.5f, 17f)
                curveTo(20.5f, 17f, 18f, 15f, 18f, 8f)
                close()
            }
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10.3f, 20f)
                curveTo(10.7f, 20.9f, 11.5f, 21.5f, 12.5f, 21.5f)
                curveTo(13.5f, 21.5f, 14.3f, 20.9f, 14.7f, 20f)
            }
        }.build()
    }

    /**
     * Modern Phone (Receiver)
     */
    val Phone: ImageVector by lazy {
        ImageVector.Builder(
            name = "Phone",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 4f)
                curveTo(5f, 3.5f, 5.5f, 3f, 6f, 3f)
                lineTo(8.5f, 3f)
                curveTo(9f, 3f, 9.4f, 3.4f, 9.5f, 3.9f)
                lineTo(10.2f, 6.7f)
                curveTo(10.3f, 7.2f, 10.1f, 7.7f, 9.7f, 8f)
                lineTo(8.4f, 9f)
                curveTo(9.5f, 11.4f, 11.6f, 13.5f, 14f, 14.6f)
                lineTo(15f, 13.3f)
                curveTo(15.3f, 12.9f, 15.8f, 12.7f, 16.3f, 12.8f)
                lineTo(19.1f, 13.5f)
                curveTo(19.6f, 13.6f, 20f, 14f, 20f, 14.5f)
                lineTo(20f, 17f)
                curveTo(20f, 17.6f, 19.5f, 18.1f, 18.9f, 18f)
                curveTo(11.2f, 17.5f, 5.5f, 11.8f, 5f, 4.1f)
                curveTo(4.9f, 3.5f, 5f, 4f, 5f, 4f)
                close()
            }
        }.build()
    }

    /**
     * Pushpin / Bookmark Pin
     */
    val Pin: ImageVector by lazy {
        ImageVector.Builder(
            name = "Pin",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(stroke = SolidColor(Color.White), strokeLineWidth = 2.0f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(16f, 3f)
                lineTo(21f, 8f)
                moveTo(14.5f, 4.5f)
                lineTo(9.5f, 9.5f)
                lineTo(5f, 11f)
                lineTo(13f, 19f)
                lineTo(14.5f, 14.5f)
                lineTo(19.5f, 9.5f)
                moveTo(8f, 16f)
                lineTo(3f, 21f)
            }
        }.build()
    }

    /**
     * Modern Magnifying Glass / Search
     */
    val Search: ImageVector by lazy {
        ImageVector.Builder(
            name = "Search",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 11f)
                curveTo(18f, 14.866f, 14.866f, 18f, 11f, 18f)
                curveTo(7.134f, 18f, 4f, 14.866f, 4f, 11f)
                curveTo(4f, 7.134f, 7.134f, 4f, 11f, 4f)
                curveTo(14.866f, 4f, 18f, 7.134f, 18f, 11f)
                close()
                moveTo(16f, 16f)
                lineTo(21f, 21f)
            }
        }.build()
    }

    /**
     * Modern Cross / Dismiss
     */
    val Close: ImageVector by lazy {
        ImageVector.Builder(
            name = "Close",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }.build()
    }

    /**
     * Convenience alias for calendar icon
     */
    val Calendar: ImageVector get() = RoundedCalendar
}
