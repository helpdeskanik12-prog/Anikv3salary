package com.anik.grade3.feature.attendance

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.anik.grade3.R
import com.anik.grade3.core.ui.components.PhasePlaceholderScreen

@Composable
fun AttendanceScreen() {
    PhasePlaceholderScreen(
        title = stringResource(R.string.attendance_title),
        message = stringResource(R.string.phase_placeholder_attendance)
    )
}
