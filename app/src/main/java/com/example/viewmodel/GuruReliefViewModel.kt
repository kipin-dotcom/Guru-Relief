package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.ReliefAssignment
import com.example.model.User
import com.example.repository.FirebaseGuruReliefRepository
import com.example.repository.GuruReliefRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Sealed class for UI events
sealed class GuruUiEvent {
    data class ShowToast(val message: String) : GuruUiEvent()
    object AssignmentSaved : GuruUiEvent()
}

// Main ViewModel
class GuruReliefViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: GuruReliefRepository = FirebaseGuruReliefRepository(application)
    
    // Day Context - defaults to today's date formatted as YYYY-MM-DD
    private val _selectedDate = MutableStateFlow(
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    )
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    // 1. Core flows mapping users and active relief assignments from repository
    val usersList: StateFlow<List<User>> = repository.getUsersFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val assignmentsList: StateFlow<List<ReliefAssignment>> = _selectedDate
        .combine(repository.getUsersFlow()) { date, _ -> date } // Trigger on date update
        .combine(repository.getReliefAssignmentsFlow(_selectedDate.value)) { _, list -> list }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // 2. Active Logged-In User Simulation (for testing both Admin and Teacher roles instantly)
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // Repository connection mode status
    val isMockMode: Boolean get() = repository.isUsingMockMode()

    // 3. Admin View Fields
    val selectedAbsentTeacher = MutableStateFlow<User?>(null)
    val selectedPeriod = MutableStateFlow("P1")
    val selectedReliefTeacher = MutableStateFlow<User?>(null)

    val inputSubject = MutableStateFlow("")
    val inputGrade = MutableStateFlow("")
    val inputClassRoom = MutableStateFlow("")
    val inputLessonNotes = MutableStateFlow("")

    val isSaving = MutableStateFlow(false)

    // Validation Errors State
    val absentTeacherError = MutableStateFlow<String?>(null)
    val periodError = MutableStateFlow<String?>(null)
    val reliefTeacherError = MutableStateFlow<String?>(null)
    val subjectError = MutableStateFlow<String?>(null)
    val gradeError = MutableStateFlow<String?>(null)
    val classRoomError = MutableStateFlow<String?>(null)

    // Event Flow for triggering Toasts/Alerts
    private val _uiEvent = MutableSharedFlow<GuruUiEvent>()
    val uiEvent: SharedFlow<GuruUiEvent> = _uiEvent.asSharedFlow()

    init {
        // Log in as Admin initially to make standard first view instantly accessible
        viewModelScope.launch {
            usersList.collect { list ->
                if (list.isNotEmpty() && _currentUser.value == null) {
                    // Default to Mrs. Margaret Vance (Admin)
                    val admin = list.firstOrNull { it.role == "Admin" } ?: list.first()
                    _currentUser.value = admin
                }
            }
        }
    }

    // Dynamic Filter: Available teachers for standard replacement slot
    val suggestedReliefTeachers: StateFlow<List<User>> = combine(
        usersList,
        assignmentsList,
        selectedAbsentTeacher,
        selectedPeriod
    ) { users, assignments, absentTeacher, period ->
        if (absentTeacher == null) return@combine emptyList()
        
        users.filter { teacher ->
            // Must be standard teacher role, not administrative
            teacher.role == "Teacher" &&
            
            // Must not be the absent teacher themselves
            teacher.id != absentTeacher.id &&
            
            // Must be free during this period on their regular timetable
            teacher.isFreeDuring(period) &&
            
            // Must not be already assigned as a relief teacher during this period today!
            assignments.none { it.period == period && it.reliefTeacherId == teacher.id }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Triggered when admin selects or edits the Period/Absent Teacher
    fun onAbsentTeacherOrPeriodChanged() {
        val teacher = selectedAbsentTeacher.value
        val period = selectedPeriod.value
        if (teacher != null) {
            // Check if teacher has class details in their regular timetable for this period
            val regularClass = teacher.regularTimetable[period]
            if (regularClass != null && regularClass.subject.isNotEmpty()) {
                inputSubject.value = regularClass.subject
                inputGrade.value = regularClass.grade
                inputClassRoom.value = regularClass.classRoom
            } else {
                // Period is free on their routine, reset but allow inputting manually
                inputSubject.value = ""
                inputGrade.value = ""
                inputClassRoom.value = ""
            }
        }
        // clear relief teacher as period context shifted
        selectedReliefTeacher.value = null
    }

    // Simulated actions
    fun selectUserRole(userId: String) {
        val user = usersList.value.find { it.id == userId }
        if (user != null) {
            _currentUser.value = user
            viewModelScope.launch {
                _uiEvent.emit(GuruUiEvent.ShowToast("Switched active profile to: ${user.name} (${user.role})"))
            }
        }
    }

    fun toggleFirebaseMode() {
        val nextMode = !repository.isUsingMockMode()
        repository.setMockMode(nextMode)
        viewModelScope.launch {
            if (nextMode) {
                _uiEvent.emit(GuruUiEvent.ShowToast("Switched to Offline Mock Mode (Sample Teachers loaded)."))
            } else {
                _uiEvent.emit(GuruUiEvent.ShowToast("Switched to Active Firebase Firestore Mode."))
            }
        }
    }

    fun uploadSamplesToFirestore() {
        viewModelScope.launch {
            repository.initializeSampleDatabase()
                .onSuccess {
                    _uiEvent.emit(GuruUiEvent.ShowToast("Firestore initialized with high-fidelity sample schemas!"))
                }
                .onFailure { error ->
                    _uiEvent.emit(GuruUiEvent.ShowToast("Initialization failed: ${error.message}"))
                }
        }
    }

    // Submit Relief Assignment Form
    fun submitAssignment() {
        val absent = selectedAbsentTeacher.value
        val period = selectedPeriod.value
        val relief = selectedReliefTeacher.value
        val subject = inputSubject.value.trim()
        val grade = inputGrade.value.trim()
        val classRoom = inputClassRoom.value.trim()

        // RESET Errors
        absentTeacherError.value = null
        periodError.value = null
        reliefTeacherError.value = null
        subjectError.value = null
        gradeError.value = null
        classRoomError.value = null

        var hasError = false

        if (absent == null) {
            absentTeacherError.value = "Please select an absent teacher"
            hasError = true
        }
        if (period.isEmpty()) {
            periodError.value = "Please specify a class period"
            hasError = true
        }
        if (relief == null) {
            reliefTeacherError.value = "Please choose a suggested substitute teacher"
            hasError = true
        }
        if (subject.isEmpty()) {
            subjectError.value = "Subject is required"
            hasError = true
        }
        if (grade.isEmpty()) {
            gradeError.value = "Grade/Class is required"
            hasError = true
        }
        if (classRoom.isEmpty()) {
            classRoomError.value = "Room number is required"
            hasError = true
        }

        if (hasError) {
            viewModelScope.launch {
                _uiEvent.emit(GuruUiEvent.ShowToast("Please fix the validation errors before saving."))
            }
            return
        }

        isSaving.value = true
        viewModelScope.launch {
            val assignment = ReliefAssignment(
                date = _selectedDate.value,
                period = period,
                absentTeacherId = absent!!.id,
                absentTeacherName = absent.name,
                reliefTeacherId = relief!!.id,
                reliefTeacherName = relief.name,
                classRoom = classRoom,
                subject = subject,
                grade = grade,
                lessonNotes = inputLessonNotes.value.trim(),
                status = "Pending"
            )

            repository.saveReliefAssignment(assignment)
                .onSuccess {
                    isSaving.value = false
                    resetForm()
                    _uiEvent.emit(GuruUiEvent.AssignmentSaved)
                    _uiEvent.emit(GuruUiEvent.ShowToast("Relief Period assigned successfully to ${relief.name}!"))
                }
                .onFailure { error ->
                    isSaving.value = false
                    _uiEvent.emit(GuruUiEvent.ShowToast("Save failed: ${error.localizedMessage}"))
                }
        }
    }

    private fun resetForm() {
        selectedAbsentTeacher.value = null
        selectedReliefTeacher.value = null
        inputSubject.value = ""
        inputGrade.value = ""
        inputClassRoom.value = ""
        inputLessonNotes.value = ""
    }

    fun deleteAssignment(assignmentId: String) {
        viewModelScope.launch {
            repository.deleteReliefAssignment(assignmentId)
                .onSuccess {
                    _uiEvent.emit(GuruUiEvent.ShowToast("Assignment removed successfully."))
                }
                .onFailure { error ->
                    _uiEvent.emit(GuruUiEvent.ShowToast("Delete failed: ${error.message}"))
                }
        }
    }

    fun updateStatus(assignmentId: String, status: String) {
        viewModelScope.launch {
            repository.updateReliefAssignmentStatus(assignmentId, status)
                .onSuccess {
                    _uiEvent.emit(GuruUiEvent.ShowToast("Assignment updated status to: $status"))
                }
                .onFailure { error ->
                    _uiEvent.emit(GuruUiEvent.ShowToast("Failed to update: ${error.message}"))
                }
        }
    }
}
