package com.example.tempo.ui.faq

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.tempo.R
import com.example.tempo.ui.components.AppDialog

/** FAQ dialog (section 4.3): what each section means, and how the app works. */
@Composable
fun FaqDialog(onDismiss: () -> Unit) {
    AppDialog(title = stringResource(R.string.faq_title), onDismiss = onDismiss) {
        FaqSection(stringResource(R.string.faq_strength_title), stringResource(R.string.faq_strength_body))
        FaqSection(stringResource(R.string.faq_cardio_title), stringResource(R.string.faq_cardio_body))
        FaqSection(stringResource(R.string.faq_focus_title), stringResource(R.string.faq_focus_body))
        FaqSection(stringResource(R.string.faq_how_to_title), stringResource(R.string.faq_how_to_body))
        FaqSection(stringResource(R.string.faq_privacy_title), stringResource(R.string.faq_privacy_body))
    }
}

@Composable
private fun FaqSection(
    title: String,
    body: String,
) {
    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}
