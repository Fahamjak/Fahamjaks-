package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ActiveSession
import com.example.data.QuestionBank
import com.example.data.formatCountdown
import com.example.ui.theme.CbtTheme
import com.example.ui.theme.TabularNumberStyle

private val ArabicBlockRegex = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")

fun containsArabic(text: String): Boolean = ArabicBlockRegex.containsMatchIn(text)

/**
 * dir="auto" equivalent for Jetpack Compose: automatically handles RTL Arabic script
 * in Islamic Studies while preserving LTR Hausa (ɓ, ɗ, ƙ), Maths, and Chemistry notation.
 */
@Composable
fun BidiText(
  text: String,
  modifier: Modifier = Modifier,
  style: TextStyle = MaterialTheme.typography.bodyLarge,
  color: Color = MaterialTheme.colorScheme.onSurface,
  fontWeight: FontWeight? = null,
) {
  val hasArabic = remember(text) { containsArabic(text) }
  val firstStrongIsRtl =
    remember(text) {
      val firstLetter = text.firstOrNull { it.isLetter() }
      firstLetter != null &&
        Character.getDirectionality(firstLetter) in
          setOf(
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
          )
    }
  Text(
    text = text,
    modifier = modifier,
    style = style.copy(textDirection = TextDirection.Content),
    color = color,
    fontWeight = fontWeight,
    textAlign = if (firstStrongIsRtl) TextAlign.End else TextAlign.Start,
    lineHeight = if (hasArabic) (style.lineHeight.value.coerceAtLeast(style.fontSize.value * 1.45f)).sp else style.lineHeight,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDropdownSelector(
  subjects: List<String>,
  selectedSubject: String,
  countProvider: (String) -> Int,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  label: String? = stringResource(R.string.subject_label),
  compact: Boolean = false,
  testTag: String = "subject_dropdown",
) {
  var expanded by remember { mutableStateOf(false) }
  val selectedCount = countProvider(selectedSubject)
  val isShort = selectedCount in 1..59

  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { expanded = !expanded },
    modifier = modifier,
  ) {
    if (compact) {
      Surface(
        modifier =
          Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = selectedSubject,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
        }
      }
    } else {
      OutlinedTextField(
        value = "$selectedSubject ($selectedCount Qs)",
        onValueChange = {},
        readOnly = true,
        singleLine = true,
        label = label?.let { { Text(it) } },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        supportingText =
          if (isShort) {
            {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.WarningAmber,
                  contentDescription = stringResource(R.string.cd_subject_warning),
                  tint = CbtTheme.colors.warningFg,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = "Bank has $selectedCount/60 questions (fewer than a full 60-Q mock)",
                  color = CbtTheme.colors.warningFg,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          } else null,
        shape = RoundedCornerShape(12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            .testTag(testTag),
      )
    }

    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
    ) {
      subjects.forEach { subject ->
        val count = countProvider(subject)
        val short = count < 60
        val isSelected = subject == selectedSubject
        DropdownMenuItem(
          text = {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = subject,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Surface(
                shape = RoundedCornerShape(999.dp),
                color =
                  if (short) CbtTheme.colors.warningBg
                  else MaterialTheme.colorScheme.primaryContainer,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  if (short) {
                    Icon(
                      imageVector = Icons.Outlined.WarningAmber,
                      contentDescription = null,
                      tint = CbtTheme.colors.warningFg,
                      modifier = Modifier.size(12.dp),
                    )
                  }
                  Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color =
                      if (short) CbtTheme.colors.warningFg
                      else MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
          },
          onClick = {
            expanded = false
            onSelect(subject)
          },
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        )
      }
    }
  }
}

@Composable
fun TabularTimerChip(remainingSeconds: Int, modifier: Modifier = Modifier) {
  val colors = CbtTheme.colors
  val isCritical = remainingSeconds < 60
  val isWarning = remainingSeconds < 300 && !isCritical

  val bg =
    when {
      isCritical -> colors.wrongBg
      isWarning -> colors.flagBg
      else -> MaterialTheme.colorScheme.primaryContainer
    }
  val fg =
    when {
      isCritical -> colors.timerUrgent
      isWarning -> colors.flagFg
      else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

  val cd = stringResource(R.string.cd_timer)
  Surface(
    modifier = modifier.semantics { contentDescription = "$cd ${formatCountdown(remainingSeconds)}" }.testTag("exam_timer_chip"),
    shape = RoundedCornerShape(999.dp),
    color = bg,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          when {
            isCritical -> colors.wrongBorder
            isWarning -> colors.flagBorder
            else -> MaterialTheme.colorScheme.outline
          },
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.Timer,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = formatCountdown(remainingSeconds),
        style = TabularNumberStyle,
        color = fg,
      )
    }
  }
}

@Composable
fun OptionCard(
  letter: String,
  optionText: String,
  isSelected: Boolean,
  isRevealed: Boolean,
  isCorrectOption: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CbtTheme.colors
  val bg =
    when {
      isRevealed && isCorrectOption -> colors.correctBg
      isRevealed && isSelected && !isCorrectOption -> colors.wrongBg
      isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
      else -> MaterialTheme.colorScheme.surface
    }
  val borderColor =
    when {
      isRevealed && isCorrectOption -> colors.correctBorder
      isRevealed && isSelected && !isCorrectOption -> colors.wrongBorder
      isSelected -> MaterialTheme.colorScheme.primary
      else -> MaterialTheme.colorScheme.outline
    }
  val borderWidth = if (isSelected || (isRevealed && isCorrectOption)) 2.dp else 1.dp
  val badgeBg =
    when {
      isRevealed && isCorrectOption -> colors.correctBorder
      isRevealed && isSelected && !isCorrectOption -> colors.wrongBorder
      isSelected -> MaterialTheme.colorScheme.primary
      else -> MaterialTheme.colorScheme.surfaceVariant
    }
  val badgeFg =
    when {
      (isRevealed && (isCorrectOption || isSelected)) || isSelected -> Color.White
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 54.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(enabled = enabled, onClick = onClick)
        .testTag("option_${letter.lowercase()}"),
    shape = RoundedCornerShape(12.dp),
    color = bg,
    border = BorderStroke(borderWidth, borderColor),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier.size(30.dp).background(badgeBg, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = letter,
          style = MaterialTheme.typography.labelLarge,
          color = badgeFg,
        )
      }
      BidiText(
        text = optionText,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = if (isSelected || (isRevealed && isCorrectOption)) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier.weight(1f),
      )
      if (isRevealed && isCorrectOption) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = "Correct option",
          tint = colors.correctFg,
          modifier = Modifier.size(22.dp),
        )
      } else if (isRevealed && isSelected && !isCorrectOption) {
        Icon(
          imageVector = Icons.Rounded.HighlightOff,
          contentDescription = "Wrong option",
          tint = colors.wrongFg,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}

@Composable
fun ExplanationBanner(
  visible: Boolean,
  userAnswer: String?,
  correctAnswer: String,
  explanation: String,
  modifier: Modifier = Modifier,
) {
  val colors = CbtTheme.colors
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn() + expandVertically(),
    exit = fadeOut() + shrinkVertically(),
    modifier = modifier,
  ) {
    val isRight = userAnswer != null && userAnswer == correctAnswer
    val bg =
      when {
        userAnswer == null -> colors.flagBg
        isRight -> colors.correctBg
        else -> colors.wrongBg
      }
    val fg =
      when {
        userAnswer == null -> colors.flagFg
        isRight -> colors.correctFg
        else -> colors.wrongFg
      }
    val border =
      when {
        userAnswer == null -> colors.flagBorder
        isRight -> colors.correctBorder
        else -> colors.wrongBorder
      }
    val icon =
      when {
        userAnswer == null -> Icons.Outlined.Info
        isRight -> Icons.Outlined.CheckCircle
        else -> Icons.Outlined.HighlightOff
      }
    val heading =
      when {
        userAnswer == null -> "Answer: $correctAnswer"
        isRight -> "Correct!"
        else -> "Wrong. Correct answer: $correctAnswer"
      }

    Surface(
      modifier = Modifier.fillMaxWidth().testTag("explanation_banner"),
      shape = RoundedCornerShape(12.dp),
      color = bg,
      border = BorderStroke(1.dp, border),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
          BidiText(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
          )
        }
        if (explanation.isNotBlank()) {
          BidiText(
            text = explanation,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
fun QuestionNavigatorContent(
  session: ActiveSession,
  bank: QuestionBank,
  onSelectIndex: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CbtTheme.colors
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Legend row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LegendDot(color = MaterialTheme.colorScheme.primary, label = stringResource(R.string.legend_answered), bar = true)
      LegendDot(color = colors.flagBorder, label = stringResource(R.string.legend_flagged))
      LegendDot(color = colors.correctBorder, label = stringResource(R.string.legend_correct))
      LegendDot(color = colors.wrongBorder, label = stringResource(R.string.legend_wrong))
    }

    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 48.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      contentPadding = PaddingValues(bottom = 12.dp),
      modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
    ) {
      itemsIndexed(session.ids) { index, qId ->
        val isCurrent = index == session.currentIndex
        val isAnswered = session.answers.containsKey(qId)
        val isFlagged = session.flags[qId] == true
        val isRevealed = session.isQuestionRevealed(qId, isCurrent = false)
        val isRight = session.isCorrect(qId, bank)

        val tileBg =
          when {
            isRevealed && isRight -> colors.correctBg
            isRevealed && !isRight && isAnswered -> colors.wrongBg
            isRevealed && !isAnswered -> colors.flagBg
            isFlagged -> colors.flagBg
            else -> MaterialTheme.colorScheme.surface
          }
        val tileFg =
          when {
            isRevealed && isRight -> colors.correctFg
            isRevealed && !isRight && isAnswered -> colors.wrongFg
            isFlagged || (isRevealed && !isAnswered) -> colors.flagFg
            else -> MaterialTheme.colorScheme.onSurface
          }
        val outlineColor =
          if (isCurrent) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.outline

        Box(
          modifier =
            Modifier.height(48.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(tileBg)
              .border(
                width = if (isCurrent) 2.5.dp else 1.dp,
                color = outlineColor,
                shape = RoundedCornerShape(8.dp),
              )
              .clickable { onSelectIndex(index) }
              .semantics {
                val status =
                  when {
                    isRevealed && isRight -> "correct"
                    isRevealed && isAnswered -> "wrong"
                    isFlagged -> "flagged"
                    isAnswered -> "answered"
                    else -> "unanswered"
                  }
                contentDescription = "Question ${index + 1}, $status"
              }
              .testTag("nav_q_${index + 1}"),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = tileFg,
              )
              if (isFlagged) {
                Icon(
                  imageVector = Icons.Rounded.Flag,
                  contentDescription = null,
                  tint = colors.flagFg,
                  modifier = Modifier.size(11.dp).padding(start = 1.dp),
                )
              }
            }
          }
          // Bottom emerald bar when answered (matching CSS .ans box-shadow: inset 0 -4px var(--a))
          if (isAnswered && !isRevealed) {
            Box(
              modifier =
                Modifier.align(Alignment.BottomCenter)
                  .fillMaxWidth()
                  .height(4.dp)
                  .background(MaterialTheme.colorScheme.primary)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String, bar: Boolean = false) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    if (bar) {
      Box(modifier = Modifier.width(12.dp).height(4.dp).background(color, RoundedCornerShape(2.dp)))
    } else {
      Box(modifier = Modifier.size(10.dp).background(color, CircleShape))
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

@Composable
fun ConfirmActionDialog(
  title: String,
  message: String,
  confirmLabel: String,
  dismissLabel: String = stringResource(R.string.cancel),
  isDestructive: Boolean = false,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
    text = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      TextButton(
        onClick = onConfirm,
        modifier = Modifier.testTag("dialog_confirm_button"),
      ) {
        Text(
          text = confirmLabel,
          color = if (isDestructive) CbtTheme.colors.wrongFg else MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("dialog_cancel_button"),
      ) {
        Text(text = dismissLabel)
      }
    },
  )
}
