package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExamMode
import com.example.ui.CbtUiState
import com.example.ui.CbtViewModel
import com.example.ui.components.BidiText
import com.example.ui.components.ExplanationBanner
import com.example.ui.components.OptionCard
import com.example.ui.components.QuestionNavigatorContent
import com.example.ui.components.SubjectDropdownSelector
import com.example.ui.components.TabularTimerChip
import com.example.ui.theme.CbtTheme
import com.example.ui.theme.TabularNumberStyle

private val OPTION_LETTERS = listOf("A", "B", "C", "D")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamScreen(
  state: CbtUiState,
  onBackHome: () -> Unit,
  onSelectSubject: (String) -> Unit,
  onSelectOption: (Int) -> Unit,
  onNavigateTo: (Int) -> Unit,
  onStepQuestion: (Int) -> Unit,
  onToggleFlag: () -> Unit,
  onToggleShowAnswer: () -> Unit,
  onSubmitOrViewResults: () -> Unit,
  onSetNavigatorSheetVisible: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val session = state.session ?: return
  val questionId = session.currentQuestionId ?: return
  val question = state.bank.byId[questionId] ?: return
  val options = session.opts[questionId] ?: question.options
  val userAnswer = session.answers[questionId]
  val isFlagged = session.flags[questionId] == true
  val feedbackOn = session.isFeedbackActive()
  val isRevealed = session.isQuestionRevealed(questionId, isCurrent = true)
  val stats = remember(session, state.bank) { CbtViewModel.computeStats(session, state.bank) }
  val colors = CbtTheme.colors
  val scrollState = rememberScrollState()

  val canSwitchSubject =
    !session.done &&
      (session.mode == ExamMode.SUBJECT ||
        session.mode == ExamMode.PRACTICE ||
        session.mode == ExamMode.STUDY)

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
  ) {
    // Sticky Top CBT Portal Bar
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 2.dp,
    ) {
      Column(modifier = Modifier.statusBarsPadding()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IconButton(
            onClick = onBackHome,
            modifier = Modifier.testTag("exam_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.cd_back_home),
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            if (canSwitchSubject) {
              SubjectDropdownSelector(
                subjects = state.bank.subjects,
                selectedSubject = session.singleSubjectOrNull(state.bank) ?: question.subject,
                countProvider = { state.bank.countForSubject(it) },
                onSelect = onSelectSubject,
                label = null,
                compact = true,
                testTag = "exam_subject_dropdown",
              )
            } else {
              Text(
                text = question.subject,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "Q ${session.currentIndex + 1} / ${stats.total}",
              style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("exam_progress_label"),
            )
          }

          state.remainingSeconds?.let { rem ->
            TabularTimerChip(remainingSeconds = rem)
          }

          Button(
            onClick = onSubmitOrViewResults,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("exam_submit_button"),
          ) {
            Text(
              text =
                if (session.done) stringResource(R.string.view_results_button)
                else stringResource(R.string.submit_button),
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
            )
          }
        }

        // Thin progress bar across session
        val progress =
          if (stats.total == 0) 0f
          else ((stats.right + stats.wrong).toFloat() / stats.total.toFloat()).coerceIn(0f, 1f)
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        // Sticky score strip when instant feedback or finished, else compact hidden-score indicator
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("exam_score_pill"),
          color =
            if (feedbackOn || session.done) MaterialTheme.colorScheme.surfaceVariant
            else MaterialTheme.colorScheme.surface,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            if (feedbackOn || session.done) {
              Text(
                text = "Score: ${stats.right}/${stats.total} (${stats.percent}%)",
                style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                  text = "Correct ${stats.right}",
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.correctFg,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Wrong ${stats.wrong}",
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.wrongFg,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Left ${stats.unanswered}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            } else {
              Text(
                text = stringResource(R.string.exam_mode_hidden_score),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "Answered ${stats.total - stats.unanswered} · Left ${stats.unanswered}",
                style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      }
    }

    // Adaptive content body: single pane on compact phones, split supporting pane on tablets
    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
      val showSidePanel = maxWidth >= 840.dp

      Row(modifier = Modifier.fillMaxSize()) {
        // Question + options scroll column
        Box(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier =
              Modifier.fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // Spacious Question Card
            Card(
              modifier = Modifier.fillMaxWidth().testTag("question_card"),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Text(
                      text = question.subject,
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                  if (isFlagged) {
                    Surface(
                      shape = RoundedCornerShape(999.dp),
                      color = colors.flagBg,
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Flag,
                          contentDescription = null,
                          tint = colors.flagFg,
                          modifier = Modifier.size(13.dp),
                        )
                        Text(
                          text = stringResource(R.string.legend_flagged),
                          style = MaterialTheme.typography.labelSmall,
                          color = colors.flagFg,
                        )
                      }
                    }
                  }
                }

                BidiText(
                  text = question.text,
                  style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }

            // 4 full-width option buttons (A-D)
            options.forEachIndexed { idx, optText ->
              val letter = OPTION_LETTERS.getOrElse(idx) { "${idx + 1}" }
              val optionLocked =
                session.done || (feedbackOn && (userAnswer != null || session.showAnswer))
              OptionCard(
                letter = letter,
                optionText = optText,
                isSelected = userAnswer == optText,
                isRevealed = isRevealed,
                isCorrectOption = optText == question.correctAnswer,
                enabled = !optionLocked,
                onClick = { onSelectOption(idx) },
              )
            }

            // Study / Flashcard Show/Hide Answer button
            if (session.mode == ExamMode.STUDY && !session.done && userAnswer == null) {
              OutlinedButton(
                onClick = onToggleShowAnswer,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("show_answer_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
              ) {
                Icon(
                  imageVector =
                    if (session.showAnswer) Icons.Outlined.VisibilityOff
                    else Icons.Outlined.Visibility,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text =
                    if (session.showAnswer) stringResource(R.string.hide_answer)
                    else stringResource(R.string.show_answer),
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }

            // Instant explanation card below options when revealed
            ExplanationBanner(
              visible = isRevealed,
              userAnswer = userAnswer,
              correctAnswer = question.correctAnswer,
              explanation = question.explanation,
            )

            // Disclaimer subtly tucked at bottom of exam scroll area
            Text(
              text = stringResource(R.string.footer_disclaimer),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
              modifier = Modifier.padding(top = 8.dp),
            )
          }
        }

        // Docked Question Navigator Side Panel on wide tablets/foldables
        if (showSidePanel) {
          Surface(
            modifier = Modifier.width(300.dp).fillMaxHeight(),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = stringResource(R.string.question_navigator_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              QuestionNavigatorContent(
                session = session,
                bank = state.bank,
                onSelectIndex = onNavigateTo,
                modifier = Modifier.fillMaxWidth().weight(1f),
              )
            }
          }
        }
      }
    }

    // Bottom Navigation Bar with navigationBarsPadding()
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 4.dp,
    ) {
      Column(modifier = Modifier.navigationBarsPadding()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { onStepQuestion(-1) },
            enabled = session.currentIndex > 0,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("exam_prev_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Text(stringResource(R.string.prev_button), maxLines = 1)
          }

          Surface(
            modifier = Modifier.heightIn(min = 48.dp).testTag("exam_flag_button"),
            shape = RoundedCornerShape(10.dp),
            color = if (isFlagged) colors.flagBg else MaterialTheme.colorScheme.surfaceVariant,
            border =
              BorderStroke(
                width = 1.dp,
                color = if (isFlagged) colors.flagBorder else MaterialTheme.colorScheme.outline,
              ),
            onClick = onToggleFlag,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = if (isFlagged) Icons.Rounded.Flag else Icons.Outlined.Flag,
                contentDescription = stringResource(R.string.cd_flag_question),
                tint = if (isFlagged) colors.flagFg else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text =
                  if (isFlagged) stringResource(R.string.unflag_button)
                  else stringResource(R.string.flag_button),
                style = MaterialTheme.typography.labelLarge,
                color = if (isFlagged) colors.flagFg else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
              )
            }
          }

          IconButton(
            onClick = { onSetNavigatorSheetVisible(true) },
            modifier = Modifier.testTag("exam_navigator_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.GridView,
              contentDescription = stringResource(R.string.cd_open_navigator),
              tint = MaterialTheme.colorScheme.primary,
            )
          }

          Button(
            onClick = { onStepQuestion(1) },
            enabled = session.currentIndex < stats.total - 1,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
              ),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("exam_next_button"),
          ) {
            Text(stringResource(R.string.next_button), maxLines = 1)
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }

  // Modal Bottom Sheet Question Navigator
  if (state.showNavigatorSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { onSetNavigatorSheetVisible(false) },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = stringResource(R.string.question_navigator_title),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${stats.total - stats.unanswered} of ${stats.total} answered",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = { onSetNavigatorSheetVisible(false) },
            modifier = Modifier.testTag("navigator_close_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = stringResource(R.string.cd_close),
            )
          }
        }

        QuestionNavigatorContent(
          session = session,
          bank = state.bank,
          onSelectIndex = onNavigateTo,
        )
      }
    }
  }
}
