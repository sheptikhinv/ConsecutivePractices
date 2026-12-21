package dev.gm05.consecutivepractices.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.gm05.consecutivepractices.profile.R
import dev.gm05.consecutivepractices.domain.ReminderTime
import java.util.Calendar
import kotlinx.coroutines.delay

@Composable
fun TrainerProfileScreen(viewModel: TrainerProfileViewModel) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val downloading by viewModel.downloading.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TrainerAvatar(profile.avatarUri)
                Text(
                    text = profile.fullName.ifBlank { stringResource(R.string.trainer_name_empty) },
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (profile.portfolioUrl.isBlank()) {
            Text(
                text = stringResource(R.string.trainer_portfolio_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        } else {
            Button(
                onClick = viewModel::openPortfolio,
                enabled = !downloading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (downloading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
                Text(
                    text = stringResource(
                        if (downloading) R.string.trainer_portfolio_loading else R.string.trainer_portfolio,
                    ),
                    modifier = Modifier.padding(start = if (downloading) 8.dp else 0.dp),
                )
            }
        }
    }
}

@Composable
fun EditTrainerProfileScreen(viewModel: TrainerProfileViewModel) {
    val name by viewModel.draftName.collectAsStateWithLifecycle()
    val url by viewModel.draftUrl.collectAsStateWithLifecycle()
    val avatar by viewModel.draftAvatar.collectAsStateWithLifecycle()
    val busy by viewModel.editingBusy.collectAsStateWithLifecycle()
    val invalidUrl by viewModel.invalidUrl.collectAsStateWithLifecycle()
    val reminderTime by viewModel.draftReminderTime.collectAsStateWithLifecycle()
    val reminderError by viewModel.reminderError.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showPhotoSources by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showNotificationSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        while (true) {
            viewModel.validateReminderTime()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        when {
            !viewModel.reminderNotificationsEnabled() ->
                viewModel.showMessage(R.string.trainer_reminder_notifications_permission)
            !viewModel.canScheduleReminder() ->
                viewModel.showMessage(R.string.trainer_reminder_alarm_permission)
            else -> viewModel.save()
        }
    }

    fun saveWithNotificationsEnabled() {
        if (viewModel.validateDraft() == null) return
        when {
            !viewModel.reminderNotificationsEnabled() -> showNotificationSettings = true
            !viewModel.canScheduleReminder() -> {
                val intent = Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    "package:${context.packageName}".toUri(),
                )
                try {
                    settings.launch(intent)
                } catch (_: ActivityNotFoundException) {
                    viewModel.showMessage(R.string.trainer_reminder_alarm_permission)
                }
            }
            else -> viewModel.save()
        }
    }

    val notificationPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) saveWithNotificationsEnabled() else showNotificationSettings = true
        }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.importPhoto(uri)
    }
    val camera = rememberLauncherForActivityResult(TakeTrainerPhoto, viewModel::receiveCameraPhoto)

    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = { showPhotoSources = true },
            enabled = !busy,
            shape = CircleShape,
        ) {
            TrainerAvatar(avatar, stringResource(R.string.trainer_avatar_change))
        }
        OutlinedTextField(
            value = name,
            onValueChange = viewModel::changeName,
            label = { Text(stringResource(R.string.trainer_name)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )
        OutlinedTextField(
            value = url,
            onValueChange = viewModel::changeUrl,
            label = { Text(stringResource(R.string.trainer_portfolio_url)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy,
            isError = invalidUrl,
            supportingText = if (invalidUrl) {
                { Text(stringResource(R.string.trainer_portfolio_invalid_url)) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        OutlinedTextField(
            value = reminderTime,
            onValueChange = viewModel::changeReminderTime,
            label = { Text(stringResource(R.string.trainer_reminder_time)) },
            placeholder = { Text("HH:mm") },
            trailingIcon = {
                IconButton(onClick = { showTimePicker = true }, enabled = !busy) {
                    Icon(
                        painter = painterResource(R.drawable.ic_clock),
                        contentDescription = stringResource(R.string.trainer_reminder_pick_time),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !busy,
            isError = reminderError != null,
            supportingText = reminderError?.let { error -> { Text(stringResource(error)) } },
        )
        Button(
            onClick = {
                if (viewModel.validateDraft() != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        saveWithNotificationsEnabled()
                    }
                }
            },
            enabled = !busy && reminderError == null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.trainer_save))
        }
    }

    if (showTimePicker) {
        DisposableEffect(context) {
            val now = Calendar.getInstance()
            val time = ReminderTime.parse(reminderTime)
            val picker = TimePickerDialog(
                context,
                { _, hour, minute -> viewModel.changeReminderTime(ReminderTime(hour, minute).toString()) },
                time?.hour ?: now.get(Calendar.HOUR_OF_DAY),
                time?.minute ?: now.get(Calendar.MINUTE),
                true,
            )
            picker.setOnDismissListener { showTimePicker = false }
            picker.show()
            onDispose {
                picker.setOnDismissListener(null)
                picker.dismiss()
            }
        }
    }

    if (showNotificationSettings) {
        AlertDialog(
            onDismissRequest = { showNotificationSettings = false },
            text = { Text(stringResource(R.string.trainer_reminder_notifications_permission)) },
            dismissButton = {
                TextButton(onClick = { showNotificationSettings = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotificationSettings = false
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    } else {
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
                    }
                    try {
                        settings.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        viewModel.showMessage(R.string.trainer_reminder_notifications_permission)
                    }
                }) {
                    Text(stringResource(R.string.trainer_reminder_settings))
                }
            },
        )
    }

    if (showPhotoSources) {
        AlertDialog(
            onDismissRequest = { showPhotoSources = false },
            title = { Text(stringResource(R.string.trainer_avatar_change)) },
            confirmButton = {
                TextButton(onClick = {
                    showPhotoSources = false
                    try {
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    } catch (_: ActivityNotFoundException) {
                        viewModel.showMessage(R.string.trainer_gallery_unavailable)
                    }
                }) {
                    Text(stringResource(R.string.trainer_gallery))
                }
                TextButton(onClick = {
                    showPhotoSources = false
                    viewModel.prepareCamera()?.let { uri ->
                        try {
                            camera.launch(uri)
                        } catch (_: ActivityNotFoundException) {
                            viewModel.cancelCamera()
                            viewModel.showMessage(R.string.trainer_camera_unavailable)
                        }
                    }
                }) {
                    Text(stringResource(R.string.trainer_camera))
                }
            },
        )
    }
}

@Composable
private fun TrainerAvatar(uri: String?, description: String = stringResource(R.string.trainer_avatar)) {
    Surface(
        modifier = Modifier.size(112.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_profile),
                contentDescription = if (uri == null) description else null,
                modifier = Modifier.size(48.dp),
            )
            if (uri != null) {
                AsyncImage(
                    model = uri.toUri(),
                    contentDescription = description,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

private object TakeTrainerPhoto : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input).apply {
            clipData = ClipData.newRawUri("Trainer photo", input)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
}
