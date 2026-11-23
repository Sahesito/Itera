package com.itera.app.ui.subjects.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itera.app.data.repository.AssessmentError
import com.itera.app.data.repository.AttendanceError
import com.itera.app.data.repository.AttendanceRepository
import com.itera.app.data.repository.GradesRepository
import com.itera.app.data.repository.MarkAttendanceResult
import com.itera.app.data.repository.SaveAssessmentResult
import com.itera.app.data.repository.ScaleError
import com.itera.app.data.repository.SubjectRepository
import com.itera.app.data.repository.UpdateScaleResult
import com.itera.app.data.time.TimeTicker
import com.itera.app.domain.academic.AssessmentScore
import com.itera.app.domain.academic.AttendanceSummary
import com.itera.app.domain.academic.GradeSummary
import com.itera.app.domain.academic.PassOutlook
import com.itera.app.domain.academic.passOutlook
import com.itera.app.domain.academic.summarizeAttendance
import com.itera.app.domain.academic.summarizeGrades
import com.itera.app.domain.model.Assessment
import com.itera.app.domain.model.AssessmentDraft
import com.itera.app.domain.model.AttendanceRecord
import com.itera.app.domain.model.AttendanceStatus
import com.itera.app.domain.model.Subject
import com.itera.app.ui.navigation.SUBJECT_ID_ARG
import com.itera.app.ui.subjects.filterDecimal
import com.itera.app.ui.subjects.formatNumber
import com.itera.app.ui.subjects.parseDecimal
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

enum class DetailTab { ATTENDANCE, GRADES }

