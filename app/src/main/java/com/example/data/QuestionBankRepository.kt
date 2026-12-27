package com.example.data

import android.content.Context
import org.json.JSONObject

class QuestionBankRepository {

  fun loadFromAssets(context: Context, assetName: String = "question_bank.json"): QuestionBank {
    val jsonText =
      context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
    return parseJson(jsonText)
  }

  fun parseJson(jsonText: String): QuestionBank {
    val root = JSONObject(jsonText)
    val subjectsArray = root.getJSONArray("subjects")
    val subjects = MutableList(subjectsArray.length()) { idx -> subjectsArray.getString(idx) }

    val questionsArray = root.getJSONArray("questions")
    val byId = LinkedHashMap<String, Question>(questionsArray.length())
    for (i in 0 until questionsArray.length()) {
      val item = questionsArray.getJSONObject(i)
      val qText = item.getString("q")
      val answer = item.getString("a")
      val optsJson = item.getJSONArray("o")
      val options = List(optsJson.length()) { idx -> optsJson.getString(idx) }
      val explanation = item.optString("x", "")
      val subject = item.getString("s")
      byId[qText] =
        Question(
          text = qText,
          correctAnswer = answer,
          options = options,
          explanation = explanation,
          subject = subject,
        )
    }

    val bySubject = LinkedHashMap<String, MutableList<Question>>()
    subjects.forEach { bySubject[it] = mutableListOf() }
    byId.values.forEach { q ->
      bySubject.getOrPut(q.subject) { mutableListOf() }.add(q)
      if (!subjects.contains(q.subject)) subjects.add(q.subject)
    }

    return QuestionBank(subjects = subjects, byId = byId, bySubject = bySubject)
  }

  /**
   * Parses the raw pipe-delimited question bank format directly:
   *   field 1: question
   *   field 2: correct answer
   *   fields 3-5: distractors
   *   field 6: explanation
   */
  fun parseRawBankText(raw: String): QuestionBank {
    val subjects = mutableListOf<String>()
    val byId = LinkedHashMap<String, Question>()
    var currentSubject = ""

    raw
      .trim()
      .lineSequence()
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .forEach { line ->
        if (line.startsWith("#")) {
          currentSubject = line.removePrefix("#").trim()
          if (currentSubject.isNotEmpty() && currentSubject !in subjects) {
            subjects.add(currentSubject)
          }
          return@forEach
        }
        val parts = line.split("|")
        if (parts.size >= 6) {
          val q = parts[0]
          val a = parts[1]
          val b = parts[2]
          val c = parts[3]
          val d = parts[4]
          val x = parts[5]
          byId[q] =
            Question(
              text = q,
              correctAnswer = a,
              options = listOf(a, b, c, d),
              explanation = x,
              subject = currentSubject,
            )
        }
      }

    val bySubject = LinkedHashMap<String, MutableList<Question>>()
    subjects.forEach { bySubject[it] = mutableListOf() }
    byId.values.forEach { q -> bySubject.getOrPut(q.subject) { mutableListOf() }.add(q) }

    return QuestionBank(subjects = subjects, byId = byId, bySubject = bySubject)
  }
}
