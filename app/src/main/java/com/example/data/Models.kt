package com.example.data

enum class ExamMode(val wireName: String) {
  CROSS("cross"),
  SUBJECT("subject"),
  PRACTICE("practice"),
  STUDY("study");

  companion object {
    fun fromWire(value: String?): ExamMode =
      entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: CROSS
  }
}

enum class AppScreen {
  HOME,
  EXAM,
  RESULTS,
}

enum class ReviewFilter {
  ALL,
  WRONG,
  CORRECT,
  FLAGGED,
}

data class Question(
  val text: String,
  val correctAnswer: String,
  val options: List<String>,
  val explanation: String,
  val subject: String,
)

data class QuestionBank(
  val subjects: List<String>,
  val byId: Map<String, Question>,
  val bySubject: Map<String, List<Question>>,
) {
  val totalCount: Int
    get() = byId.size

  fun countForSubject(subject: String): Int = bySubject[subject]?.size ?: 0

  val shortSubjects: List<Pair<String, Int>>
    get() = subjects.map { it to countForSubject(it) }.filter { it.second < 60 }
}

data class ActiveSession(
  val mode: ExamMode,
  val ids: List<String>,
  val opts: Map<String, List<String>>,
  val currentIndex: Int = 0,
  val answers: Map<String, String> = emptyMap(),
  val flags: Map<String, Boolean> = emptyMap(),
  val done: Boolean = false,
  val showAnswer: Boolean = false,
  val startedAtMs: Long = System.currentTimeMillis(),
  val instantFeedback: Boolean = true,
  val label: String = "",
  val endsAtMs: Long = 0L,
  val spentSeconds: Int? = null,
) {
  val currentQuestionId: String?
    get() = ids.getOrNull(currentIndex)

  fun isFeedbackActive(): Boolean = instantFeedback || mode == ExamMode.PRACTICE || mode == ExamMode.STUDY

  fun isQuestionRevealed(questionId: String, isCurrent: Boolean): Boolean =
    done || (isFeedbackActive() && answers.containsKey(questionId)) || (isCurrent && showAnswer)

  fun isCorrect(questionId: String, bank: QuestionBank): Boolean {
    val q = bank.byId[questionId] ?: return false
    return answers[questionId] == q.correctAnswer
  }

  fun singleSubjectOrNull(bank: QuestionBank): String? {
    if (mode == ExamMode.CROSS) return null
    val unique = ids.mapNotNull { bank.byId[it]?.subject }.distinct()
    return unique.singleOrNull()
  }
}

data class AttemptRecord(
  val dateLabel: String,
  val right: Int,
  val total: Int,
  val modeLabel: String,
  val spentSeconds: Int?,
  val answers: Map<String, String> = emptyMap(),
)

data class AppSaveState(
  val current: ActiveSession? = null,
  val history: List<AttemptRecord> = emptyList(),
)

data class CbtSettings(
  val timeLimitMinutes: Int = 70,
  val shuffleOptions: Boolean = true,
  val timedPractice: Boolean = false,
  val instantFeedbackInMocks: Boolean = true,
  val soundEnabled: Boolean = true,
  val darkModeOverride: Boolean? = null,
)

data class SessionStats(
  val right: Int,
  val wrong: Int,
  val unanswered: Int,
  val total: Int,
  val percent: Int,
)

data class SubjectBreakdown(
  val subject: String,
  val right: Int,
  val total: Int,
) {
  val percent: Int
    get() = if (total == 0) 0 else ((right * 100.0) / total).toInt().let {
      kotlin.math.round((right * 100.0) / total).toInt()
    }
}

fun formatDuration(seconds: Int?): String {
  if (seconds == null || seconds < 0) return "not recorded"
  val mins = seconds / 60
  val secs = seconds % 60
  return "${mins}m ${secs}s"
}

fun formatCountdown(seconds: Int): String {
  val clamped = seconds.coerceAtLeast(0)
  val mins = clamped / 60
  val secs = clamped % 60
  return "$mins:${secs.toString().padStart(2, '0')}"
}