data class SubjectDetailUiState(
    val isLoading: Boolean = true,
    /** Null once loaded means the subject does not exist (anymore). */
    val subject: Subject? = null,
    val records: List<AttendanceRecord> = emptyList(),
    val summary: AttendanceSummary = AttendanceSummary(),
    val assessments: List<Assessment> = emptyList(),
    val gradeSummary: GradeSummary = GradeSummary(totalWeight = 0.0, gradedWeight = 0.0, earnedPoints = 0.0),
    val outlook: PassOutlook? = null,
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

data class AssessmentEditorState(
    val id: String?,
    val name: String = "",
    val weightText: String = "",
    val scoreText: String = "",
    val error: AssessmentError? = null,
)

data class ScaleEditorState(
    val gradeMaxText: String,
    val passingText: String,
    val minAttendanceText: String,
    val error: ScaleError? = null,
)

@HiltViewModel
class SubjectDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    subjectRepository: SubjectRepository,
    private val attendanceRepository: AttendanceRepository,
    private val gradesRepository: GradesRepository,
    private val clock: Clock,
    timeTicker: TimeTicker,
) : ViewModel() {

    private val subjectId: String = checkNotNull(savedStateHandle.get<String>(SUBJECT_ID_ARG))

    val uiState: StateFlow<SubjectDetailUiState> = combine(
        subjectRepository.activeSubjects,
        subjectRepository.archivedSubjects,
        attendanceRepository.observeRecords(subjectId),
        gradesRepository.observeAssessments(subjectId),
        timeTicker.ticks(),
    ) { active, archived, records, assessments, now ->
        val subject = (active + archived).firstOrNull { it.id == subjectId }
        val gradeSummary = summarizeGrades(assessments.map { AssessmentScore(it.weight, it.score) })
        SubjectDetailUiState(
            isLoading = false,
            subject = subject,
            records = records,
            summary = summarizeAttendance(records.map { it.status }),
            assessments = assessments,
            gradeSummary = gradeSummary,
            outlook = subject?.let { passOutlook(gradeSummary, it.passingGrade, it.gradeMax) },
            today = now.atZone(clock.zone).toLocalDate(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SubjectDetailUiState(),
    )

    private val _tab = MutableStateFlow(DetailTab.ATTENDANCE)
    val tab: StateFlow<DetailTab> = _tab.asStateFlow()

    fun onSelectTab(tab: DetailTab) {
        _tab.value = tab
    }

    // ---- Attendance: today ----

    fun onQuickMark(status: AttendanceStatus) {
        viewModelScope.launch {
            attendanceRepository.mark(subjectId, LocalDate.now(clock), status)
        }
    }

    fun onClearToday() {
        val record = uiState.value.todayRecord ?: return
        viewModelScope.launch { attendanceRepository.delete(record.id) }
    }

    // ---- Attendance: editor ----

    private val _attendanceEditor = MutableStateFlow<AttendanceEditorState?>(null)
    val attendanceEditor: StateFlow<AttendanceEditorState?> = _attendanceEditor.asStateFlow()

    fun onAddOtherDay() {
        _attendanceEditor.value = AttendanceEditorState(
            recordId = null,
            date = LocalDate.now(clock).minusDays(1),
        )
    }

    fun onEditRecord(record: AttendanceRecord) {
        _attendanceEditor.value = AttendanceEditorState(
            recordId = record.id,
            date = record.date,
            status = record.status,
            note = record.note,
        )
    }

    fun onStatusChange(status: AttendanceStatus) {
        _attendanceEditor.update { it?.copy(status = status, error = null) }
    }

    fun onNoteChange(note: String) {
        _attendanceEditor.update { it?.copy(note = note) }
    }

    fun onShowDatePicker() {
        _attendanceEditor.update { it?.copy(showDatePicker = true) }
    }

    fun onDismissDatePicker() {
        _attendanceEditor.update { it?.copy(showDatePicker = false) }
    }

    fun onDateSelected(date: LocalDate) {
        _attendanceEditor.update { it?.copy(date = date, showDatePicker = false, error = null) }
    }

    fun onSaveAttendance() {
        val editor = _attendanceEditor.value ?: return
        viewModelScope.launch {
            when (val result = attendanceRepository.mark(subjectId, editor.date, editor.status, editor.note)) {
                MarkAttendanceResult.Saved -> _attendanceEditor.value = null
                is MarkAttendanceResult.Invalid ->
                    _attendanceEditor.update { it?.copy(error = result.error) }
            }
        }
    }

    fun onDeleteAttendance() {
        val recordId = _attendanceEditor.value?.recordId ?: return
        viewModelScope.launch {
            attendanceRepository.delete(recordId)
            _attendanceEditor.value = null
        }
    }

    fun onDismissAttendance() {
        _attendanceEditor.value = null
    }

    // ---- Assessments ----

    private val _assessmentEditor = MutableStateFlow<AssessmentEditorState?>(null)
    val assessmentEditor: StateFlow<AssessmentEditorState?> = _assessmentEditor.asStateFlow()

    fun onAddAssessment() {
        _assessmentEditor.value = AssessmentEditorState(id = null)
    }

    fun onEditAssessment(assessment: Assessment) {
        _assessmentEditor.value = AssessmentEditorState(
            id = assessment.id,
            name = assessment.name,
            weightText = formatNumber(assessment.weight),
            scoreText = assessment.score?.let { formatNumber(it) }.orEmpty(),
        )
    }

    fun onAssessmentNameChange(name: String) {
        _assessmentEditor.update { it?.copy(name = name, error = null) }
    }

    fun onAssessmentWeightChange(text: String) {
        _assessmentEditor.update { it?.copy(weightText = filterDecimal(text), error = null) }
    }

    fun onAssessmentScoreChange(text: String) {
        _assessmentEditor.update { it?.copy(scoreText = filterDecimal(text), error = null) }
    }

    fun onSaveAssessment() {
        val editor = _assessmentEditor.value ?: return
        // Unreadable numbers become NaN, which the repository reports as an invalid weight or score.
        val draft = AssessmentDraft(
            id = editor.id,
            subjectId = subjectId,
            name = editor.name,
            weight = parseDecimal(editor.weightText) ?: Double.NaN,
            score = if (editor.scoreText.isBlank()) null else (parseDecimal(editor.scoreText) ?: Double.NaN),
        )
        viewModelScope.launch {
            when (val result = gradesRepository.save(draft)) {
                SaveAssessmentResult.Saved -> _assessmentEditor.value = null
                is SaveAssessmentResult.Invalid ->
                    _assessmentEditor.update { it?.copy(error = result.error) }
            }
        }
    }

    fun onDeleteAssessment() {
        val id = _assessmentEditor.value?.id ?: return
        viewModelScope.launch {
            gradesRepository.delete(id)
            _assessmentEditor.value = null
        }
    }

    fun onDismissAssessment() {
        _assessmentEditor.value = null
    }

    // ---- Subject rules (scale and minimum attendance) ----

    private val _scaleEditor = MutableStateFlow<ScaleEditorState?>(null)
    val scaleEditor: StateFlow<ScaleEditorState?> = _scaleEditor.asStateFlow()

    fun onOpenScale() {
        val subject = uiState.value.subject ?: return
        _scaleEditor.value = ScaleEditorState(
            gradeMaxText = formatNumber(subject.gradeMax),
            passingText = formatNumber(subject.passingGrade),
            minAttendanceText = subject.minAttendancePercent.toString(),
        )
    }

    fun onGradeMaxChange(text: String) {
        _scaleEditor.update { it?.copy(gradeMaxText = filterDecimal(text), error = null) }
    }

    fun onPassingChange(text: String) {
        _scaleEditor.update { it?.copy(passingText = filterDecimal(text), error = null) }
    }

    fun onMinAttendanceChange(text: String) {
        _scaleEditor.update { it?.copy(minAttendanceText = text.filter(Char::isDigit).take(3), error = null) }
    }

    fun onSaveScale() {
        val editor = _scaleEditor.value ?: return
        viewModelScope.launch {
            val result = gradesRepository.updateScale(
                subjectId = subjectId,
                gradeMax = parseDecimal(editor.gradeMaxText) ?: Double.NaN,
                passingGrade = parseDecimal(editor.passingText) ?: Double.NaN,
                minAttendancePercent = editor.minAttendanceText.toIntOrNull() ?: -1,
            )
            when (result) {
                UpdateScaleResult.Saved -> _scaleEditor.value = null
                is UpdateScaleResult.Invalid -> _scaleEditor.update { it?.copy(error = result.error) }
            }
        }
    }

    fun onDismissScale() {
        _scaleEditor.value = null
    }
}