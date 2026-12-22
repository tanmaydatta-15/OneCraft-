package com.tanmaydatta.onecraft.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

fun isYouTubeId(value: String?): Boolean =
    !value.isNullOrBlank() && value.length == 11 && value.all { it.isLetterOrDigit() || it == '_' || it == '-' }

object Pills {
    enum class Kind { INFO, DONE, ERROR }

    @Immutable
    data class Pill(
        val id: Long,
        val text: String,
        val kind: Kind = Kind.INFO,
        val action: String? = null,
        val onAction: (() -> Unit)? = null,
        val durationMs: Long = 2800L,
    )

    private var nextId = 1L
    private val _posted = kotlinx.coroutines.flow.MutableSharedFlow<Pill>(extraBufferCapacity = 16)
    val posted: kotlinx.coroutines.flow.SharedFlow<Pill> = _posted

    fun info(text: String, @Suppress("UNUSED_PARAMETER") context: Context? = null) {
        _posted.tryEmit(Pill(nextId++, text, Kind.INFO))
    }

    fun done(text: String, @Suppress("UNUSED_PARAMETER") context: Context? = null) {
        _posted.tryEmit(Pill(nextId++, text, Kind.DONE))
    }

    fun error(text: String, @Suppress("UNUSED_PARAMETER") context: Context? = null) {
        _posted.tryEmit(Pill(nextId++, text, Kind.ERROR))
    }

    fun withAction(text: String, actionLabel: String, onAction: () -> Unit) {
        _posted.tryEmit(Pill(nextId++, text, Kind.INFO, actionLabel, onAction))
    }

    fun dismiss(@Suppress("UNUSED_PARAMETER") id: Long? = null) = Unit
}

object UpdateCheck {
    @Immutable
    data class UpdateInfo(val version: String = "", val url: String = "")

    private val _available = MutableStateFlow<UpdateInfo?>(null)
    val available: StateFlow<UpdateInfo?> = _available.asStateFlow()

    private val _pending = MutableStateFlow<UpdateInfo?>(null)
    val pending: StateFlow<UpdateInfo?> = _pending.asStateFlow()

    private val _hasUpdate = MutableStateFlow(false)
    val hasUpdate: StateFlow<Boolean> = _hasUpdate.asStateFlow()

    fun setAvailable(version: String?, url: String = "") {
        val info = version?.let { UpdateInfo(it, url) }
        _available.value = info
        _pending.value = info
        _hasUpdate.value = !version.isNullOrBlank()
    }
}

object Ringtones {
    enum class Kind(val label: String) {
        RINGTONE("Ringtone"),
        NOTIFICATION("Notification"),
        ALARM("Alarm"),
    }

    val needsStoragePermission: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    fun allowed(context: Context): Boolean = Settings.System.canWrite(context)

    fun canUse(@Suppress("UNUSED_PARAMETER") song: Song): Boolean = false

    suspend fun set(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") song: Song,
        @Suppress("UNUSED_PARAMETER") kind: Kind,
    ): Unit = throw UnsupportedOperationException("Ringtone export is wired in Batch 2")

    fun canWriteSettings(context: Context): Boolean = Settings.System.canWrite(context)

    fun askWriteSettings(context: Context) {
        runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}

@Immutable
data class CollectionResult(
    val songs: List<Song> = emptyList(),
)

@Immutable
data class ArtistSummary(
    val id: String = "",
    val name: String = "",
    val thumbnailUrl: String? = null,
)

object MusicRepository {
    suspend fun collection(@Suppress("UNUSED_PARAMETER") id: String): CollectionResult = CollectionResult()
    suspend fun artistIdFor(@Suppress("UNUSED_PARAMETER") song: Song, @Suppress("UNUSED_PARAMETER") name: String): String? = null
    suspend fun artist(@Suppress("UNUSED_PARAMETER") id: String): ArtistSummary = ArtistSummary(id = id)
    fun refreshHomeRecommendations() = Unit
}
