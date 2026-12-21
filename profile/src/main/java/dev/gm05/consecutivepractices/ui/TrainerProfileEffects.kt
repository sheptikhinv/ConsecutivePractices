package dev.gm05.consecutivepractices.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import dev.gm05.consecutivepractices.profile.R
import kotlinx.coroutines.launch

@Composable
fun TrainerProfileEffects(
    viewModel: TrainerProfileViewModel,
    onSaved: () -> Unit,
    isProfileVisible: () -> Boolean,
    showMessage: suspend (String) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val currentOnSaved by rememberUpdatedState(onSaved)
    val currentIsProfileVisible by rememberUpdatedState(isProfileVisible)
    val currentShowMessage by rememberUpdatedState(showMessage)
    LaunchedEffect(viewModel, context, resources) {
        viewModel.events.collect { event ->
            when (event) {
                TrainerProfileEvent.Saved -> currentOnSaved()
                is TrainerProfileEvent.Message -> launch {
                    currentShowMessage(resources.getString(event.text))
                }
                is TrainerProfileEvent.OpenPortfolio -> {
                    if (currentIsProfileVisible()) {
                        val intent = Intent(Intent.ACTION_VIEW)
                            .setDataAndType(event.uri, "application/pdf")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            launch {
                                currentShowMessage(resources.getString(R.string.trainer_pdf_viewer_unavailable))
                            }
                        }
                    }
                }
            }
        }
    }
}
