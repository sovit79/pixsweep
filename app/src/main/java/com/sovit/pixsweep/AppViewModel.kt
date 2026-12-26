package com.sovit.pixsweep

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sovit.pixsweep.analyze.Clusterer
import com.sovit.pixsweep.analyze.QueueItem
import com.sovit.pixsweep.data.PhotoDao
import com.sovit.pixsweep.data.PhotoRow
import com.sovit.pixsweep.data.PixSweepDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Category { SIMILAR, BLURRY, SCREENSHOTS, MONTH, GENERAL }

data class MonthBucket(val label: String, val count: Int, val bytes: Long)

data class Stats(
    val totalAnalyzed: Int = 0,
    val similarGroups: Int = 0,
    val similarPhotos: Int = 0,
    val similarBytes: Long = 0,
    val blurryCount: Int = 0,
    val blurryBytes: Long = 0,
    val screenshotCount: Int = 0,
    val screenshotBytes: Long = 0,
    val pendingCount: Int = 0,
    val pendingBytes: Long = 0,
    val generalCount: Int = 0,
    val generalBytes: Long = 0,
    val months: List<MonthBucket> = emptyList()
) {
    val reclaimableBytes: Long get() = similarBytes + blurryBytes + screenshotBytes
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val dao: PhotoDao = PixSweepDatabase.get(app).photoDao()

    val billing = BillingManager(app)

    val photos: StateFlow<List<PhotoRow>> = dao.observeAnalyzed()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val premium: StateFlow<Boolean> = billing.premium

    // ---- index progress (polled; cheap COUNT queries) ----
    private val _progress = MutableStateFlow<Pair<Int, Int>?>(null)
    val progress: StateFlow<Pair<Int, Int>?> = _progress.asStateFlow()

    init {
        billing.connect()
        viewModelScope.launch {
            while (true) {
                val total = dao.totalCount()
                val un = dao.unanalyzedCount()
                _progress.value = (total - un) to total
                delay(600)
            }
        }
    }

    // ---- stats ----
    val stats: StateFlow<Stats> = MutableStateFlow(Stats()).also { out ->
        viewModelScope.launch {
            photos.collect { rows ->
                out.value = computeStats(rows)
            }
        }
    }.asStateFlow()

    private suspend fun computeStats(rows: List<PhotoRow>): Stats =
        kotlinx.coroutines.withContext(Dispatchers.Default) {
            val candidates = rows.filter { !it.isReviewed && !it.isScreenshot }
            val groups = Clusterer.groupSimilar(candidates)
            val redundantPhotos = groups.flatMap { g -> g.sortedByDescending { p -> p.blurScore }.drop(1) }
            val blurry = candidates.filter { it.blurScore < BLUR_CUTOFF }
            val shots = rows.filter { !it.isReviewed && it.isScreenshot }
            val pending = rows.filter { it.pendingTrash }
            val monthMap = LinkedHashMap<String, IntArray>()
            val monthBytes = HashMap<String, Long>()
            for (r in rows) {
                if (r.isReviewed) continue
                val k = com.sovit.pixsweep.util.monthLabel(r.dateTaken)
                val arr = monthMap.getOrPut(k) { IntArray(1) }
                arr[0]++
                monthBytes[k] = (monthBytes[k] ?: 0L) + r.sizeBytes
            }
            Stats(
                totalAnalyzed = rows.size,
                similarGroups = groups.size,
                similarPhotos = redundantPhotos.size,
                similarBytes = redundantPhotos.sumOf { it.sizeBytes },
                blurryCount = blurry.size,
                blurryBytes = blurry.sumOf { it.sizeBytes },
                screenshotCount = shots.size,
                screenshotBytes = shots.sumOf { it.sizeBytes },
                pendingCount = pending.size,
                pendingBytes = pending.sumOf { it.sizeBytes },
                generalCount = rows.count { !it.isReviewed },
                generalBytes = rows.filter { !it.isReviewed }.sumOf { it.sizeBytes },
                months = monthMap.entries.sortedByDescending { it.key }
                    .map { MonthBucket(it.key, it.value[0], monthBytes[it.key] ?: 0L) }
            )
        }

    // ---- daily smart-group quota (free tier; premium unlimited) ----
    private val quotaPrefs = app.getSharedPreferences("pixsweep_quota", android.content.Context.MODE_PRIVATE)

    private fun today(): String = java.time.LocalDate.now().toString()

    /** Remaining free smart sessions (유사/흐린) today; premium -> Int.MAX. */
    fun smartQuotaLeft(): Int {
        if (premium.value) return Int.MAX_VALUE
        val day = quotaPrefs.getString("day", null)
        if (day != today()) return FREE_DAILY_GROUPS
        return quotaPrefs.getInt("left", FREE_DAILY_GROUPS)
    }

    /** True if the session may start now (consumes one quota for free users). */
    fun tryConsumeSmart(isSmartCategory: Boolean): Boolean {
        if (!isSmartCategory || premium.value) return true
        val left = smartQuotaLeft()
        if (left <= 0) return false
        quotaPrefs.edit().putString("day", today())
            .putInt("left", left - 1).apply()
        return true
    }

    /** Rewarded video watched -> +REWARD_GROUPS sessions today. */
    fun grantReward() {
        quotaPrefs.edit().putString("day", today())
            .putInt("left", smartQuotaLeft() + REWARD_GROUPS).apply()
    }

    // ---- swipe session ----
    private val _queue = MutableStateFlow<List<QueueItem>>(emptyList())
    val queue: StateFlow<List<QueueItem>> = _queue.asStateFlow()

    private val _undoStack = MutableStateFlow<List<Pair<Long, PhotoDecision>>>(emptyList())
    val sessionSavedBytes = MutableStateFlow(0L)
    val sessionSwipes = MutableStateFlow(0)

    data class PhotoDecision(val keep: Boolean, val previousPending: Boolean)

    fun buildQueue(category: Category, monthLabel: String? = null) {
        viewModelScope.launch(Dispatchers.Default) {
            val rows = photos.value
            val items: List<QueueItem> = when (category) {
                Category.SIMILAR -> {
                    val groups = Clusterer.groupSimilar(rows.filter { !it.isReviewed && !it.isScreenshot })
                    Clusterer.similarQueue(groups, limitPhotos = 30)
                }
                Category.BLURRY -> rows.filter {
                    !it.isReviewed && !it.isScreenshot && it.blurScore < BLUR_CUTOFF
                }.sortedBy { it.blurScore }.take(30).map { QueueItem(it) }
                Category.SCREENSHOTS -> rows.filter {
                    !it.isReviewed && it.isScreenshot
                }.sortedByDescending { it.dateTaken }.take(30).map { QueueItem(it) }
                Category.MONTH -> rows.filter {
                    !it.isReviewed && com.sovit.pixsweep.util.monthLabel(it.dateTaken) == monthLabel
                }.sortedByDescending { it.dateTaken }.take(30).map { QueueItem(it) }
                // 전체 사진 정리: every unreviewed photo, newest first, no session cap, no quota
                Category.GENERAL -> rows.filter { !it.isReviewed }
                    .sortedByDescending { it.dateTaken }.map { QueueItem(it) }
            }
            _queue.value = items
            _undoStack.value = emptyList()
            sessionSavedBytes.value = 0L
            sessionSwipes.value = 0
        }
    }

    fun current(): QueueItem? = _queue.value.firstOrNull()

    /** Left = to trash, Right = keep. */
    fun decide(keep: Boolean) {
        val item = current() ?: return
        viewModelScope.launch {
            val row = photos.value.firstOrNull { it.mediaId == item.photo.mediaId }
            dao.setDecision(item.photo.mediaId, reviewed = true, pending = !keep)
            if (!keep) sessionSavedBytes.value += item.photo.sizeBytes
            sessionSwipes.value += 1
            _undoStack.value = _undoStack.value + (item.photo.mediaId to PhotoDecision(keep, row?.pendingTrash ?: false))
            _queue.value = _queue.value.drop(1)
        }
    }

    fun undo() {
        viewModelScope.launch {
            val last = _undoStack.value.lastOrNull() ?: return@launch
            val (id, decision) = last
            val row = photos.value.firstOrNull { it.mediaId == id }
            dao.setDecision(id, reviewed = false, pending = decision.previousPending)
            if (!decision.keep) sessionSavedBytes.value -= (row?.sizeBytes ?: 0L)
            if (sessionSwipes.value > 0) sessionSwipes.value -= 1
            // re-insert at front in original order position
            val all = _queue.value
            _undoStack.value = _undoStack.value.dropLast(1)
            row?.let { r ->
                val restored = QueueItem(r.copy(isReviewed = false, pendingTrash = decision.previousPending))
                // place it back where it was in the full candidate list is complex; front is fine UX
                _queue.value = listOf(restored) + all
            }
        }
    }

    fun pendingUris(): List<android.net.Uri> =
        photos.value.filter { it.pendingTrash }.map { android.net.Uri.parse(it.contentUri) }

    /** After the user approves the system Trash dialog. */
    fun confirmTrashed() {
        viewModelScope.launch {
            val ids = photos.value.filter { it.pendingTrash }.map { it.mediaId }
            for (chunk in ids.chunked(PhotoDao.SAFE_BIND_CHUNK)) {
                dao.deleteByIds(chunk)
            }
        }
    }

    fun restoreFromTrash(mediaId: Long) {
        viewModelScope.launch { dao.setDecision(mediaId, reviewed = false, pending = false) }
    }

    companion object {
        const val BLUR_CUTOFF = 110f
        const val FREE_DAILY_GROUPS = 2
        const val REWARD_GROUPS = 10
    }
}
