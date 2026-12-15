package com.example.tempo.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.tempo.domain.SectionType

fun SectionType.icon(): ImageVector =
    when (this) {
        SectionType.STRENGTH -> Icons.Filled.Favorite
        SectionType.CARDIO -> Icons.Filled.Bolt
        SectionType.FOCUS -> Icons.Filled.Visibility
    }

fun SectionType.displayName(): String =
    when (this) {
        SectionType.STRENGTH -> "Strength"
        SectionType.CARDIO -> "Cardio"
        SectionType.FOCUS -> "Focus"
    }
