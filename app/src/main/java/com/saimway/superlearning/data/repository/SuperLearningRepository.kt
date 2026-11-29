package com.saimway.superlearning.data.repository

import android.content.Context
import com.saimway.superlearning.data.model.ChallengeTier
import com.saimway.superlearning.data.model.ChapterSpec
import com.saimway.superlearning.data.model.CurriculumCatalog
import com.saimway.superlearning.data.model.LectureSpec
import com.saimway.superlearning.data.model.SavedAppState
import com.saimway.superlearning.domain.GameNotice
import com.saimway.superlearning.domain.GameStateReducer
import com.saimway.superlearning.domain.ReducerOutcome
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

data class SuperLearningSnapshot(
    val catalog: CurriculumCatalog,
    val appState: SavedAppState,
    val isLoaded: Boolean = false,
)

class SuperLearningRepository(private val appContext: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        encodeDefaults = true
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateMutex = Mutex()

    private val stateFile = File(appContext.filesDir, "superlearning_state_v1.json")
    private val remoteCatalogFile = File(appContext.filesDir, "curriculum_override.json")

    private val _snapshot = MutableStateFlow(
        SuperLearningSnapshot(
            catalog = CurriculumCatalog(version = 1, syllabusName = "HSC 28", chapters = emptyList()),
            appState = SavedAppState(),
            isLoaded = false,
        ),
    )
    val snapshot: StateFlow<SuperLearningSnapshot> = _snapshot.asStateFlow()

    private val _notices = MutableSharedFlow<GameNotice>(extraBufferCapacity = 16)
    val notices: SharedFlow<GameNotice> = _notices.asSharedFlow()

    init {
        scope.launch {
            loadInitialData()
        }
    }

    private suspend fun loadInitialData() {
        stateMutex.withLock {
            val catalog = loadCatalogFromDisk()
            val rawState = loadStateFromDisk()
            val evaluated = GameStateReducer.evaluateTimeTicks(
                state = rawState,
                catalog = catalog,
                nowMs = System.currentTimeMillis(),
                todayEpochDay = LocalDate.now().toEpochDay(),
            )
            saveStateToDisk(evaluated.state)
            _snapshot.value = SuperLearningSnapshot(
                catalog = catalog,
                appState = evaluated.state,
                isLoaded = true,
            )
            evaluated.notices.forEach { _notices.tryEmit(it) }
        }
    }

    private fun loadCatalogFromDisk(): CurriculumCatalog {
        if (remoteCatalogFile.exists()) {
            runCatching {
                return json.decodeFromString<CurriculumCatalog>(remoteCatalogFile.readText())
            }
        }
        val bundled = appContext.assets.open("curriculum.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(bundled)
    }

    private fun loadStateFromDisk(): SavedAppState {
        if (!stateFile.exists()) return SavedAppState()
        return runCatching {
            json.decodeFromString<SavedAppState>(stateFile.readText())
        }.getOrElse { SavedAppState() }
    }

    private fun saveStateToDisk(state: SavedAppState) {
        val temp = File(appContext.filesDir, "superlearning_state_v1.tmp")
        temp.writeText(json.encodeToString(SavedAppState.serializer(), state))
        if (!temp.renameTo(stateFile)) {
            stateFile.writeText(temp.readText())
            temp.delete()
        }
    }

    private suspend fun mutateState(block: (SavedAppState, CurriculumCatalog) -> ReducerOutcome) {
        stateMutex.withLock {
            val current = _snapshot.value
            val outcome = block(current.appState, current.catalog)
            if (outcome.state != current.appState) {
                saveStateToDisk(outcome.state)
                _snapshot.value = current.copy(appState = outcome.state)
            }
            outcome.notices.forEach { _notices.tryEmit(it) }
        }
    }

    fun evaluateDeadlines() {
        scope.launch {
            mutateState { state, catalog ->
                GameStateReducer.evaluateTimeTicks(
                    state = state,
                    catalog = catalog,
                    nowMs = System.currentTimeMillis(),
                    todayEpochDay = LocalDate.now().toEpochDay(),
                )
            }
        }
    }

    fun acceptChapterChallenge(chapter: ChapterSpec, tier: ChallengeTier) {
        scope.launch {
            mutateState { state, _ ->
                GameStateReducer.acceptChapterChallenge(
                    state = state,
                    chapter = chapter,
                    tier = tier,
                    nowMs = System.currentTimeMillis(),
                )
            }
        }
    }

    fun applyTimeWarp(chapter: ChapterSpec) {
        scope.launch {
            mutateState { state, _ ->
                GameStateReducer.applyTimeWarp(state, chapter)
            }
        }
    }

    fun attachDriveLink(lectureId: String, rawInput: String) {
        scope.launch {
            mutateState { state, _ ->
                GameStateReducer.attachDriveLink(state, lectureId, rawInput)
            }
        }
    }

    fun saveLectureNotes(lectureId: String, notes: String) {
        scope.launch {
            mutateState { state, _ ->
                ReducerOutcome(GameStateReducer.saveLectureNotes(state, lectureId, notes))
            }
        }
    }

    fun addCustomLecture(
        chapter: ChapterSpec,
        title: String,
        durationMinutes: Int,
        driveInput: String,
    ) {
        scope.launch {
            mutateState { state, _ ->
                GameStateReducer.addCustomLecture(
                    state = state,
                    chapter = chapter,
                    title = title,
                    durationMinutes = durationMinutes,
                    driveInput = driveInput,
                )
            }
        }
    }

    fun consumeArmorPiercer(onResult: (Boolean) -> Unit) {
        scope.launch {
            var consumed = false
            mutateState { state, _ ->
                val out = GameStateReducer.consumeArmorPiercer(state)
                consumed = out.state.profile.armorPiercers < state.profile.armorPiercers
                out
            }
            withContext(Dispatchers.Main) {
                onResult(consumed)
            }
        }
    }

    fun submitLectureQuiz(
        chapter: ChapterSpec,
        lecture: LectureSpec,
        correctCount: Int,
        totalCount: Int,
        sprintBeat: Boolean,
    ) {
        scope.launch {
            mutateState { state, _ ->
                GameStateReducer.submitLectureQuiz(
                    state = state,
                    chapter = chapter,
                    lecture = lecture,
                    correctCount = correctCount,
                    totalCount = totalCount,
                    sprintBeat = sprintBeat,
                    nowMs = System.currentTimeMillis(),
                    todayEpochDay = LocalDate.now().toEpochDay(),
                )
            }
        }
    }

    fun completeAmbushQuiz(chapter: ChapterSpec, passed: Boolean) {
        scope.launch {
            mutateState { state, _ ->
                GameStateReducer.completeAmbushQuiz(
                    state = state,
                    chapter = chapter,
                    passed = passed,
                    nowMs = System.currentTimeMillis(),
                    todayEpochDay = LocalDate.now().toEpochDay(),
                )
            }
        }
    }

    fun buyOrEquipStoreItem(itemId: String) {
        scope.launch {
            mutateState { state, _ ->
                GameStateReducer.buyOrEquipStoreItem(
                    state = state,
                    itemId = itemId,
                    nowMs = System.currentTimeMillis(),
                )
            }
        }
    }

    fun syncRemoteCurriculum(url: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("https://")) {
            _notices.tryEmit(GameNotice.InfoToast("Provide a valid https:// raw JSON URL.", isWarning = true))
            return
        }
        scope.launch {
            val result = runCatching {
                val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    requestMethod = "GET"
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val parsed = json.decodeFromString<CurriculumCatalog>(text)
                require(parsed.chapters.isNotEmpty()) { "Catalog has no chapters" }
                remoteCatalogFile.writeText(text)
                parsed
            }
            result.onSuccess { newCatalog ->
                stateMutex.withLock {
                    val cur = _snapshot.value
                    val updatedState = cur.appState.copy(
                        profile = cur.appState.profile.copy(remoteCurriculumUrl = cleanUrl),
                    )
                    saveStateToDisk(updatedState)
                    _snapshot.value = cur.copy(catalog = newCatalog, appState = updatedState)
                }
                _notices.tryEmit(GameNotice.InfoToast("Synced ${newCatalog.chapters.size} chapters!"))
            }.onFailure { err ->
                _notices.tryEmit(
                    GameNotice.InfoToast(
                        message = "Sync failed: ${err.message ?: "Network error"}",
                        isWarning = true,
                    ),
                )
            }
        }
    }

    fun exportProgressSnapshot(): String {
        val pretty = Json {
            prettyPrint = true
            encodeDefaults = true
        }
        return pretty.encodeToString(SavedAppState.serializer(), _snapshot.value.appState)
    }
}
