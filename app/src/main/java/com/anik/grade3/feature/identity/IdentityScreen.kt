package com.anik.grade3.feature.identity

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.anik.grade3.R
import com.anik.grade3.core.ui.components.PhasePlaceholderScreen

@Composable
fun IdentityScreen() {
    PhasePlaceholderScreen(
        title = stringResource(R.string.identity_title),
        message = stringResource(R.string.phase_placeholder_identity)
    )
}
