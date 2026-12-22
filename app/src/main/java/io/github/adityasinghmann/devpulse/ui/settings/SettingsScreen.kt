package io.github.adityasinghmann.devpulse.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.adityasinghmann.devpulse.data.repository.DevPulseRepository
import io.github.adityasinghmann.devpulse.domain.Handles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(val handles: Handles = Handles(), val loaded: Boolean = false)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: DevPulseRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = SettingsUiState(repository.handles.first(), loaded = true)
        }
    }

    fun update(transform: (Handles) -> Handles) {
        _state.update { it.copy(handles = transform(it.handles)) }
    }

    fun save(onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.saveHandles(_state.value.handles)
            onSaved()
        }
    }
}

@Composable
fun SettingsRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        onGitHubChange = { value -> viewModel.update { it.copy(github = value) } },
        onLeetCodeChange = { value -> viewModel.update { it.copy(leetcode = value) } },
        onCodeforcesChange = { value -> viewModel.update { it.copy(codeforces = value) } },
        onSave = { viewModel.save(onBack) },
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onGitHubChange: (String) -> Unit,
    onLeetCodeChange: (String) -> Unit,
    onCodeforcesChange: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Your handles") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Leave a field empty to hide that platform. Everything is fetched from public profiles; no login needed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HandleField("GitHub username", state.handles.github, onGitHubChange)
            HandleField("LeetCode username", state.handles.leetcode, onLeetCodeChange)
            HandleField("Codeforces handle", state.handles.codeforces, onCodeforcesChange, ImeAction.Done)
            Button(
                onClick = onSave,
                enabled = state.loaded,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save and sync") }
        }
    }
}

@Composable
private fun HandleField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filterNot(Char::isWhitespace)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = imeAction),
        modifier = Modifier.fillMaxWidth(),
    )
}
