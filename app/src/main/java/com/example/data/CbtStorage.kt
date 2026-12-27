package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local offline storage compatible with the original HTML backup JSON format:
 *   { "cur": { mode, ids, opts, n, ans, flag, done, show, t0, fb, label, end, spent }, "hist": [ ... ] }
 */
class CbtStorage(context: Context) {

  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadSaveState(bank: QuestionBank): AppSaveState {
    val raw = prefs.getString(KEY_SAVE_STATE, null) ?: return AppSaveState()
    return decodeBackupJson(raw, bank) ?: AppSaveState()
  }

  fun saveState(state: AppSaveState) {
    prefs.edit().putString(KEY_SAVE_STATE, encodeBackupJson(state)).apply()
  }

  fun loadSettings(): CbtSettings {
    val darkOverride =
      when (prefs.getInt(KEY_DARK_OVERRIDE, -1)) {
        0 -> false
        1 -> true
        else -> null
      }
    return CbtSettings(
      timeLimitMinutes = prefs.getInt(KEY_TIME_LIMIT, 70).coerceIn(5, 180),
      shuffleOptions = prefs.getBoolean(KEY_SHUFFLE, true),
      timedPractice = prefs.getBoolean(KEY_TIMED_PRACTICE, false),
      instantFeedbackInMocks = prefs.getBoolean(KEY_INSTANT_FB_MOCKS, true),
      soundEnabled = prefs.getBoolean(KEY_SOUND, true),
      darkModeOverride = darkOverride,
    )
  }

  fun saveSettings(settings: CbtSettings) {
    val darkInt =
      when (settings.darkModeOverride) {
        false -> 0
        true -> 1
        null -> -1
      }
    prefs
      .edit()
      .putInt(KEY_TIME_LIMIT, settings.timeLimitMinutes.coerceIn(5, 180))
      .putBoolean(KEY_SHUFFLE, settings.shuffleOptions)
      .putBoolean(KEY_TIMED_PRACTICE, settings.timedPractice)
      .putBoolean(KEY_INSTANT_FB_MOCKS, settings.instantFeedbackInMocks)
      .putBoolean(KEY_SOUND, settings.soundEnabled)
      .putInt(KEY_DARK_OVERRIDE, darkInt)
      .apply()
  }

  fun clearAllProgress() {
    prefs.edit().remove(KEY_SAVE_STATE).apply()
  }

