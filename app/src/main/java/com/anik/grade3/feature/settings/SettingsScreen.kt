package com.anik.grade3.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.anik.grade3.R
import com.anik.grade3.core.ui.components.PhasePlaceholderScreen

@Composable
fun SettingsScreen() {
    PhasePlaceholderScreen(
        title = stringResource(R.string.settings_title),
        message = stringResource(R.string.phase_placeholder_settings)
    )
}
