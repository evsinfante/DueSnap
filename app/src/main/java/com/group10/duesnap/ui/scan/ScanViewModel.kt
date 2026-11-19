package com.group10.duesnap.ui.scan

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.group10.duesnap.DueSnapApp
import com.group10.duesnap.R
import com.group10.duesnap.data.DeadlineCandidate
import com.group10.duesnap.ml.DeadlineExtractor
import com.group10.duesnap.reminders.ReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** What the Add screen shows: a spinner, a status message, or an error. */
data class ScanUiState(
    val isLoading: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

/** One-time events (navigate, show a message) - not re-shown on rotation. */
sealed interface ScanEvent {
    data object OpenReview : ScanEvent
    data class TextRecognized(val text: String) : ScanEvent
    data class ShowMessage(val message: String) : ScanEvent
    data class Saved(val count: Int) : ScanEvent
}

/**
 * Shared by AddFragment and ReviewFragment (scoped to the activity with
 * `activityViewModels()`), so the candidates found on Add are visible on Review.
 */
class ScanViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as DueSnapApp).repository
    private val extractor = DeadlineExtractor(application)

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private val _candidates = MutableStateFlow<List<DeadlineCandidate>>(emptyList())
    val candidates: StateFlow<List<DeadlineCandidate>> = _candidates.asStateFlow()

    private val _events = Channel<ScanEvent>(Channel.BUFFERED)
    val events: Flow<ScanEvent> = _events.receiveAsFlow()

    init {
        // Start downloading the ML model early so the first scan is fast
        viewModelScope.launch {
            try {
                extractor.prepareModel()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Probably offline - it will be retried on the first scan
            }
        }
    }

    fun findInText(text: String) = runScan(R.string.status_finding) {
        extractor.findDeadlines(text)
    }

    fun findInImage(imageUri: Uri) = runScan(R.string.status_reading_image) {
        val text = extractor.recognizeText(imageUri)
        _events.send(ScanEvent.TextRecognized(text))      // show the OCR text in the box
        _uiState.value = ScanUiState(isLoading = true, message = getString(R.string.status_finding))
        extractor.findDeadlines(text)
    }

    fun saveSelected() {
        viewModelScope.launch {
            val toSave = _candidates.value
                .filter { it.include && it.task.isNotBlank() }
                .map { it.toDeadline() }
            repository.upsert(toSave)
            toSave.forEach { ReminderScheduler.schedule(getApplication(), it) }
            _candidates.value = emptyList()
            _events.send(ScanEvent.Saved(toSave.size))
        }
    }

    private fun runScan(@StringRes messageRes: Int, block: suspend () -> List<DeadlineCandidate>) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.value = ScanUiState(isLoading = true, message = getString(messageRes))
            try {
                val found = block()
                _candidates.value = found
                _uiState.value = ScanUiState()
                if (found.isEmpty()) {
                    _events.send(ScanEvent.ShowMessage(getString(R.string.no_dates_found)))
                } else {
                    _events.send(ScanEvent.OpenReview)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = ScanUiState(error = getString(R.string.error_generic, e.localizedMessage ?: ""))
            }
        }
    }

    private fun getString(@StringRes id: Int, vararg args: Any): String =
        getApplication<Application>().getString(id, *args)

    override fun onCleared() {
        extractor.close()
        super.onCleared()
    }
}
