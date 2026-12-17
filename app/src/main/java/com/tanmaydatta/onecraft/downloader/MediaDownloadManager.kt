package com.tanmaydatta.onecraft.downloader

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.tanmaydatta.onecraft.data.local.AudioFormatPref
import com.tanmaydatta.onecraft.data.local.FilenameTemplatePref
import com.tanmaydatta.onecraft.data.local.PreferredVideoFormatPref
import com.tanmaydatta.onecraft.data.local.VideoCodecPreference
import com.tanmaydatta.onecraft.data.local.YtDlpChannelPref
import com.tanmaydatta.onecraft.data.model.DownloadFormatPreset
import com.tanmaydatta.onecraft.data.model.DownloadTaskUi
import com.tanmaydatta.onecraft.data.model.JobStatus
import com.tanmaydatta.onecraft.data.model.Mp3BitrateOption
import com.tanmaydatta.onecraft.data.model.VideoContainerOption
import com.tanmaydatta.onecraft.data.repository.OneCraftRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class MediaDownloadManager(
    private val context: Context,
    @Suppress("unused") private val repository: OneCraftRepository
) {
    companion object {
        fun defaultHeightForPreset(preset: DownloadFormatPreset): Int = when (preset) {
            DownloadFormatPreset.VIDEO_MP4_4K -> 2160
            DownloadFormatPreset.VIDEO_MKV_HEVC,
            DownloadFormatPreset.VIDEO_MKV_AV1,
            DownloadFormatPreset.VIDEO_MKV_HIGH,
            DownloadFormatPreset.VIDEO_MP4_HIGH -> 1080
            DownloadFormatPreset.VIDEO_MP4_STANDARD -> 720
            DownloadFormatPreset.VIDEO_MP4_COMPACT -> 480
            else -> 1080
        }
    }

    private data class QueuedDownloadSpec(
        val taskId: String,
        val inputData: Data,
        val wifiOnly: Boolean,
        val initialName: String,
        val onCompleted: ((String) -> Unit)?,
        val onError: ((String) -> Unit)?
    )

    private val router = HybridExtractionRouter.getInstance(context)
    private val workManager by lazy { WorkManager.getInstance(context) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val workIdsByTaskId = ConcurrentHashMap<String, UUID>()
    private val observerJobs = ConcurrentHashMap<String, Job>()
    private val specsByTaskId = ConcurrentHashMap<String, QueuedDownloadSpec>()
    private val schedulerLock = Any()

    @Volatile
    private var maxConcurrentDownloads: Int = 2

    private val _downloads = MutableStateFlow<List<DownloadTaskUi>>(emptyList())
    val downloads: StateFlow<List<DownloadTaskUi>> = _downloads.asStateFlow()

    init {
        scope.launch {
            router.initializeEngines()
        }
    }

    fun setMaxConcurrentDownloads(limit: Int) {
        maxConcurrentDownloads = limit.coerceIn(1, 4)
        pumpQueue()
    }

    suspend fun getYtDlpVersionLabel(): String = router.ytDlpEngine.getVersionLabel()

    suspend fun updateYtDlp(
        channel: YtDlpChannelPref = YtDlpChannelPref.STABLE
    ): Result<String> = router.ytDlpEngine.updateYtDlp(channel)

    fun enqueueDownload(
        rawUrl: String,
        customTitle: String?,
        preset: DownloadFormatPreset,
        maxVideoHeightPx: Int? = null,
        wifiOnly: Boolean = false,
        restrictFilenames: Boolean = true,
        @Suppress("UNUSED_PARAMETER") splitSubfolders: Boolean = true,
        filenameTemplate: FilenameTemplatePref = FilenameTemplatePref.TITLE_ARTIST,
        preferredVideoFormat: PreferredVideoFormatPref = PreferredVideoFormatPref.QUALITY,
        preferredCodec: VideoCodecPreference = VideoCodecPreference.AUTO,
        videoContainer: VideoContainerOption = VideoContainerOption.MP4,
        audioFormat: AudioFormatPref = AudioFormatPref.NOT_SPECIFIED,
        mp3Bitrate: Mp3BitrateOption = Mp3BitrateOption.KBPS_320,
        embedMetadata: Boolean = true,
        embedSubtitles: Boolean = false,
        saveThumbnail: Boolean = true,
        customCommandFlags: String? = null,
        autoImportToLibrary: Boolean = true,
        onCompleted: ((String) -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ): Result<DownloadTaskUi> {
        val trimmed = rawUrl.trim()
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid URL"))
        if (uri.scheme != "http" && uri.scheme != "https") {
            return Result.failure(IllegalArgumentException("Enter a valid http:// or https:// media URL"))
        }
        if (wifiOnly && !isOnUnmeteredOrWifi()) {
            return Result.failure(IllegalArgumentException("Wi-Fi only downloads enabled in Settings"))
        }

        val initialName = customTitle?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
            ?: "OneCraft_${System.currentTimeMillis() / 1000}"

        val taskId = UUID.randomUUID().toString()
        val maxHeight = maxVideoHeightPx ?: defaultHeightForPreset(preset)
        val initialBadge = if (preset.isVideo) {
            "${if (preferredCodec != VideoCodecPreference.AUTO) "${preferredCodec.shortBadge} • " else ""}${videoContainer.ext.uppercase()}"
        } else {
            preset.extension.uppercase()
        }

        val pendingTask = DownloadTaskUi(
            id = taskId,
            downloadManagerId = System.currentTimeMillis(),
            url = trimmed,
            title = initialName,
            preset = preset,
            progress = 0.02f,
            status = JobStatus.QUEUED,
            engineLabel = if (HybridExtractionRouter.isDirectStreamUrl(trimmed)) "Direct" else "Hybrid",
            formatBadge = initialBadge
        )

        val inputData = Data.Builder()
            .putString(MediaDownloadWorker.KEY_TASK_ID, taskId)
            .putString(MediaDownloadWorker.KEY_URL, trimmed)
            .putString(MediaDownloadWorker.KEY_CUSTOM_TITLE, customTitle)
            .putString(MediaDownloadWorker.KEY_PRESET, preset.name)
            .putInt(MediaDownloadWorker.KEY_MAX_HEIGHT, maxHeight)
            .putString(MediaDownloadWorker.KEY_PREFERRED_VIDEO_FMT, preferredVideoFormat.name)
            .putString(MediaDownloadWorker.KEY_PREFERRED_CODEC, preferredCodec.name)
            .putString(MediaDownloadWorker.KEY_VIDEO_CONTAINER, videoContainer.name)
            .putString(MediaDownloadWorker.KEY_AUDIO_FORMAT, audioFormat.name)
            .putString(MediaDownloadWorker.KEY_MP3_BITRATE, mp3Bitrate.name)
            .putBoolean(MediaDownloadWorker.KEY_EMBED_METADATA, embedMetadata)
            .putBoolean(MediaDownloadWorker.KEY_EMBED_SUBS, embedSubtitles)
            .putBoolean(MediaDownloadWorker.KEY_SAVE_THUMB, saveThumbnail)
            .putBoolean(MediaDownloadWorker.KEY_RESTRICT_NAMES, restrictFilenames)
            .putString(MediaDownloadWorker.KEY_FILENAME_TEMPLATE, filenameTemplate.name)
            .putString(MediaDownloadWorker.KEY_CUSTOM_FLAGS, customCommandFlags)
            .putBoolean(MediaDownloadWorker.KEY_AUTO_IMPORT, autoImportToLibrary)
            .build()

        specsByTaskId[taskId] = QueuedDownloadSpec(
            taskId = taskId,
            inputData = inputData,
            wifiOnly = wifiOnly,
            initialName = initialName,
            onCompleted = onCompleted,
            onError = onError
        )
        _downloads.update { listOf(pendingTask) + it }
        pumpQueue()
        return Result.success(_downloads.value.firstOrNull { it.id == taskId } ?: pendingTask)
    }

    private fun pumpQueue() {
        synchronized(schedulerLock) {
            val activeCount = workIdsByTaskId.size
            val slotsAvailable = (maxConcurrentDownloads - activeCount).coerceAtLeast(0)
            if (slotsAvailable <= 0) return

            val nextQueued = _downloads.value
                .filter { it.status == JobStatus.QUEUED && !workIdsByTaskId.containsKey(it.id) }
                .asReversed() // FIFO order for queued items
                .take(slotsAvailable)

            nextQueued.forEach { task ->
                specsByTaskId[task.id]?.let { spec ->
                    startWorkerForSpec(spec)
                }
            }
        }
    }

    private fun startWorkerForSpec(spec: QueuedDownloadSpec) {
        val taskId = spec.taskId
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (spec.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<MediaDownloadWorker>()
            .setInputData(spec.inputData)
            .setConstraints(constraints)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .addTag("onecraft_dl_$taskId")
            .build()

        workIdsByTaskId[taskId] = workRequest.id
        _downloads.update { list ->
            list.map {
                if (it.id == taskId) it.copy(status = JobStatus.RUNNING, errorMessage = null) else it
            }
        }
        workManager.enqueue(workRequest)

        observerJobs.remove(taskId)?.cancel()
        val observer = scope.launch {
            workManager.getWorkInfoByIdFlow(workRequest.id).collect { info ->
                if (info == null) return@collect
                when (info.state) {
                    WorkInfo.State.ENQUEUED,
                    WorkInfo.State.BLOCKED -> {
                        val cur = _downloads.value.firstOrNull { it.id == taskId }
                        if (cur != null && cur.status != JobStatus.PAUSED) {
                            _downloads.update { list ->
                                list.map { if (it.id == taskId) it.copy(status = JobStatus.QUEUED) else it }
                            }
                        }
                    }
                    WorkInfo.State.RUNNING -> {
                        val cur = _downloads.value.firstOrNull { it.id == taskId }
                        if (cur?.status == JobStatus.PAUSED) return@collect
                        val p = info.progress.getFloat(MediaDownloadWorker.KEY_PROGRESS, 0.05f)
                        val speed = info.progress.getString(MediaDownloadWorker.KEY_SPEED)
                        val eta = info.progress.getString(MediaDownloadWorker.KEY_ETA)
                        val engine = info.progress.getString(MediaDownloadWorker.KEY_ENGINE)
                        val dlBytes = info.progress.getLong(MediaDownloadWorker.KEY_DOWNLOADED_BYTES, cur?.downloadedBytes ?: 0L)
                        val totBytes = info.progress.getLong(MediaDownloadWorker.KEY_TOTAL_BYTES, cur?.totalBytes ?: 0L)
                        _downloads.update { list ->
                            list.map {
                                if (it.id == taskId) {
                                    it.copy(
                                        status = JobStatus.RUNNING,
                                        progress = maxOf(it.progress, p).coerceIn(0.02f, 0.99f),
                                        speedLabel = speed ?: it.speedLabel,
                                        etaLabel = eta ?: it.etaLabel,
                                        engineLabel = engine ?: it.engineLabel,
                                        downloadedBytes = if (dlBytes > 0L) dlBytes else it.downloadedBytes,
                                        totalBytes = if (totBytes > 0L) totBytes else it.totalBytes
                                    )
                                } else it
                            }
                        }
                    }
                    WorkInfo.State.SUCCEEDED -> {
                        val finalTitle = info.outputData.getString(MediaDownloadWorker.KEY_TITLE) ?: spec.initialName
                        val outputUri = info.outputData.getString(MediaDownloadWorker.KEY_OUTPUT_URI)
                        val engine = info.outputData.getString(MediaDownloadWorker.KEY_ENGINE)
                        val badge = info.outputData.getString(MediaDownloadWorker.KEY_BADGE)
                        _downloads.update { list ->
                            list.map {
                                if (it.id == taskId) {
                                    it.copy(
                                        title = finalTitle,
                                        progress = 1f,
                                        status = JobStatus.COMPLETED,
                                        localUriString = outputUri,
                                        speedLabel = null,
                                        etaLabel = null,
                                        engineLabel = engine ?: it.engineLabel,
                                        formatBadge = badge ?: it.formatBadge
                                    )
                                } else it
                            }
                        }
                        spec.onCompleted?.invoke(finalTitle)
                        workIdsByTaskId.remove(taskId)
                        specsByTaskId.remove(taskId)
                        observerJobs.remove(taskId)?.cancel()
                        pumpQueue()
                    }
                    WorkInfo.State.FAILED,
                    WorkInfo.State.CANCELLED -> {
                        val rawErr = info.outputData.getString(MediaDownloadWorker.KEY_ERROR)
                        val wasPaused = router.isPaused(taskId) ||
                            rawErr.equals("Paused", ignoreCase = true) ||
                            _downloads.value.firstOrNull { it.id == taskId }?.status == JobStatus.PAUSED
                        if (wasPaused) {
                            _downloads.update { list ->
                                list.map {
                                    if (it.id == taskId) {
                                        it.copy(
                                            status = JobStatus.PAUSED,
                                            speedLabel = "Paused",
                                            etaLabel = null,
                                            errorMessage = null
                                        )
                                    } else it
                                }
                            }
                        } else {
                            val err = rawErr ?: if (info.state == WorkInfo.State.CANCELLED) "Download cancelled" else "Download failed"
                            _downloads.update { list ->
                                list.map {
                                    if (it.id == taskId) {
                                        it.copy(
                                            status = JobStatus.FAILED,
                                            progress = 0f,
                                            speedLabel = null,
                                            etaLabel = null,
                                            errorMessage = err
                                        )
                                    } else it
                                }
                            }
                            if (info.state == WorkInfo.State.FAILED) {
                                spec.onError?.invoke(err)
                            }
                        }
                        workIdsByTaskId.remove(taskId)
                        observerJobs.remove(taskId)?.cancel()
                        pumpQueue()
                    }
                }
            }
        }
        observerJobs[taskId] = observer
    }

    fun pauseTask(taskId: String) {
        val current = _downloads.value.firstOrNull { it.id == taskId } ?: return
        if (current.status != JobStatus.RUNNING && current.status != JobStatus.QUEUED) return
        _downloads.update { list ->
            list.map {
                if (it.id == taskId) {
                    it.copy(status = JobStatus.PAUSED, speedLabel = "Paused", etaLabel = null)
                } else it
            }
        }
        router.pause(taskId)
        workIdsByTaskId.remove(taskId)?.let { uuid ->
            runCatching { workManager.cancelWorkById(uuid) }
        }
        pumpQueue()
    }

    fun resumeTask(taskId: String) {
        val current = _downloads.value.firstOrNull { it.id == taskId } ?: return
        if (current.status != JobStatus.PAUSED && current.status != JobStatus.FAILED) return
        if (!specsByTaskId.containsKey(taskId)) return
        _downloads.update { list ->
            list.map {
                if (it.id == taskId) {
                    it.copy(status = JobStatus.QUEUED, speedLabel = "Queued", etaLabel = null, errorMessage = null)
                } else it
            }
        }
        pumpQueue()
    }

    fun pauseAll() {
        _downloads.value
            .filter { it.status == JobStatus.RUNNING || it.status == JobStatus.QUEUED }
            .forEach { pauseTask(it.id) }
    }

    fun resumeAll() {
        _downloads.value
            .filter { it.status == JobStatus.PAUSED }
            .forEach { resumeTask(it.id) }
    }

    fun dismissTask(taskId: String) {
        workIdsByTaskId.remove(taskId)?.let { uuid ->
            runCatching { workManager.cancelWorkById(uuid) }
        }
        router.cancel(taskId)
        specsByTaskId.remove(taskId)
        observerJobs.remove(taskId)?.cancel()
        runCatching {
            File(context.cacheDir, "dl_work/wm_$taskId").deleteRecursively()
        }
        _downloads.update { list -> list.filterNot { it.id == taskId } }
        pumpQueue()
    }

    private fun isOnUnmeteredOrWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}
