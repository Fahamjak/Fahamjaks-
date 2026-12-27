package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ReviewFilter
import com.example.data.formatDuration
import com.example.ui.CbtUiState
import com.example.ui.CbtViewModel
import com.example.ui.components.BidiText
import com.example.ui.theme.CbtTheme
import com.example.ui.theme.TabularNumberStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultsScreen(
  state: CbtUiState,
  onBackToExam: () -> Unit,
  onBackHome: () -> Unit,
  onSelectFilter: (ReviewFilter) -> Unit,
  onRetryWrongAndSkipped: () -> Unit,
  onExportBackup: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val session = state.session ?: return
  val bank = state.bank
  val colors = CbtTheme.colors
  val stats = remember(session, bank) { CbtViewModel.computeStats(session, bank) }
  val breakdowns = remember(session, bank) { CbtViewModel.computeSubjectBreakdowns(session, bank) }
  val passed = stats.percent >= 50

  val indexedItems =
    remember(session) { session.ids.mapIndexed { idx, id -> idx to id } }

  val countAll = indexedItems.size
  val countWrong =
    remember(indexedItems, session, bank) {
      indexedItems.count { (_, id) -> session.answers.containsKey(id) && !session.isCorrect(id, bank) }
    }
  val countCorrect =
    remember(indexedItems, session, bank) {
      indexedItems.count { (_, id) -> session.isCorrect(id, bank) }
    }
  val countFlagged =
    remember(indexedItems, session) {
      indexedItems.count { (_, id) -> session.flags[id] == true }
    }

  val filteredItems =
    remember(indexedItems, state.reviewFilter, session, bank) {
      when (state.reviewFilter) {
        ReviewFilter.ALL -> indexedItems
        ReviewFilter.WRONG ->
          indexedItems.filter { (_, id) ->
            session.answers.containsKey(id) && !session.isCorrect(id, bank)
          }
        ReviewFilter.CORRECT -> indexedItems.filter { (_, id) -> session.isCorrect(id, bank) }
        ReviewFilter.FLAGGED -> indexedItems.filter { (_, id) -> session.flags[id] == true }
      }
    }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
  ) {
    // Top bar
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 2.dp,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onBackToExam,
            modifier = Modifier.testTag("results_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back to question view",
            )
          }
          Column {
            Text(
              text = stringResource(R.string.results_title),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = session.label,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        IconButton(
          onClick = onBackHome,
          modifier = Modifier.testTag("results_home_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Home,
            contentDescription = stringResource(R.string.cd_back_home),
          )
        }
      }
    }

    Box(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Score Summary Banner
        item {
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("results_score_banner"),
            shape = RoundedCornerShape(16.dp),
            color = if (passed) colors.correctBg else colors.wrongBg,
            border = BorderStroke(1.5.dp, if (passed) colors.correctBorder else colors.wrongBorder),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector =
                  if (passed) Icons.Outlined.CheckCircle else Icons.Outlined.HighlightOff,
                contentDescription = null,
                tint = if (passed) colors.correctFg else colors.wrongFg,
                modifier = Modifier.size(38.dp),
              )
              Text(
                text = "${stats.right} / ${stats.total}  (${stats.percent}%)",
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                color = if (passed) colors.correctFg else colors.wrongFg,
              )
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
              ) {
                Text(
                  text =
                    if (passed) stringResource(R.string.pass_label)
                    else stringResource(R.string.review_needed_label),
                  style = MaterialTheme.typography.labelLarge,
                  color = if (passed) colors.correctFg else colors.wrongFg,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
              }
              Text(
                text = stringResource(R.string.practice_pass_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        // Metrics row: Time spent, Wrong, Skipped
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MetricTile(
              icon = Icons.Outlined.Schedule,
              label = "Time spent",
              value = formatDuration(session.spentSeconds),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              icon = Icons.Outlined.HighlightOff,
              label = "Wrong",
              value = "${stats.wrong}",
              tint = colors.wrongFg,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              icon = Icons.Outlined.SkipNext,
              label = "Skipped",
              value = "${stats.unanswered}",
              tint = colors.flagFg,
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Action buttons
        item {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (stats.right < stats.total) {
              Button(
                onClick = onRetryWrongAndSkipped,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("retry_wrong_button"),
              ) {
                Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.retry_wrong_skipped))
              }
            }
            OutlinedButton(
              onClick = onExportBackup,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("results_export_button"),
            ) {
              Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(stringResource(R.string.export_backup_json))
            }
            OutlinedButton(
              onClick = onBackHome,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("results_back_home_button"),
            ) {
              Text(stringResource(R.string.back_home))
            }
          }
        }

        // Per-subject score breakdown bars
        if (breakdowns.isNotEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = stringResource(R.string.subject_breakdown_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                breakdowns.forEach { bd ->
                  val barProgress by animateFloatAsState(
                    targetValue = if (bd.total == 0) 0f else bd.right.toFloat() / bd.total.toFloat(),
                    label = "subject_bar_${bd.subject}",
                  )
                  val isPassing = bd.percent >= 50
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = bd.subject,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                      )
                      Text(
                        text = "${bd.right}/${bd.total} (${bd.percent}%)",
                        style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                        color = if (isPassing) colors.correctFg else colors.wrongFg,
                      )
                    }
                    LinearProgressIndicator(
                      progress = { barProgress },
                      modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                      color = if (isPassing) MaterialTheme.colorScheme.primary else colors.wrongBorder,
                      trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }

        // Filter Tabs
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ReviewFilterChip(
              label = "${stringResource(R.string.tab_all)} ($countAll)",
              selected = state.reviewFilter == ReviewFilter.ALL,
              onClick = { onSelectFilter(ReviewFilter.ALL) },
              testTag = "tab_all",
            )
            ReviewFilterChip(
              label = "${stringResource(R.string.tab_wrong)} ($countWrong)",
              selected = state.reviewFilter == ReviewFilter.WRONG,
              onClick = { onSelectFilter(ReviewFilter.WRONG) },
              testTag = "tab_wrong",
            )
            ReviewFilterChip(
              label = "${stringResource(R.string.tab_correct)} ($countCorrect)",
              selected = state.reviewFilter == ReviewFilter.CORRECT,
              onClick = { onSelectFilter(ReviewFilter.CORRECT) },
              testTag = "tab_correct",
            )
            ReviewFilterChip(
              label = "${stringResource(R.string.tab_flagged)} ($countFlagged)",
              selected = state.reviewFilter == ReviewFilter.FLAGGED,
              onClick = { onSelectFilter(ReviewFilter.FLAGGED) },
              testTag = "tab_flagged",
            )
          }
        }

        // Review items list
        if (filteredItems.isEmpty()) {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = stringResource(R.string.empty_tab_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        } else {
          items(items = filteredItems, key = { (_, id) -> id }) { (origIdx, id) ->
            val q = bank.byId[id] ?: return@items
            val chosen = session.answers[id]
            val isRight = chosen == q.correctAnswer
            val isFlagged = session.flags[id] == true

            val bg =
              when {
                isRight -> colors.correctBg.copy(alpha = 0.65f)
                chosen != null -> colors.wrongBg.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.surface
              }
            val border =
              when {
                isRight -> colors.correctBorder
                chosen != null -> colors.wrongBorder
                else -> MaterialTheme.colorScheme.outline
              }

            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = bg,
              border = BorderStroke(1.dp, border),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "Q${origIdx + 1} · ${q.subject}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (isFlagged) {
                    Icon(
                      imageVector = Icons.Rounded.Flag,
                      contentDescription = "Flagged",
                      tint = colors.flagFg,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                BidiText(
                  text = q.text,
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold,
                )
                HorizontalDivider(color = border.copy(alpha = 0.35f))
                BidiText(
                  text = "You: ${chosen ?: "skipped"}",
                  style = MaterialTheme.typography.bodyMedium,
                  color =
                    when {
                      isRight -> colors.correctFg
                      chosen != null -> colors.wrongFg
                      else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                  fontWeight = FontWeight.Medium,
                )
                BidiText(
                  text = "Answer: ${q.correctAnswer}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.correctFg,
                  fontWeight = FontWeight.Bold,
                )
                if (q.explanation.isNotBlank()) {
                  BidiText(
                    text = q.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        item {
          Text(
            text = stringResource(R.string.footer_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp).navigationBarsPadding(),
          )
        }
      }
    }
  }
}

@Composable
private fun MetricTile(
  icon: ImageVector,
  label: String,
  value: String,
  tint: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
      Text(
        text = value,
        style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ReviewFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, maxLines = 1) },
    colors =
      FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
      ),
    modifier = Modifier.heightIn(min = 48.dp).testTag(testTag),
  )
}
