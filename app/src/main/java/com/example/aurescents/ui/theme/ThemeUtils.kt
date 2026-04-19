package com.example.aurescents.ui.theme

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

fun Modifier.standardTouchTarget(): Modifier = this.then(
    Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
)
