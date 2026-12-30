package com.example.alivetasks.domain.project

import com.example.alivetasks.util.parseLocalDateOrNull

internal fun isMilestoneDateValid(date: String?, startDate: String?, endDate: String?): Boolean {
    if (date == null) return true
    val target = date.parseLocalDateOrNull() ?: return false
    if (startDate != null && target < (startDate.parseLocalDateOrNull() ?: return false)) return false
    if (endDate != null && target > (endDate.parseLocalDateOrNull() ?: return false)) return false
    return true
}
