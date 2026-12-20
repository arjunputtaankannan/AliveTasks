package com.example.alivetasks.ui.screens.notes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class AccentSwatch(val label: String, val hex: String, val color: Color)

/** Notes tab design tokens from DESIGN & DOC/Notes/notes-handoff.md §3. */
object NotesTokens {
    val Background = Color(0xFF121216)
    val Surface = Color(0xFF1B1B21)
    val SurfaceRaised = Color(0xFF23232B)
    val SurfaceHigh = Color(0xFF2A2A31)
    val Hairline = Color(0xFF26262E)
    val TextPrimary = Color(0xFFF4F4F7)
    val TextSecondary = Color(0xFFA3A3AE)
    val TextTertiary = Color(0xFF71717C)
    val TextFaint = Color(0xFF5C5C66)
    val HeartActive = Color(0xFFFF6E8A)
    val HeartInactive = Color(0xFF4A4A55)
    val SearchMatch = Color(0xFFF0C674)
    val LockPurple = Color(0xFF7FB8E8)
    val LockSurface = Color(0xFF1D2A37)
    val LockBanner = Color(0xFF1A2631)
    val OkGreen = Color(0xFF8FD3A6)
    val NoteBlue = Color(0xFF16212D)
    val NoteGreen = Color(0xFF17241C)
    val NotePurple = Color(0xFF1D1A28)
    const val NoteBlueHex = "#16212D"
    const val NoteGreenHex = "#17241C"
    const val NotePurpleHex = "#1D1A28"
    val AccentGreen = Color(0xFF8FD3A6)
    val AccentBlue = Color(0xFF7FB8E8)
    val AccentPurple = Color(0xFFB69CF0)
    val AccentAmber = Color(0xFFF2C063)
    val AccentTeal = Color(0xFF6FD3C6)
    val AccentRose = Color(0xFFFF6E8A)
    val AccentSlate = Color(0xFF71717C)
    val ProjectPalette = listOf(
        AccentSwatch("Sky", "#7FB8E8", AccentBlue),
        AccentSwatch("Mint", "#8FD3A6", AccentGreen),
        AccentSwatch("Sand", "#F2C063", AccentAmber),
        AccentSwatch("Lavender", "#B69CF0", AccentPurple),
        AccentSwatch("Teal", "#6FD3C6", AccentTeal),
        AccentSwatch("Rose", "#FF6E8A", AccentRose),
        AccentSwatch("Slate", "#71717C", AccentSlate)
    )
    val PriorityHigh = Color(0xFFFF9AAD)
    val PriorityMedium = Color(0xFFE2C286)
    val PriorityLow = Color(0xFFA9C6DC)
    val HealthOnTrack = Color(0xFF8FD3A6)
    val HealthBehind = Color(0xFFFF6E8A)
    val ProjectProgressTrack = Color(0xFF2D2D35)
    val ProjectTodayTick = Color(0xFFE4E4EA)
    val NeutralRail = Color(0xFF3A3A44)
    val Scrim = Color(0x990B0B0E)
    val Destructive = Color(0xFFFF6E8A)
    val WhiteOverlay6 = Color.White.copy(alpha = .06f)
    val EditorBody = Color(0xFFDCDCE4)
    val DetailBody = Color(0xFFE2E2E9)

    val PageHorizontal = 20.dp
    val SheetHorizontal = 16.dp
    val GridGap = 10.dp
    val CardRadius = 16.dp
    val ChipRadius = 18.dp
    val SheetRadius = 26.dp
    val NavRadius = 22.dp
    val TitleSize = 30.sp
    val CardTitleSize = 13.5.sp
    val BodySize = 12.sp
    val TimestampSize = 10.5.sp

    val Space1 = 1.dp
    val Space2 = 2.dp
    val Space3 = 3.dp
    val Space4 = 4.dp
    val Space5 = 5.dp
    val Space6 = 6.dp
    val Space7 = 7.dp
    val Space8 = 8.dp
    val Space9 = 9.dp
    val Space10 = 10.dp
    val Space11 = 11.dp
    val Space12 = 12.dp
    val Space13 = 13.dp
    val Space14 = 14.dp
    val Space15 = 15.dp
    val Space16 = 16.dp
    val Space17 = 17.dp
    val Space18 = 18.dp
    val Space19 = 19.dp
    val Space20 = 20.dp
    val Space22 = 22.dp
    val Space24 = 24.dp
    val Space30 = 30.dp
    val Space32 = 32.dp
    val Space36 = 36.dp
    val Space40 = 40.dp
    val Space44 = 44.dp
    val Space46 = 46.dp
    val Space48 = 48.dp
    val Space52 = 52.dp
    val Space56 = 56.dp
    val Space64 = 64.dp
    val Space82 = 82.dp
    val Space96 = 96.dp
    val Space104 = 104.dp
    val Space110 = 110.dp
    val Space170 = 170.dp
    val Space500 = 500.dp
    val Space520 = 520.dp

    val Type1 = 1.sp
    val Type9 = 9.sp
    val Type9_5 = 9.5.sp
    val Type10 = 10.sp
    val Type10_5 = 10.5.sp
    val Type11 = 11.sp
    val Type11_5 = 11.5.sp
    val Type12 = 12.sp
    val Type13 = 13.sp
    val Type13_5 = 13.5.sp
    val Type14 = 14.sp
    val Type15 = 15.sp
    val Type16 = 16.sp
    val Type17 = 17.sp
    val Type18 = 18.sp
    val Type20 = 20.sp
    val Type23 = 23.sp
    val Type24 = 24.sp
    val Type25 = 25.sp
    val Type26 = 26.sp
    val Type30 = 30.sp
    val Type31 = 31.sp

    // TODO: Add a light palette when a light-mode Notes design is approved.
}
