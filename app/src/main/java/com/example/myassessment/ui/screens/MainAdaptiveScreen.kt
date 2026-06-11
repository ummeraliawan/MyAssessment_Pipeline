package com.example.myassessment.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myassessment.ui.TranscriptionViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun MainAdaptiveScreen(
    viewModel: TranscriptionViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val transcriptions by viewModel.transcriptions.collectAsState()
    val navigator = rememberListDetailPaneScaffoldNavigator<Long>()
    val scope = rememberCoroutineScope()

    val selectedId = navigator.currentDestination?.contentKey
    val selectedTranscription = transcriptions.find { it.id == selectedId }
    val segments by if (selectedId != null) {
        viewModel.getSegments(selectedId).collectAsState(emptyList())
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(emptyList()) }
    }

    NavigableListDetailPaneScaffold(
        navigator = navigator,
        listPane = {
            AnimatedPane {
                TranscriptionListScreen(
                    transcriptions = transcriptions,
                    onTranscriptionClick = { transcription ->
                        scope.launch {
                            navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, transcription.id)
                        }
                    },
                    onDeleteClick = { viewModel.deleteTranscription(it) },
                    onStartTranscription = { uri, fileName ->
                        viewModel.startTranscription(uri, fileName)
                    },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars)
                )
            }
        },
        detailPane = {
            AnimatedPane {
                TranscriptionDetailScreen(
                    transcription = selectedTranscription,
                    segments = segments,
                    onBackClick = {
                        scope.launch {
                            navigator.navigateBack()
                        }
                    },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars)
                )
            }
        },
        modifier = modifier.fillMaxSize()
    )
}
