package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppScreen
import com.example.ui.CbtViewModel
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.screens.ExamScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.theme.KatsinaCbtTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

  private val viewModel: CbtViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val useDark = state.settings.darkModeOverride ?: systemDark
      val snackbarHostState = remember { SnackbarHostState() }
      val scope = rememberCoroutineScope()

      val backupExportedMsg = stringResource(R.string.backup_exported)
      val backupExportFailedMsg = stringResource(R.string.backup_export_failed)
      val backupRestoredMsg = stringResource(R.string.backup_restored)
      val backupInvalidMsg = stringResource(R.string.backup_invalid)

      LaunchedEffect(Unit) {
        viewModel.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
      }

      val exportLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
          if (uri != null) {
            scope.launch {
              val ok =
                withContext(Dispatchers.IO) {
                  try {
                    val json = viewModel.buildBackupJson()
                    contentResolver.openOutputStream(uri)?.use { out ->
                      out.write(json.toByteArray(Charsets.UTF_8))
                      out.flush()
                    } ?: return@withContext false
                    true
                  } catch (_: Exception) {
                    false
                  }
                }
              snackbarHostState.showSnackbar(if (ok) backupExportedMsg else backupExportFailedMsg)
            }
          }
        }

      val importLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
          if (uri != null) {
            scope.launch {
              val raw =
                withContext(Dispatchers.IO) {
                  try {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                      it.readText()
                    }
                  } catch (_: Exception) {
                    null
                  }
                }
              val restored = raw != null && viewModel.importBackupJson(raw)
              snackbarHostState.showSnackbar(
                if (restored) backupRestoredMsg else backupInvalidMsg
              )
            }
          }
        }

      KatsinaCbtTheme(darkTheme = useDark) {
        Scaffold(
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          containerColor = MaterialTheme.colorScheme.background,
        ) { _ ->
          when {
            state.isLoading -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  CircularProgressIndicator()
                  Text(
                    text = stringResource(R.string.loading_bank),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            state.loadError != null -> {
              Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = state.loadError.orEmpty(),
                  color = MaterialTheme.colorScheme.error,
                  style = MaterialTheme.typography.bodyLarge,
                )
              }
            }

            else -> {
              when (state.screen) {
                AppScreen.HOME -> {
                  HomeScreen(
                    state = state,
                    isDarkTheme = useDark,
                    onToggleDarkMode = { viewModel.toggleDarkMode(useDark) },
                    onSelectSubject = { viewModel.onSubjectSelected(it, fromExamScreen = false) },
                    onUpdateSettings = viewModel::updateSettings,
                    onStartMode = viewModel::requestStartMode,
                    onResumeSession = viewModel::resumeSession,
                    onDiscardSession = viewModel::discardSession,
                    onExportJson = { exportLauncher.launch("katsina-cbt-backup.json") },
                    onImportJson = {
                      importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onResetAll = viewModel::requestResetAll,
                  )
                }

                AppScreen.EXAM -> {
                  BackHandler {
                    if (state.showNavigatorSheet) {
                      viewModel.setNavigatorSheetVisible(false)
                    } else {
                      viewModel.openHome()
                    }
                  }
                  ExamScreen(
                    state = state,
                    onBackHome = viewModel::openHome,
                    onSelectSubject = { viewModel.onSubjectSelected(it, fromExamScreen = true) },
                    onSelectOption = viewModel::selectOption,
                    onNavigateTo = viewModel::navigateTo,
                    onStepQuestion = viewModel::stepQuestion,
                    onToggleFlag = viewModel::toggleFlag,
                    onToggleShowAnswer = viewModel::toggleShowAnswer,
                    onSubmitOrViewResults = viewModel::requestSubmit,
                    onSetNavigatorSheetVisible = viewModel::setNavigatorSheetVisible,
                  )
                }

                AppScreen.RESULTS -> {
                  BackHandler { viewModel.openHome() }
                  ResultsScreen(
                    state = state,
                    onBackToExam = viewModel::openExamForReview,
                    onBackHome = viewModel::openHome,
                    onSelectFilter = viewModel::setReviewFilter,
                    onRetryWrongAndSkipped = viewModel::retryWrongAndSkipped,
                    onExportBackup = { exportLauncher.launch("katsina-cbt-backup.json") },
                  )
                }
              }

              // Confirmation Dialogs
              val pendingMode = state.pendingReplaceMode
              if (pendingMode != null) {
                val isSubjectSwitch =
                  state.screen == AppScreen.EXAM &&
                    state.pendingReplaceSubject != null &&
                    state.pendingReplaceSubject != state.selectedSubject
                ConfirmActionDialog(
                  title =
                    if (isSubjectSwitch) stringResource(R.string.confirm_change_subject_title)
                    else stringResource(R.string.confirm_replace_title),
                  message =
                    if (isSubjectSwitch) {
                      "Switch from ${state.selectedSubject} to ${state.pendingReplaceSubject}? Your current unfinished session will be replaced."
                    } else {
                      stringResource(R.string.confirm_replace_body)
                    },
                  confirmLabel = stringResource(R.string.replace),
                  onConfirm = viewModel::confirmReplaceSession,
                  onDismiss = viewModel::cancelReplaceSession,
                )
              }

              if (state.showSubmitDialog) {
                val session = state.session
                val unanswered =
                  if (session != null) {
                    CbtViewModel.computeStats(session, state.bank).unanswered
                  } else 0
                ConfirmActionDialog(
                  title = stringResource(R.string.confirm_submit_title),
                  message =
                    if (unanswered > 0) {
                      "Submit now? You have $unanswered unanswered question${if (unanswered == 1) "" else "s"}."
                    } else {
                      "Submit your completed exam and view results?"
                    },
                  confirmLabel = stringResource(R.string.submit_button),
                  onConfirm = { viewModel.submitSession(auto = false) },
                  onDismiss = viewModel::dismissSubmitDialog,
                )
              }

              if (state.showResetDialog) {
                ConfirmActionDialog(
                  title = stringResource(R.string.confirm_reset_title),
                  message = stringResource(R.string.confirm_reset_body),
                  confirmLabel = stringResource(R.string.delete),
                  isDestructive = true,
                  onConfirm = viewModel::confirmResetAll,
                  onDismiss = viewModel::dismissResetDialog,
                )
              }
            }
          }
        }
      }
    }
  }

  /**
   * Hardware / external keyboard shortcuts on Exam screen:
   *   Left / Right arrows -> Previous / Next question
   *   1 - 4               -> Select option A - D
   *   F                   -> Flag / Unflag current question
   */
  override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    if (event.action == KeyEvent.ACTION_DOWN && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed) {
      val state = viewModel.uiState.value
      val dialogOpen =
        state.pendingReplaceMode != null ||
          state.showSubmitDialog ||
          state.showResetDialog ||
          state.showNavigatorSheet
      if (state.screen == AppScreen.EXAM && state.session != null && !dialogOpen) {
        when (event.keyCode) {
          KeyEvent.KEYCODE_DPAD_LEFT -> {
            viewModel.stepQuestion(-1)
            return true
          }
          KeyEvent.KEYCODE_DPAD_RIGHT -> {
            viewModel.stepQuestion(1)
            return true
          }
          KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> {
            viewModel.selectOption(0)
            return true
          }
          KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> {
            viewModel.selectOption(1)
            return true
          }
          KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> {
            viewModel.selectOption(2)
            return true
          }
          KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_NUMPAD_4 -> {
            viewModel.selectOption(3)
            return true
          }
          KeyEvent.KEYCODE_F -> {
            viewModel.toggleFlag()
            return true
          }
        }
      }
    }
    return super.dispatchKeyEvent(event)
  }
}
