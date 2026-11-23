package com.itera.app.ui.subjects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itera.app.data.repository.AttendanceRepository
import com.itera.app.data.repository.SaveSubjectResult
import com.itera.app.data.repository.SubjectError
import com.itera.app.data.repository.SubjectRepository
import com.itera.app.domain.academic.AttendanceSummary
import com.itera.app.domain.model.Subject
import com.itera.app.ui.theme.SubjectPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.itera.app.data.repository.GradesRepository
import com.itera.app.domain.academic.GradeSummary

data class SubjectsUiState(
    val isLoading: Boolean = true,
    val active: List<Subject> = emptyList(),
    val archived: List<Subject> = emptyList(),
    val attendance: Map<String, AttendanceSummary> = emptyMap(),
    val grades: Map<String, GradeSummary> = emptyMap(),
)

data class SubjectEditorState(
    val id: String? = null,
    val name: String = "",
    val colorId: String = SubjectPalette.first().id,
    val isArchived: Boolean = false,
    val error: SubjectError? = null,
    val isSaving: Boolean = false,
    val confirmingDelete: Boolean = false,
)

@HiltViewModel
class SubjectsViewModel @Inject constructor(
    private val repository: SubjectRepository,
    attendanceRepository: AttendanceRepository,
    gradesRepository: GradesRepository,
) : ViewModel() {

    val uiState: StateFlow<SubjectsUiState> = combine(
        repository.activeSubjects,
        repository.archivedSubjects,
        attendanceRepository.observeSummaries(),
        gradesRepository.observeSummaries(),
    ) { active, archived, attendance, grades ->
        SubjectsUiState(
            isLoading = false,
            active = active,
            archived = archived,
            attendance = attendance,
            grades = grades,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SubjectsUiState(),
    )

    private val _editor = MutableStateFlow<SubjectEditorState?>(null)
    val editor: StateFlow<SubjectEditorState?> = _editor.asStateFlow()

    fun onAddClick() {
        _editor.value = SubjectEditorState(colorId = leastUsedColorId())
    }

    fun onEditClick(subject: Subject) {
        _editor.value = SubjectEditorState(
            id = subject.id,
            name = subject.name,
            colorId = subject.colorId,
            isArchived = subject.isArchived,
        )
    }

    fun onNameChange(name: String) {
        _editor.update { it?.copy(name = name, error = null) }
    }

    fun onColorSelect(colorId: String) {
        _editor.update { it?.copy(colorId = colorId) }
    }

    fun onSave() {
        val state = _editor.value ?: return
        if (state.isSaving) return
        _editor.update { it?.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = repository.save(state.id, state.name, state.colorId)) {
                SaveSubjectResult.Saved -> _editor.value = null
                is SaveSubjectResult.Invalid ->
                    _editor.update { it?.copy(isSaving = false, error = result.error) }
            }
        }
    }

    fun onToggleArchive() {
        val state = _editor.value ?: return
        val id = state.id ?: return
        viewModelScope.launch {
            repository.setArchived(id, archived = !state.isArchived)
            _editor.value = null
        }
    }

    fun onDeleteRequest() {
        _editor.update { it?.copy(confirmingDelete = true) }
    }

    fun onDeleteCancel() {
        _editor.update { it?.copy(confirmingDelete = false) }
    }

    fun onDeleteConfirm() {
        val id = _editor.value?.id ?: return
        viewModelScope.launch {
            repository.delete(id)
            _editor.value = null
        }
    }

    fun onDismiss() {
        _editor.value = null
    }

    /** Suggests the palette color used by the fewest active subjects. */
    private fun leastUsedColorId(): String {
        val active = uiState.value.active
        return SubjectPalette.minBy { color -> active.count { it.colorId == color.id } }.id
    }
}