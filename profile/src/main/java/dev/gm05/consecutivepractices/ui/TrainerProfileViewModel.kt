package dev.gm05.consecutivepractices.ui

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import dev.gm05.consecutivepractices.profile.R
import dev.gm05.consecutivepractices.data.TrainerPortfolioDownloader
import dev.gm05.consecutivepractices.data.TrainerProfileStorage
import dev.gm05.consecutivepractices.data.TrainerReminder
import dev.gm05.consecutivepractices.domain.ReminderTime
import dev.gm05.consecutivepractices.domain.TrainerProfile
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface TrainerProfileEvent {
    data class Message(@param:StringRes val text: Int) : TrainerProfileEvent
    data class OpenPortfolio(val uri: Uri) : TrainerProfileEvent
    data object Saved : TrainerProfileEvent
}

class TrainerProfileViewModel private constructor(
    private val storage: TrainerProfileStorage,
    private val downloader: TrainerPortfolioDownloader,
    private val reminder: TrainerReminder,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    companion object {
        fun factory(context: Context) = viewModelFactory {
            val applicationContext = context.applicationContext
            initializer {
                TrainerProfileViewModel(
                    TrainerProfileStorage(applicationContext),
                    TrainerPortfolioDownloader(applicationContext),
                    TrainerReminder(applicationContext),
                    createSavedStateHandle(),
                )
            }
        }
    }

    private val _profile = MutableStateFlow(storage.read())
    internal val profile = _profile.asStateFlow()

    private val _draftName = savedState.getMutableStateFlow("draftName", "")
    internal val draftName = _draftName.asStateFlow()
    private val _draftUrl = savedState.getMutableStateFlow("draftUrl", "")
    internal val draftUrl = _draftUrl.asStateFlow()
    private val _draftAvatar = savedState.getMutableStateFlow<String?>("draftAvatar", null)
    internal val draftAvatar = _draftAvatar.asStateFlow()
    private val _invalidUrl = MutableStateFlow(false)
    internal val invalidUrl = _invalidUrl.asStateFlow()
    private val _draftReminderTime = savedState.getMutableStateFlow("draftReminderTime", "")
    internal val draftReminderTime = _draftReminderTime.asStateFlow()
    private val _reminderError = MutableStateFlow<Int?>(null)
    internal val reminderError = _reminderError.asStateFlow()

    private val _editingBusy = MutableStateFlow(false)
    val editingBusy = _editingBusy.asStateFlow()
    private val _downloading = MutableStateFlow(false)
    internal val downloading = _downloading.asStateFlow()

    private val _events = Channel<TrainerProfileEvent>(Channel.BUFFERED)
    internal val events = _events.receiveAsFlow()

    fun startEditing() {
        discardDraftPhoto()
        val saved = profile.value
        _draftName.value = saved.fullName
        _draftUrl.value = saved.portfolioUrl
        _draftAvatar.value = saved.avatarUri
        changeReminderTime(saved.reminderTime)
        _invalidUrl.value = false
    }

    internal fun changeName(name: String) {
        _draftName.value = name
    }

    internal fun changeUrl(url: String) {
        _draftUrl.value = url
        _invalidUrl.value = false
    }

    internal fun changeReminderTime(time: String) {
        _draftReminderTime.value = time
        validateReminderTime()
    }

    internal fun validateReminderTime(): Long? {
        val timeMillis = ReminderTime.parse(draftReminderTime.value)?.todayMillis()
        _reminderError.value = when {
            timeMillis == null -> R.string.trainer_reminder_format
            timeMillis <= System.currentTimeMillis() -> R.string.trainer_reminder_past
            else -> null
        }
        return timeMillis.takeIf { reminderError.value == null }
    }

    internal fun validateDraft(): Long? {
        val url = draftUrl.value.trim()
        _invalidUrl.value = url.isNotEmpty() && !downloader.isValidUrl(url)
        val timeMillis = validateReminderTime()
        return timeMillis.takeUnless { invalidUrl.value }
    }

    internal fun canScheduleReminder(): Boolean = reminder.canSchedule()

    internal fun reminderNotificationsEnabled(): Boolean = reminder.notificationsEnabled()

    internal fun importPhoto(uri: Uri) {
        edit(R.string.trainer_avatar_error) {
            val photo = withContext(Dispatchers.IO) { storage.importPhoto(uri) }
            replaceDraftPhoto(photo)
        }
    }

    internal fun prepareCamera(): Uri? = try {
        cancelCamera()
        storage.createCameraPhoto().also { savedState["cameraPhoto"] = it.toString() }
    } catch (_: IOException) {
        showMessage(R.string.trainer_avatar_error)
        null
    }

    internal fun receiveCameraPhoto(taken: Boolean) {
        val photo = takePendingCameraPhoto() ?: return
        if (taken && storage.hasPhoto(photo)) {
            replaceDraftPhoto(photo)
        } else {
            storage.discardPhoto(photo)
            if (taken) showMessage(R.string.trainer_avatar_error)
        }
    }

    internal fun cancelCamera() {
        takePendingCameraPhoto()?.let(storage::discardPhoto)
    }

    fun discardDraftPhoto() {
        val draft = draftAvatar.value
        if (draft != null && draft != profile.value.avatarUri) storage.discardPhoto(draft.toUri())
        _draftAvatar.value = null
    }

    internal fun save() {
        val timeMillis = validateDraft() ?: return
        if (!reminder.notificationsEnabled()) {
            showMessage(R.string.trainer_reminder_notifications_permission)
            return
        }
        if (!reminder.canSchedule()) {
            showMessage(R.string.trainer_reminder_alarm_permission)
            return
        }
        val draft = TrainerProfile(
            fullName = draftName.value.trim(),
            avatarUri = draftAvatar.value,
            portfolioUrl = draftUrl.value.trim(),
            reminderTime = draftReminderTime.value,
        )
        edit(R.string.trainer_save_error) {
            val saved = withContext(Dispatchers.IO) { storage.save(draft) }
            discardDraftPhoto()
            _profile.value = saved
            _draftAvatar.value = saved.avatarUri
            if (timeMillis <= System.currentTimeMillis()) {
                validateReminderTime()
                return@edit
            }
            try {
                reminder.schedule(timeMillis, saved.fullName)
            } catch (_: SecurityException) {
                showMessage(R.string.trainer_reminder_schedule_error)
                return@edit
            }
            _events.send(TrainerProfileEvent.Saved)
        }
    }

    internal fun openPortfolio() {
        val url = profile.value.portfolioUrl
        if (_downloading.value || url.isBlank()) return
        _downloading.value = true
        viewModelScope.launch {
            try {
                val uri = withContext(Dispatchers.IO) { downloader.download(url) }
                _events.send(TrainerProfileEvent.OpenPortfolio(uri))
            } catch (_: IOException) {
                showMessage(R.string.trainer_portfolio_error)
            } finally {
                _downloading.value = false
            }
        }
    }

    internal fun showMessage(@StringRes text: Int) {
        _events.trySend(TrainerProfileEvent.Message(text))
    }

    private fun takePendingCameraPhoto(): Uri? = savedState.remove<String>("cameraPhoto")?.toUri()

    private fun replaceDraftPhoto(uri: Uri) {
        discardDraftPhoto()
        _draftAvatar.value = uri.toString()
    }

    private fun edit(@StringRes errorMessage: Int, action: suspend () -> Unit) {
        if (_editingBusy.value) return
        _editingBusy.value = true
        viewModelScope.launch {
            try {
                action()
            } catch (_: IOException) {
                showMessage(errorMessage)
            } catch (_: SecurityException) {
                showMessage(errorMessage)
            } finally {
                _editingBusy.value = false
            }
        }
    }
}
