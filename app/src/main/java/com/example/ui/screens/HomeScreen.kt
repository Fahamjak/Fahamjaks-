package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CbtSettings
import com.example.data.ExamMode
import com.example.data.formatDuration
import com.example.ui.CbtUiState
import com.example.ui.components.SubjectDropdownSelector
import com.example.ui.theme.CbtTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
  state: CbtUiState,
  isDarkTheme: Boolean,
  onToggleDarkMode: () -> Unit,
  onSelectSubject: (String) -> Unit,
  onUpdateSettings: ((CbtSettings) -> CbtSettings) -> Unit,
  onStartMode: (ExamMode) -> Unit,
  onResumeSession: () -> Unit,
  onDiscardSession: () -> Unit,
  onExportJson: () -> Unit,
  onImportJson: () -> Unit,
  onResetAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CbtTheme.colors

  Box(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Hero header styled like an official CBT exam portal
      item {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(listOf(colors.heroStart, colors.heroEnd))
              )
              .statusBarsPadding()
              .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  modifier =
                    Modifier.size(44.dp)
                      .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.School,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                  )
                }
                Column {
                  Text(
                    text = stringResource(R.string.header_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                  )
                  Text(
                    text = stringResource(R.string.header_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                  )
                }
              }
              IconButton(
                onClick = onToggleDarkMode,
                modifier = Modifier.testTag("dark_mode_toggle"),
              ) {
                Icon(
                  imageVector =
                    if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                  contentDescription = stringResource(R.string.cd_dark_mode),
                  tint = Color.White,
                )
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              HeroStatPill("${state.bank.totalCount} Questions")
              HeroStatPill("${state.bank.subjects.size} Subjects")
              HeroStatPill("100% Offline")
            }
          }
        }
      }

      // Unfinished session resume banner
      val activeSession = state.session
      if (activeSession != null && !activeSession.done) {
        item {
          Card(
            modifier =
              Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("resume_session_card"),
            shape = RoundedCornerShape(12.dp),
            colors =
              CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.resume_session_title),
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                val answered = activeSession.answers.size
                val total = activeSession.ids.size
                Text(
                  text = "${activeSession.label} · $answered/$total answered",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
              }
              TextButton(
                onClick = onDiscardSession,
                modifier = Modifier.testTag("discard_session_button"),
              ) {
                Text(
                  text = stringResource(R.string.discard_button),
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              Button(
                onClick = onResumeSession,
                modifier = Modifier.heightIn(min = 48.dp).testTag("resume_session_button"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Text(stringResource(R.string.resume_button))
              }
            }
          }
        }
      }

      // Subject selector & 4 exam mode buttons
      item {
        Card(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            SubjectDropdownSelector(
              subjects = state.bank.subjects,
              selectedSubject = state.selectedSubject,
              countProvider = { state.bank.countForSubject(it) },
              onSelect = onSelectSubject,
              testTag = "home_subject_dropdown",
            )

            // 4 clear mode buttons
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ModeActionTile(
                  title = stringResource(R.string.mode_cross_mock),
                  subtitle = stringResource(R.string.mode_cross_mock_desc),
                  icon = Icons.Outlined.AutoAwesome,
                  primary = true,
                  onClick = { onStartMode(ExamMode.CROSS) },
                  testTag = "start_cross_mock_button",
                  modifier = Modifier.weight(1f),
                )
                ModeActionTile(
                  title = stringResource(R.string.mode_subject_mock),
                  subtitle = stringResource(R.string.mode_subject_mock_desc),
                  icon = Icons.Outlined.Quiz,
                  primary = true,
                  onClick = { onStartMode(ExamMode.SUBJECT) },
                  testTag = "start_subject_mock_button",
                  modifier = Modifier.weight(1f),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ModeActionTile(
                  title = stringResource(R.string.mode_practice),
                  subtitle = stringResource(R.string.mode_practice_desc),
                  icon = Icons.Outlined.MenuBook,
                  primary = false,
                  onClick = { onStartMode(ExamMode.PRACTICE) },
                  testTag = "start_practice_button",
                  modifier = Modifier.weight(1f),
                )
                ModeActionTile(
                  title = stringResource(R.string.mode_study),
                  subtitle = stringResource(R.string.mode_study_desc),
                  icon = Icons.Outlined.Style,
                  primary = false,
                  onClick = { onStartMode(ExamMode.STUDY) },
                  testTag = "start_study_button",
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      // Compact Exam Settings Card
      item {
        ExamSettingsCard(
          settings = state.settings,
          onUpdateSettings = onUpdateSettings,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
      }

      // Warning card listing banks below 60 questions (matches HTML #warn)
      val shortBanks = state.bank.shortSubjects
      if (shortBanks.isNotEmpty()) {
        item {
          Surface(
            modifier =
              Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("short_banks_warning"),
            shape = RoundedCornerShape(12.dp),
            color = colors.warningBg,
            border = BorderStroke(1.dp, colors.flagBorder),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.WarningAmber,
                  contentDescription = stringResource(R.string.cd_subject_warning),
                  tint = colors.warningFg,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = stringResource(R.string.banks_below_60_title),
                  style = MaterialTheme.typography.titleSmall,
                  color = colors.warningFg,
                )
              }
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                shortBanks.forEach { (subject, count) ->
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, colors.flagBorder.copy(alpha = 0.6f)),
                    modifier =
                      Modifier.clip(RoundedCornerShape(8.dp)).clickable { onSelectSubject(subject) },
                  ) {
                    Text(
                      text = "$subject: $count/60",
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.warningFg,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Recent Attempt History & Backup Actions
      item {
        Card(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = stringResource(R.string.cd_history_icon),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = stringResource(R.string.recent_attempts_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            if (state.history.isEmpty()) {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Text(
                  text = stringResource(R.string.no_attempts_yet),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(14.dp),
                  textAlign = TextAlign.Center,
                )
              }
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.history.takeLast(10).reversed().forEachIndexed { idx, rec ->
                  val pct = if (rec.total == 0) 0 else ((rec.right * 100.0) / rec.total).toInt()
                  val pass = pct >= 50
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                      Text(
                        text = rec.modeLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        text =
                          "${rec.dateLabel}${rec.spentSeconds?.let { " · ${formatDuration(it)}" } ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Surface(
                      shape = RoundedCornerShape(999.dp),
                      color = if (pass) colors.correctBg else colors.wrongBg,
                    ) {
                      Text(
                        text = "${rec.right}/${rec.total} ($pct%)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (pass) colors.correctFg else colors.wrongFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      )
                    }
                  }
                  if (idx == 9) Spacer(Modifier.height(0.dp))
                }
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier.heightIn(min = 48.dp).testTag("export_json_button"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.export_json))
              }
              OutlinedButton(
                onClick = onImportJson,
                modifier = Modifier.heightIn(min = 48.dp).testTag("import_json_button"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.import_json))
              }
              TextButton(
                onClick = onResetAll,
                modifier = Modifier.heightIn(min = 48.dp).testTag("reset_all_button"),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.wrongFg),
              ) {
                Icon(
                  Icons.Outlined.DeleteOutline,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.reset_all))
              }
            }
          }
        }
      }

      // Required footer disclaimer
      item {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 4.dp)
              .navigationBarsPadding(),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = stringResource(R.string.footer_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.footer_keyboard_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          )
        }
      }
    }
  }
}

