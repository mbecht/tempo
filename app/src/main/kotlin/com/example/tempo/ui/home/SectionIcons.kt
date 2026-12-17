package com.example.tempo.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.tempo.domain.SectionIconKey

fun SectionIconKey.icon(): ImageVector =
    when (this) {
        SectionIconKey.HEART -> Icons.Filled.Favorite
        SectionIconKey.BOLT -> Icons.Filled.Bolt
        SectionIconKey.EYE -> Icons.Filled.Visibility
        SectionIconKey.STAR -> Icons.Filled.Star
    }
