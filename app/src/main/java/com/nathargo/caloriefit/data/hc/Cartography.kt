package com.nathargo.caloriefit.data.hc

import java.time.Instant

data class OriginTypeStat(
    val typeKey: String,
    val label: String,
    val count: Int,
    val lastSeen: Instant?,
    val samples: List<String>,
)

data class OriginReport(
    val packageName: String,
    val typeStats: List<OriginTypeStat>,
) {
    val totalRecords: Int get() = typeStats.sumOf { it.count }
}