@Composable
private fun HeroStatPill(text: String) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = Color.White.copy(alpha = 0.16f),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = Color.White,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun ModeActionTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  primary: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val bg =
    if (primary) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.surfaceVariant
  val fg =
    if (primary) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurface
  val subFg =
    if (primary) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
    else MaterialTheme.colorScheme.onSurfaceVariant
  val border =
    if (primary) BorderStroke(0.dp, Color.Transparent)
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

  Surface(
    modifier =
      modifier
        .heightIn(min = 96.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(12.dp),
    color = bg,
    border = border,
    tonalElevation = if (primary) 2.dp else 0.dp,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier =
          Modifier.size(32.dp)
            .background(
              if (primary) Color.White.copy(alpha = 0.18f)
              else MaterialTheme.colorScheme.primaryContainer,
              CircleShape,
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint =
            if (primary) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = fg,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = subFg,
      )
    }
  }
}

@Composable
private fun ExamSettingsCard(
  settings: CbtSettings,
  onUpdateSettings: ((CbtSettings) -> CbtSettings) -> Unit,
  modifier: Modifier = Modifier,
) {
  var timeText by remember(settings.timeLimitMinutes) {
    mutableStateOf(settings.timeLimitMinutes.toString())
  }

  Card(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Shuffle,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = stringResource(R.string.settings_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      // Time limit control (5-180 min)
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.time_limit_label),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = {
              onUpdateSettings { it.copy(timeLimitMinutes = (it.timeLimitMinutes - 5).coerceIn(5, 180)) }
            },
            modifier = Modifier.testTag("time_minus_button"),
          ) {
            Icon(Icons.Outlined.Remove, contentDescription = "Decrease time limit by 5 minutes")
          }
          OutlinedTextField(
            value = timeText,
            onValueChange = { raw ->
              val digits = raw.filter { it.isDigit() }.take(3)
              timeText = digits
              val parsed = digits.toIntOrNull()
              if (parsed != null && parsed in 5..180) {
                onUpdateSettings { it.copy(timeLimitMinutes = parsed) }
              }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.titleSmall.copy(textAlign = TextAlign.Center),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.width(68.dp).testTag("time_limit_input"),
          )
          IconButton(
            onClick = {
              onUpdateSettings { it.copy(timeLimitMinutes = (it.timeLimitMinutes + 5).coerceIn(5, 180)) }
            },
            modifier = Modifier.testTag("time_plus_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = "Increase time limit by 5 minutes")
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

      SettingToggleRow(
        label = stringResource(R.string.shuffle_options_label),
        checked = settings.shuffleOptions,
        onCheckedChange = { checked -> onUpdateSettings { it.copy(shuffleOptions = checked) } },
        testTag = "toggle_shuffle_options",
      )
      SettingToggleRow(
        label = stringResource(R.string.timed_practice_label),
        checked = settings.timedPractice,
        onCheckedChange = { checked -> onUpdateSettings { it.copy(timedPractice = checked) } },
        testTag = "toggle_timed_practice",
      )
      SettingToggleRow(
        label = stringResource(R.string.instant_feedback_label),
        checked = settings.instantFeedbackInMocks,
        onCheckedChange = { checked ->
          onUpdateSettings { it.copy(instantFeedbackInMocks = checked) }
        },
        testTag = "toggle_instant_feedback",
      )
      SettingToggleRow(
        label = stringResource(R.string.sound_label),
        checked = settings.soundEnabled,
        onCheckedChange = { checked -> onUpdateSettings { it.copy(soundEnabled = checked) } },
        testTag = "toggle_sound",
      )
    }
  }
}

@Composable
private fun SettingToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(8.dp))
        .clickable { onCheckedChange(!checked) }
        .padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f).padding(end = 12.dp),
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
