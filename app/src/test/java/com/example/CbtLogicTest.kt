package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActiveSession
import com.example.data.AppSaveState
import com.example.data.AttemptRecord
import com.example.data.CbtStorage
import com.example.data.ExamMode
import com.example.data.QuestionBankRepository
import com.example.ui.CbtViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CbtLogicTest {

  private fun loadBank() =
    QuestionBankRepository().loadFromAssets(ApplicationProvider.getApplicationContext<Context>())

  @Test
  fun questionBankLoadsAll11SubjectsAnd968Questions() {
    val bank = loadBank()
    assertEquals(11, bank.subjects.size)
    assertEquals(968, bank.totalCount)
    assertEquals(60, bank.countForSubject("Basic Technology"))
    assertEquals(9, bank.countForSubject("Pedagogy & Classroom Management"))
    assertEquals(9, bank.countForSubject("Early Childhood (ECCDE)"))
    assertEquals(109, bank.countForSubject("Islamic Studies"))
    assertEquals(109, bank.countForSubject("Hausa Language & Culture"))
    assertEquals(3, bank.countForSubject("English Language"))
    assertEquals(260, bank.countForSubject("Mathematics"))
    assertEquals(9, bank.countForSubject("General Knowledge & CBT Rules"))
    assertEquals(200, bank.countForSubject("Chemistry"))
    assertEquals(100, bank.countForSubject("Physics"))
    assertEquals(100, bank.countForSubject("Technical Studies"))
  }

  @Test
  fun unicodeHausaArabicAndMathSymbolsArePreserved() {
    val bank = loadBank()
    val iqlab =
      bank.byId["In Tajwid, Iqlab occurs when nun sakinah or tanwin is followed by"]
    assertNotNull(iqlab)
    assertEquals("ب", iqlab!!.correctAnswer)

    val idgham = bank.byId["Which set lists the letters of Idgham?"]
    assertNotNull(idgham)
    assertEquals("ي ر م ل و ن", idgham!!.correctAnswer)
    assertTrue(idgham.explanation.contains("يَرْمُلُونَ"))

    val hausa = bank.byId["Wanne rukuni ne na haruffa masu lanƙwasa?"]
    assertNotNull(hausa)
    assertEquals("ɓ ɗ ƙ", hausa!!.correctAnswer)

    val chem = bank.byId["Avogadro's number is approximately"]
    assertNotNull(chem)
    assertEquals("6.02 × 10²³", chem!!.correctAnswer)
  }

  @Test
  fun crossSubjectMockBuilds60BalancedQuestions() {
    val bank = loadBank()
    val ids = CbtViewModel.buildSessionIds(bank, ExamMode.CROSS, "")
    assertEquals(60, ids.size)
    assertEquals(60, ids.distinct().size)
    val coveredSubjects = ids.mapNotNull { bank.byId[it]?.subject }.toSet()
    assertEquals(11, coveredSubjects.size)
  }

  @Test
  fun backupJsonRoundTripsAndRejectsInvalidInput() {
    val bank = loadBank()
    val ids = bank.bySubject["English Language"]!!.map { it.text }
    val opts = ids.associateWith { bank.byId[it]!!.options }
    val session =
      ActiveSession(
        mode = ExamMode.PRACTICE,
        ids = ids,
        opts = opts,
        currentIndex = 1,
        answers = mapOf(ids[0] to bank.byId[ids[0]]!!.correctAnswer),
        flags = mapOf(ids[1] to true),
        done = false,
        showAnswer = false,
        startedAtMs = 1_700_000_000_000L,
        instantFeedback = true,
        label = "English Language practice",
        endsAtMs = 0L,
        spentSeconds = null,
      )
    val state =
      AppSaveState(
        current = session,
        history =
          listOf(
            AttemptRecord(
              dateLabel = "25 Dec 2026, 17:00",
              right = 2,
              total = 3,
              modeLabel = "English Language practice",
              spentSeconds = 45,
              answers = session.answers,
            )
          ),
      )

    val encoded = CbtStorage.encodeBackupJson(state)
    val decoded = CbtStorage.decodeBackupJson(encoded, bank)
    assertNotNull(decoded)
    assertEquals(1, decoded!!.history.size)
    assertEquals(2, decoded.history[0].right)
    assertEquals(45, decoded.history[0].spentSeconds)
    assertNotNull(decoded.current)
    assertEquals(1, decoded.current!!.currentIndex)
    assertEquals(true, decoded.current!!.flags[ids[1]])

    assertNull(CbtStorage.decodeBackupJson("{bad json", bank))
    assertNull(CbtStorage.decodeBackupJson("{\"cur\":null}", bank))
  }

  @Test
  fun rawBankParserFollowsFieldRule() {
    val raw =
      """
      #Sample
      Q1?|Right|Wrong1|Wrong2|Wrong3|Because reason.
      """.trimIndent()
    val bank = QuestionBankRepository().parseRawBankText(raw)
    val q = bank.byId["Q1?"]
    assertNotNull(q)
    assertEquals("Right", q!!.correctAnswer)
    assertEquals(listOf("Right", "Wrong1", "Wrong2", "Wrong3"), q.options)
    assertEquals("Because reason.", q.explanation)
    assertEquals("Sample", q.subject)
  }
}
