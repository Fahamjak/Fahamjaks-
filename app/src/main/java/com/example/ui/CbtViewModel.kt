package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveSession
import com.example.data.AppSaveState
import com.example.data.AppScreen
import com.example.data.AttemptRecord
import com.example.data.CbtSettings
import com.example.data.CbtStorage
import com.example.data.ExamMode
import com.example.data.QuestionBank
import com.example.data.QuestionBankRepository
import com.example.data.ReviewFilter
import com.example.data.SessionStats
import com.example.data.SoundHelper
import com.example.data.SubjectBreakdown
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CbtUiState(
  val isLoading: Boolean = true,
  val loadError: String? = null,
  val bank: QuestionBank = QuestionBank(emptyList(), emptyMap(), emptyMap()),
  val screen: AppScreen = AppScreen.HOME,
  val selectedSubject: String = "",
  val settings: CbtSettings = CbtSettings(),
  val session: ActiveSession? = null,
  val history: List<AttemptRecord> = emptyList(),
  val remainingSeconds: Int? = null,
  val reviewFilter: ReviewFilter = ReviewFilter.ALL,
  val showNavigatorSheet: Boolean = false,
  val pendingReplaceMode: ExamMode? = null,
  val pendingReplaceSubject: String? = null,
  val showSubmitDialog: Boolean = false,
  val showResetDialog: Boolean = false,
)

class CbtViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = QuestionBankRepository()
  private val storage = CbtStorage(application)
  private val soundHelper = SoundHelper()

  private val _uiState = MutableStateFlow(CbtUiState())
  val uiState: StateFlow<CbtUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val events: SharedFlow<String> = _events.asSharedFlow()

  private var timerJob: Job? = null

  init {
    loadInitialData()
  }

  private fun loadInitialData() {
    viewModelScope.launch {
      try {
        val loadedBank =
          withContext(Dispatchers.IO) { repository.loadFromAssets(getApplication()) }
        val loadedSettings = withContext(Dispatchers.IO) { storage.loadSettings() }
        val saved = withContext(Dispatchers.IO) { storage.loadSaveState(loadedBank) }
        val activeSingleSubject = saved.current?.singleSubjectOrNull(loadedBank)
        val initialSubject =
          activeSingleSubject?.takeIf { it in loadedBank.subjects }
            ?: loadedBank.subjects.firstOrNull().orEmpty()

        _uiState.value =
          CbtUiState(
            isLoading = false,
            bank = loadedBank,
            screen = AppScreen.HOME,
            selectedSubject = initialSubject,
            settings = loadedSettings,
            session = saved.current,
            history = saved.history,
            remainingSeconds = computeRemainingSeconds(saved.current),
          )
        startTimerLoop()
      } catch (e: Exception) {
        _uiState.value =
          CbtUiState(isLoading = false, loadError = e.localizedMessage ?: "Failed to load bank")
      }
    }
  }

  private fun startTimerLoop() {
    timerJob?.cancel()
    timerJob =
      viewModelScope.launch {
        while (true) {
          val state = _uiState.value
          val session = state.session
          if (session != null && !session.done && session.endsAtMs > 0L) {
            val rem = computeRemainingSeconds(session)
            if (rem != state.remainingSeconds) {
              _uiState.update { it.copy(remainingSeconds = rem) }
            }
            if (rem != null && rem <= 0) {
              submitSession(auto = true)
            }
          } else if (state.remainingSeconds != null) {
            _uiState.update { it.copy(remainingSeconds = null) }
          }
          delay(1000L)
        }
      }
  }

  private fun computeRemainingSeconds(session: ActiveSession?): Int? {
    if (session == null || session.done || session.endsAtMs <= 0L) return null
    val millisLeft = (session.endsAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
    return ceil(millisLeft / 1000.0).toInt()
  }

  private fun persist(session: ActiveSession?, history: List<AttemptRecord>) {
    viewModelScope.launch(Dispatchers.IO) {
      storage.saveState(AppSaveState(current = session, history = history))
    }
  }

  fun updateSettings(transform: (CbtSettings) -> CbtSettings) {
    val updated = transform(_uiState.value.settings)
    val clamped = updated.copy(timeLimitMinutes = updated.timeLimitMinutes.coerceIn(5, 180))
    _uiState.update { it.copy(settings = clamped) }
    viewModelScope.launch(Dispatchers.IO) { storage.saveSettings(clamped) }
  }

  fun toggleDarkMode(currentlyDark: Boolean) {
    updateSettings { it.copy(darkModeOverride = !currentlyDark) }
  }

  fun onSubjectSelected(subject: String, fromExamScreen: Boolean) {
    val state = _uiState.value
    if (subject == state.selectedSubject || subject !in state.bank.subjects) return
    val cur = state.session
    if (
      fromExamScreen &&
        cur != null &&
        !cur.done &&
        (cur.mode == ExamMode.SUBJECT || cur.mode == ExamMode.PRACTICE || cur.mode == ExamMode.STUDY)
    ) {
      _uiState.update {
        it.copy(pendingReplaceMode = cur.mode, pendingReplaceSubject = subject)
      }
    } else {
      _uiState.update { it.copy(selectedSubject = subject) }
    }
  }

  fun requestStartMode(mode: ExamMode) {
    val state = _uiState.value
    if (state.bank.totalCount == 0) return
    val cur = state.session
    if (cur != null && !cur.done) {
      _uiState.update {
        it.copy(pendingReplaceMode = mode, pendingReplaceSubject = state.selectedSubject)
      }
    } else {
      startSession(mode, state.selectedSubject)
    }
  }

  fun confirmReplaceSession() {
    val state = _uiState.value
    val mode = state.pendingReplaceMode ?: return
    val subject = state.pendingReplaceSubject ?: state.selectedSubject
    _uiState.update { it.copy(pendingReplaceMode = null, pendingReplaceSubject = null) }
    startSession(mode, subject)
  }

  fun cancelReplaceSession() {
    _uiState.update { it.copy(pendingReplaceMode = null, pendingReplaceSubject = null) }
  }

  private fun startSession(mode: ExamMode, subject: String) {
    val state = _uiState.value
    val bank = state.bank
    val settings = state.settings
    val ids = buildSessionIds(bank, mode, subject)
    if (ids.isEmpty()) return

    val opts = buildOptionsMap(bank, ids, settings.shuffleOptions)
    val mins = settings.timeLimitMinutes.coerceIn(5, 180)
    val now = System.currentTimeMillis()
    val timed = mode == ExamMode.CROSS || mode == ExamMode.SUBJECT || settings.timedPractice
    val endsAt = if (timed) now + mins * 60_000L else 0L
    val fb =
      mode == ExamMode.PRACTICE || mode == ExamMode.STUDY || settings.instantFeedbackInMocks
    val label =
      when (mode) {
        ExamMode.CROSS -> "Cross-subject mock"
        ExamMode.SUBJECT -> "$subject mock"
        ExamMode.PRACTICE -> "$subject practice"
        ExamMode.STUDY -> "$subject study"
      }

    val newSession =
      ActiveSession(
        mode = mode,
        ids = ids,
        opts = opts,
        currentIndex = 0,
        answers = emptyMap(),
        flags = emptyMap(),
        done = false,
        showAnswer = false,
        startedAtMs = now,
        instantFeedback = fb,
        label = label,
        endsAtMs = endsAt,
        spentSeconds = null,
      )

    _uiState.update {
      it.copy(
        selectedSubject = subject,
        session = newSession,
        screen = AppScreen.EXAM,
        reviewFilter = ReviewFilter.ALL,
        remainingSeconds = computeRemainingSeconds(newSession),
        showNavigatorSheet = false,
      )
    }
    persist(newSession, state.history)
  }

  fun resumeSession() {
    val cur = _uiState.value.session ?: return
    val targetScreen = if (cur.done) AppScreen.RESULTS else AppScreen.EXAM
    val rem = computeRemainingSeconds(cur)
    _uiState.update { it.copy(screen = targetScreen, remainingSeconds = rem) }
    if (!cur.done && rem != null && rem <= 0) {
      submitSession(auto = true)
    }
  }

  fun discardSession() {
    val history = _uiState.value.history
    _uiState.update {
      it.copy(session = null, remainingSeconds = null, screen = AppScreen.HOME)
    }
    persist(null, history)
  }

  fun openHome() {
    _uiState.update { it.copy(screen = AppScreen.HOME, showNavigatorSheet = false) }
  }

  fun openResults() {
    _uiState.update { it.copy(screen = AppScreen.RESULTS, showNavigatorSheet = false) }
  }

  fun openExamForReview() {
    if (_uiState.value.session != null) {
      _uiState.update { it.copy(screen = AppScreen.EXAM) }
    }
  }

  fun navigateTo(index: Int) {
    val state = _uiState.value
    val cur = state.session ?: return
    val target = index.coerceIn(0, (cur.ids.size - 1).coerceAtLeast(0))
    if (target == cur.currentIndex) {
      _uiState.update { it.copy(showNavigatorSheet = false) }
      return
    }
    val updated = cur.copy(currentIndex = target, showAnswer = false)
    _uiState.update { it.copy(session = updated, showNavigatorSheet = false) }
    persist(updated, state.history)
  }

  fun stepQuestion(delta: Int) {
    val cur = _uiState.value.session ?: return
    navigateTo(cur.currentIndex + delta)
  }

  fun selectOption(optionIndex: Int) {
    val state = _uiState.value
    val cur = state.session ?: return
    if (cur.done) return
    val qId = cur.currentQuestionId ?: return
    val options = cur.opts[qId] ?: return
    val chosen = options.getOrNull(optionIndex) ?: return

    // Lock answer if instant feedback is enabled and already answered or answer revealed
    if (cur.isFeedbackActive() && (cur.answers.containsKey(qId) || cur.showAnswer)) return

    if (cur.endsAtMs > 0L && System.currentTimeMillis() >= cur.endsAtMs) {
      submitSession(auto = true)
      return
    }

    val updatedAnswers = cur.answers.toMutableMap().apply { put(qId, chosen) }
    val updated = cur.copy(answers = updatedAnswers)
    _uiState.update { it.copy(session = updated) }
    persist(updated, state.history)

    if (cur.isFeedbackActive() && state.settings.soundEnabled) {
      val correct = state.bank.byId[qId]?.correctAnswer == chosen
      soundHelper.playFeedback(correct)
    }
  }

  fun toggleFlag() {
    val state = _uiState.value
    val cur = state.session ?: return
    val qId = cur.currentQuestionId ?: return
    val nextFlags = cur.flags.toMutableMap()
    val newValue = !(nextFlags[qId] ?: false)
    if (newValue) nextFlags[qId] = true else nextFlags.remove(qId)
    val updated = cur.copy(flags = nextFlags)
    _uiState.update { it.copy(session = updated) }
    persist(updated, state.history)
  }

  fun toggleShowAnswer() {
    val state = _uiState.value
    val cur = state.session ?: return
    if (cur.done || cur.mode != ExamMode.STUDY) return
    val updated = cur.copy(showAnswer = !cur.showAnswer)
    _uiState.update { it.copy(session = updated) }
    persist(updated, state.history)
  }

  fun setNavigatorSheetVisible(visible: Boolean) {
    _uiState.update { it.copy(showNavigatorSheet = visible) }
  }

  fun setReviewFilter(filter: ReviewFilter) {
    _uiState.update { it.copy(reviewFilter = filter) }
  }

  fun requestSubmit() {
    val cur = _uiState.value.session ?: return
    if (cur.done) {
      _uiState.update { it.copy(screen = AppScreen.RESULTS) }
      return
    }
    _uiState.update { it.copy(showSubmitDialog = true) }
  }

  fun dismissSubmitDialog() {
    _uiState.update { it.copy(showSubmitDialog = false) }
  }

  fun submitSession(auto: Boolean = false) {
    val state = _uiState.value
    val cur = state.session ?: return
    if (cur.done) return

    val now = System.currentTimeMillis()
    val endCap = if (cur.endsAtMs > 0L) min(now, cur.endsAtMs) else now
    val spent = ((endCap - cur.startedAtMs) / 1000.0).roundToInt().coerceAtLeast(0)
    val finished = cur.copy(done = true, showAnswer = false, spentSeconds = spent)
    val stats = computeStats(finished, state.bank)
    val formattedDate =
      DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(now))
    val record =
      AttemptRecord(
        dateLabel = formattedDate,
        right = stats.right,
        total = stats.total,
        modeLabel = finished.label.ifBlank { finished.mode.wireName },
        spentSeconds = spent,
        answers = finished.answers,
      )
    val newHistory = state.history + record

    _uiState.update {
      it.copy(
        session = finished,
        history = newHistory,
        screen = AppScreen.RESULTS,
        reviewFilter = ReviewFilter.ALL,
        showSubmitDialog = false,
        showNavigatorSheet = false,
        remainingSeconds = null,
      )
    }
    persist(finished, newHistory)
    if (auto) {
      _events.tryEmit("Time is up! Your exam has been submitted.")
    }
  }

  fun retryWrongAndSkipped() {
    val state = _uiState.value
    val cur = state.session ?: return
    val missedIds = cur.ids.filter { !cur.isCorrect(it, state.bank) }
    if (missedIds.isEmpty()) return

    val opts = buildOptionsMap(state.bank, missedIds, state.settings.shuffleOptions)
    val retrySession =
      ActiveSession(
        mode = ExamMode.PRACTICE,
        ids = missedIds,
        opts = opts,
        currentIndex = 0,
        answers = emptyMap(),
        flags = emptyMap(),
        done = false,
        showAnswer = false,
        startedAtMs = System.currentTimeMillis(),
        instantFeedback = true,
        label = "Retry wrong",
        endsAtMs = 0L,
        spentSeconds = null,
      )
    _uiState.update {
      it.copy(
        session = retrySession,
        screen = AppScreen.EXAM,
        reviewFilter = ReviewFilter.ALL,
        remainingSeconds = null,
      )
    }
    persist(retrySession, state.history)
  }

  fun buildBackupJson(): String {
    val state = _uiState.value
    return CbtStorage.encodeBackupJson(
      AppSaveState(current = state.session, history = state.history)
    )
  }

  fun importBackupJson(raw: String): Boolean {
    val bank = _uiState.value.bank
    val decoded = CbtStorage.decodeBackupJson(raw, bank) ?: return false
    val syncedSubject =
      decoded.current?.singleSubjectOrNull(bank)?.takeIf { it in bank.subjects }
        ?: _uiState.value.selectedSubject
    _uiState.update {
      it.copy(
        session = decoded.current,
        history = decoded.history,
        selectedSubject = syncedSubject,
        remainingSeconds = computeRemainingSeconds(decoded.current),
      )
    }
    persist(decoded.current, decoded.history)
    return true
  }

  fun requestResetAll() {
    _uiState.update { it.copy(showResetDialog = true) }
  }

  fun dismissResetDialog() {
    _uiState.update { it.copy(showResetDialog = false) }
  }

  fun confirmResetAll() {
    _uiState.update {
      it.copy(
        session = null,
        history = emptyList(),
        remainingSeconds = null,
        screen = AppScreen.HOME,
        showResetDialog = false,
      )
    }
    viewModelScope.launch(Dispatchers.IO) { storage.clearAllProgress() }
  }

  fun notifyMessage(message: String) {
    _events.tryEmit(message)
  }

  override fun onCleared() {
    super.onCleared()
    timerJob?.cancel()
    soundHelper.release()
  }

  companion object {
    fun buildSessionIds(bank: QuestionBank, mode: ExamMode, subject: String): List<String> {
      return if (mode == ExamMode.CROSS) {
        val grouped =
          bank.subjects.map { s -> bank.bySubject[s].orEmpty().map { it.text }.shuffled() }
        val picked = mutableListOf<String>()
        var round = 0
        while (picked.size < 60 && grouped.any { round < it.size }) {
          for (list in grouped) {
            if (round < list.size && picked.size < 60) {
              picked.add(list[round])
            }
          }
          round++
        }
        val subjectOrder = bank.subjects.withIndex().associate { it.value to it.index }
        picked.sortedBy { id -> subjectOrder[bank.byId[id]?.subject] ?: Int.MAX_VALUE }
      } else {
        val list = bank.bySubject[subject].orEmpty().map { it.text }.shuffled()
        if (mode == ExamMode.SUBJECT) list.take(60) else list
      }
    }

    fun buildOptionsMap(
      bank: QuestionBank,
      ids: List<String>,
      shuffle: Boolean,
    ): Map<String, List<String>> {
      return ids.associateWith { id ->
        val raw = bank.byId[id]?.options.orEmpty()
        if (shuffle) raw.shuffled() else raw
      }
    }

    fun computeStats(session: ActiveSession, bank: QuestionBank): SessionStats {
      val total = session.ids.size
      val answered = session.ids.count { session.answers.containsKey(it) }
      val right = session.ids.count { session.isCorrect(it, bank) }
      val wrong = answered - right
      val unanswered = total - answered
      val percent = if (total == 0) 0 else ((right * 100.0) / total).roundToInt()
      return SessionStats(
        right = right,
        wrong = wrong,
        unanswered = unanswered,
        total = total,
        percent = percent,
      )
    }

    fun computeSubjectBreakdowns(
      session: ActiveSession,
      bank: QuestionBank,
    ): List<SubjectBreakdown> {
      val map = LinkedHashMap<String, Pair<Int, Int>>()
      session.ids.forEach { id ->
        val subj = bank.byId[id]?.subject ?: return@forEach
        val prev = map[subj] ?: (0 to 0)
        val addRight = if (session.isCorrect(id, bank)) 1 else 0
        map[subj] = (prev.first + addRight) to (prev.second + 1)
      }
      return map.entries.map { (subj, pair) ->
        SubjectBreakdown(subject = subj, right = pair.first, total = pair.second)
      }
    }
  }
}
