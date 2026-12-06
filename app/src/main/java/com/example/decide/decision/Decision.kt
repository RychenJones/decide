package com.example.decide.decision

import kotlinx.serialization.Serializable

@Serializable
data class DecisionItem(
    val text: String,
    val significance: Int,
)

@Serializable
data class Decision(
    val title: String,
    val pros: List<DecisionItem> = emptyList(),
    val cons: List<DecisionItem> = emptyList(),
)
