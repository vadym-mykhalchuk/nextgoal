package com.example.appmobile

import java.io.Serializable

data class RecentDeposit(
    val title: String,
    val amount: Int,
    val date: String,
    val createdAt: Long = System.currentTimeMillis(),
    val currencyCode: String = GoalCurrency.UAH.code,
    val type: RecentDepositType = RecentDepositType.EXTRA
) : Serializable
