package com.personalfinance.tracker.domain.model

data class SplitBillShare(
    val personName: String,
    val amountMinorUnits: Long
)

data class SplitBillBreakdown(
    val totalMinorUnits: Long,
    val myShareMinorUnits: Long,
    val friendShares: List<SplitBillShare>
)
