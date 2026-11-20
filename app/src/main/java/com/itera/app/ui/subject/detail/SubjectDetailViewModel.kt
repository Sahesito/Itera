package com.itera.app.ui.subjects.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itera.app.data.repository.AttendanceError
import com.itera.app.data.repository.AttendanceRepository
import com.itera.app.data.repository.MarkAttendanceResult
import com.itera.app.data.repository.SubjectRepository
import com.itera.app.data.time.TimeTicker
import com.itera.app.domain.academic.AttendanceSummary
import com.itera.app.domain.academic.summarizeAttendance
import com.itera.app.domain.model.AttendanceRecord
import com.itera.app.domain.model.AttendanceStatus
import com.itera.app.domain.model.Subject
import com.itera.app.ui.navigation.SUBJECT_ID_ARG
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class SubjectDetailUiState(
    val isLoading: Boolean = true,
    /** Null once loaded means the subject does not exist. */
    val subject: Subject? = null,
    val records: List<AttendanceRecord> = emptyList(),
    val summary: AttendanceSummary = AttendanceSummary(),
    val today: LocalDate = LocalDate.ofEpochDay(0),
) {
    val todayRecord: AttendanceRecord? get() = records.firstOrNull { it.date == today }
}

data class AttendanceEditorState(
    /** Null when adding a record for another day; the date of an existing record cannot change. */
    val recordId: String?,
    val date: LocalDate,
    val status: AttendanceStatus = AttendanceStatus.PRESENT,
    val note: String = "",
    val showDatePicker: Boolean = false,
    val error: AttendanceError? = null,
)

@HiltViewModel
class SubjectDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    subjectRepository: SubjectRepository,
    private val attendanceRepository: AttendanceRepository,
    private val clock: Clock,
    timeTicker: TimeTicker,
) : ViewModel() {

    private val subjectId: String = checkNotNull(savedStateHandle.get<String>(SUBJECT_ID_ARG))

    val uiState: StateFlow<SubjectDetailUiState> = combine(
        subjectRepository.activeSubjects,
        subjectRepository.archivedSubjects,
        attendanceRepository.observeRecords(subjectId),
        timeTicker.ticks(),
    ) { active, archived, records, now ->
        SubjectDetailUiState(
            isLoading = false,
            subject = (active + archived).firstOrNull { it.id == subjectId },
            records = records,
            summary = summarizeAttendance(records.map { it.status }),
            today = now.atZone(clock.zone).toLocalDate(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SubjectDetailUiState(),
    )

    private val _editor = MutableStateFlow<AttendanceEditorState?>(null)
    val editor: StateFlow<AttendanceEditorState?> = _editor.asStateFlow()

    // ---- Today ----

    fun onQuickMark(status: AttendanceStatus) {
        viewModelScope.launch {
            attendanceRepository.mark(subjectId, LocalDate.now(clock), status)
        }
    }

    fun onClearToday() {
        val record = uiState.value.todayRecord ?: return
        viewModelScope.launch { attendanceRepository.delete(record.id) }
    }

    // ---- Editor ----

    fun onAddOtherDay() {
        _editor.value = AttendanceEditorState(
            recordId = null,
            date = LocalDate.now(clock).minusDays(1),
        )
    }

    fun onEditRecord(record: AttendanceRecord) {
        _editor.value = AttendanceEditorState(
            recordId = record.id,
            date = record.date,
            status = record.status,
            note = record.note,
        )
    }

    fun onStatusChange(status: AttendanceStatus) {
        _editor.update { it?.copy(status = status, error = null) }
    }

    fun onNoteChange(note: String) {
        _editor.update { it?.copy(note = note) }
    }

    fun onShowDatePicker() {
        _editor.update { it?.copy(showDatePicker = true) }
    }

    fun onDismissDatePicker() {
        _editor.update { it?.copy(showDatePicker = false) }
    }

    fun onDateSelected(date: LocalDate) {
        _editor.update { it?.copy(date = date, showDatePicker = false, error = null) }
    }

    fun onSaveEditor() {
        val editor = _editor.value ?: return
        viewModelScope.launch {
            when (val result = attendanceRepository.mark(subjectId, editor.date, editor.status, editor.note)) {
                MarkAttendanceResult.Saved -> _editor.value = null
                is MarkAttendanceResult.Invalid -> _editor.update { it?.copy(error = result.error) }
            }
        }
    }

    fun onDeleteEditorRecord() {
        val recordId = _editor.value?.recordId ?: return
        viewModelScope.launch {
            attendanceRepository.delete(recordId)
            _editor.value = null
        }
    }

    fun onDismissEditor() {
        _editor.value = null
    }
}