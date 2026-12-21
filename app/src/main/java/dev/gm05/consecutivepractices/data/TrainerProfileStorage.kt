package dev.gm05.consecutivepractices.data

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import dev.gm05.consecutivepractices.domain.TrainerProfile
import java.io.File
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject

class TrainerFileProvider : FileProvider()

internal class TrainerProfileStorage(private val context: Context) {
    private val profileFile = AtomicFile(File(context.filesDir, "trainer-profile.json"))
    private val photos = File(context.cacheDir, "trainer-photos")
    private val avatars = File(context.filesDir, "trainer-avatars")

    fun read(): TrainerProfile {
        val json = try {
            JSONObject(profileFile.readFully().decodeToString())
        } catch (_: IOException) {
            return TrainerProfile()
        } catch (_: JSONException) {
            return TrainerProfile()
        }
        return TrainerProfile(
            fullName = json.optString("fullName"),
            avatarUri = json.optString("avatarUri").ifEmpty { null },
            portfolioUrl = json.optString("portfolioUrl"),
            reminderTime = json.optString("reminderTime"),
        )
    }

    fun createCameraPhoto(): Uri = newFile(photos, ".jpg").contentUri()

    fun importPhoto(source: Uri): Uri {
        val photo = newFile(photos, ".image")
        try {
            copyPhoto(source, photo)
            return photo.contentUri()
        } catch (error: Exception) {
            photo.delete()
            throw error
        }
    }

    fun hasPhoto(uri: Uri): Boolean = File(photos, requireNotNull(uri.lastPathSegment)).length() > 0

    fun discardPhoto(uri: Uri) {
        File(photos, requireNotNull(uri.lastPathSegment)).delete()
    }

    fun save(draft: TrainerProfile): TrainerProfile {
        val previous = read()
        val source = draft.avatarUri
        val newAvatar = source?.takeIf { it != previous.avatarUri }?.let { newFile(avatars, ".image") }
        val saved = try {
            if (newAvatar != null) copyPhoto(requireNotNull(source).toUri(), newAvatar)
            draft.copy(avatarUri = newAvatar?.contentUri()?.toString() ?: source).also(::write)
        } catch (error: Exception) {
            newAvatar?.delete()
            throw error
        }
        if (saved.avatarUri != previous.avatarUri) {
            previous.avatarUri?.let { File(avatars, requireNotNull(it.toUri().lastPathSegment)).delete() }
        }
        return saved
    }

    private fun write(profile: TrainerProfile) {
        val json = JSONObject()
            .put("fullName", profile.fullName)
            .put("avatarUri", profile.avatarUri)
            .put("portfolioUrl", profile.portfolioUrl)
            .put("reminderTime", profile.reminderTime)
        val output = profileFile.startWrite()
        try {
            output.write(json.toString().encodeToByteArray())
            profileFile.finishWrite(output)
        } catch (error: IOException) {
            profileFile.failWrite(output)
            throw error
        }
    }

    private fun copyPhoto(source: Uri, destination: File) {
        val input = context.contentResolver.openInputStream(source) ?: throw IOException("Photo unavailable")
        input.use { stream ->
            destination.outputStream().use { output ->
                if (stream.copyTo(output) == 0L) throw IOException("Photo is empty")
            }
        }
    }

    private fun newFile(directory: File, suffix: String): File {
        directory.mkdirs()
        return File.createTempFile("photo-", suffix, directory)
    }

    private fun File.contentUri(): Uri = FileProvider.getUriForFile(context, "${context.packageName}.files", this)
}
