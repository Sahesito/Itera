package com.itera.app.ui.calendar

import androidx.lifecycle.ViewModel
import com.itera.app.domain.model.ActivityType
import com.itera.app.domain.time.TemporalState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(CalendarUiState(selectedDate = LocalDate.now(clock)))
    val state: StateFlow<CalendarUiState> = _state.asStateFlow()

    fun onModeChange(mode: CalendarMode) = _state.update { it.copy(mode = mode) }
    fun onPrevious() = _state.update { it.stepped(-1) }
    fun onNext() = _state.update { it.stepped(1) }
    fun onToday() = _state.update { it.copy(selectedDate = LocalDate.now(clock)) }
    fun onDateSelect(date: LocalDate) = _state.update { it.copy(selectedDate = date) }

    fun onToggleSubject(id: String) =
        _state.update { it.copy(filter = it.filter.toggleSubject(id)) }

    fun onToggleType(type: ActivityType) =
        _state.update { it.copy(filter = it.filter.toggleType(type)) }

    fun onToggleState(state: TemporalState) =
        _state.update { it.copy(filter = it.filter.toggleState(state)) }

    fun onClearFilters() = _state.update { it.copy(filter = CalendarFilter()) }

    fun onOpenDay(date: LocalDate) =
        _state.update { it.copy(selectedDate = date, mode = CalendarMode.DAY) }
}