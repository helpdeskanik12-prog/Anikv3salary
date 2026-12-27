package com.anik.grade3.feature.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.anik.grade3.R
import com.anik.grade3.core.ui.components.PhasePlaceholderScreen

@Composable
fun HistoryScreen() {
    PhasePlaceholderScreen(
        title = stringResource(R.string.history_title),
        message = stringResource(R.string.phase_placeholder_history)
    )
}