  companion object {
    private const val PREFS_NAME = "fj_katsina_cbt_prefs"
    private const val KEY_SAVE_STATE = "fj_katsina_cbt_v1"
    private const val KEY_TIME_LIMIT = "settings_time_limit"
    private const val KEY_SHUFFLE = "settings_shuffle"
    private const val KEY_TIMED_PRACTICE = "settings_timed_practice"
    private const val KEY_INSTANT_FB_MOCKS = "settings_instant_fb_mocks"
    private const val KEY_SOUND = "settings_sound"
    private const val KEY_DARK_OVERRIDE = "settings_dark_override"

    fun encodeBackupJson(state: AppSaveState): String {
      val root = JSONObject()
      val cur = state.current
      if (cur == null) {
        root.put("cur", JSONObject.NULL)
      } else {
        val cObj = JSONObject()
        cObj.put("mode", cur.mode.wireName)
        cObj.put("ids", JSONArray(cur.ids))
        val optsObj = JSONObject()
        cur.opts.forEach { (id, list) -> optsObj.put(id, JSONArray(list)) }
        cObj.put("opts", optsObj)
        cObj.put("n", cur.currentIndex)
        val ansObj = JSONObject()
        cur.answers.forEach { (id, value) -> ansObj.put(id, value) }
        cObj.put("ans", ansObj)
        val flagObj = JSONObject()
        cur.flags.forEach { (id, value) -> if (value) flagObj.put(id, true) }
        cObj.put("flag", flagObj)
        cObj.put("done", cur.done)
        cObj.put("show", cur.showAnswer)
        cObj.put("t0", cur.startedAtMs)
        cObj.put("fb", cur.instantFeedback)
        cObj.put("label", cur.label)
        cObj.put("end", cur.endsAtMs)
        if (cur.spentSeconds != null) {
          cObj.put("spent", cur.spentSeconds)
        }
        root.put("cur", cObj)
      }

      val histArray = JSONArray()
      state.history.forEach { rec ->
        val hObj = JSONObject()
        hObj.put("d", rec.dateLabel)
        hObj.put("r", rec.right)
        hObj.put("t", rec.total)
        hObj.put("m", rec.modeLabel)
        if (rec.spentSeconds != null) {
          hObj.put("s", rec.spentSeconds)
        }
        val ansObj = JSONObject()
        rec.answers.forEach { (id, value) -> ansObj.put(id, value) }
        hObj.put("ans", ansObj)
        histArray.put(hObj)
      }
      root.put("hist", histArray)
      return root.toString()
    }

    fun decodeBackupJson(raw: String, bank: QuestionBank): AppSaveState? {
      return try {
        val root = JSONObject(raw)
        val histArray = root.optJSONArray("hist") ?: return null

        val history = mutableListOf<AttemptRecord>()
        for (i in 0 until histArray.length()) {
          val hObj = histArray.optJSONObject(i) ?: continue
          val ansObj = hObj.optJSONObject("ans")
          val ansMap = mutableMapOf<String, String>()
          if (ansObj != null) {
            val keys = ansObj.keys()
            while (keys.hasNext()) {
              val k = keys.next()
              ansMap[k] = ansObj.optString(k, "")
            }
          }
          val spentVal = if (hObj.has("s") && !hObj.isNull("s")) hObj.optInt("s") else null
          history.add(
            AttemptRecord(
              dateLabel = hObj.optString("d", ""),
              right = hObj.optInt("r", 0),
              total = hObj.optInt("t", 0),
              modeLabel = hObj.optString("m", ""),
              spentSeconds = spentVal,
              answers = ansMap,
            )
          )
        }

        val current: ActiveSession? =
          if (!root.has("cur") || root.isNull("cur")) {
            null
          } else {
            val cObj = root.optJSONObject("cur")
            parseActiveSession(cObj, bank)
          }

        AppSaveState(current = current, history = history)
      } catch (_: Exception) {
        null
      }
    }

    private fun parseActiveSession(cObj: JSONObject?, bank: QuestionBank): ActiveSession? {
      if (cObj == null) return null
      val idsJson = cObj.optJSONArray("ids") ?: return null
      val optsObj = cObj.optJSONObject("opts") ?: return null
      val ansObj = cObj.optJSONObject("ans") ?: return null
      val flagObj = cObj.optJSONObject("flag") ?: return null

      val ids = mutableListOf<String>()
      for (i in 0 until idsJson.length()) {
        val id = idsJson.optString(i, "")
        if (id.isEmpty() || !bank.byId.containsKey(id) || !optsObj.has(id)) return null
        ids.add(id)
      }
      val n = cObj.optInt("n", 0)
      if (ids.isEmpty() || n !in ids.indices) return null

      val opts = mutableMapOf<String, List<String>>()
      for (id in ids) {
        val arr = optsObj.optJSONArray(id) ?: return null
        val list = List(arr.length()) { idx -> arr.optString(idx, "") }
        if (list.isEmpty()) return null
        opts[id] = list
      }

      val ans = mutableMapOf<String, String>()
      val ansKeys = ansObj.keys()
      while (ansKeys.hasNext()) {
        val k = ansKeys.next()
        val v = ansObj.optString(k, "")
        if (v.isNotEmpty()) ans[k] = v
      }

      val flags = mutableMapOf<String, Boolean>()
      val flagKeys = flagObj.keys()
      while (flagKeys.hasNext()) {
        val k = flagKeys.next()
        if (flagObj.optBoolean(k, false)) flags[k] = true
      }

      val mode = ExamMode.fromWire(cObj.optString("mode", "cross"))
      val fb =
        if (cObj.has("fb") && !cObj.isNull("fb")) {
          cObj.optBoolean("fb", true)
        } else {
          mode == ExamMode.PRACTICE || mode == ExamMode.STUDY
        }
      val spent = if (cObj.has("spent") && !cObj.isNull("spent")) cObj.optInt("spent") else null

      return ActiveSession(
        mode = mode,
        ids = ids,
        opts = opts,
        currentIndex = n,
        answers = ans,
        flags = flags,
        done = cObj.optBoolean("done", false),
        showAnswer = cObj.optBoolean("show", false),
        startedAtMs = cObj.optLong("t0", System.currentTimeMillis()),
        instantFeedback = fb,
        label = cObj.optString("label", mode.wireName),
        endsAtMs = cObj.optLong("end", 0L),
        spentSeconds = spent,
      )
    }
  }
}
