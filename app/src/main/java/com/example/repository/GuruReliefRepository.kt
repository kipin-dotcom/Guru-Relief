package com.example.repository

import android.content.Context
import android.util.Log
import com.example.model.ClassDetails
import com.example.model.ReliefAssignment
import com.example.model.User
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import java.util.UUID

interface GuruReliefRepository {
    fun isUsingMockMode(): Boolean
    fun setMockMode(active: Boolean)
    fun getUsersFlow(): Flow<List<User>>
    fun getReliefAssignmentsFlow(date: String): Flow<List<ReliefAssignment>>
    suspend fun saveReliefAssignment(assignment: ReliefAssignment): Result<Unit>
    suspend fun deleteReliefAssignment(id: String): Result<Unit>
    suspend fun updateReliefAssignmentStatus(id: String, status: String): Result<Unit>
    suspend fun initializeSampleDatabase(): Result<Unit>
}

class FirebaseGuruReliefRepository(private val context: Context) : GuruReliefRepository {
    private val TAG = "GuruReliefRepo"
    
    // Flag to determine whether we should use in-memory mock data
    private val _isMockMode = MutableStateFlow(true)
    private var firestore: FirebaseFirestore? = null
    private var auth: FirebaseAuth? = null

    init {
        try {
            // Attempt to initialize Firebase. If google-services.json is missing,
            // FirebaseApp.initializeApp may throw an exception or firestore.getInstance() will fail.
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                firestore = FirebaseFirestore.getInstance()
                auth = FirebaseAuth.getInstance()
                _isMockMode.value = false
                Log.d(TAG, "Successfully initialized Firebase Firestore and Auth.")
            } else {
                Log.w(TAG, "No FirebaseApp found. Defaulting to high-fidelity Mock Mode.")
                _isMockMode.value = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize standard Firebase: ${e.message}. Using Mock Mode.")
            _isMockMode.value = true
        }
    }

    override fun isUsingMockMode(): Boolean = _isMockMode.value
    override fun setMockMode(active: Boolean) {
        if (!active && firestore == null) {
            Log.w(TAG, "Cannot disable Mock Mode: Firebase Firestore is not initialized.")
            return
        }
        _isMockMode.value = active
    }

    // --- MOCK IN-MEMORY DATA STORAGE ---
    private val mockUsers = MutableStateFlow<List<User>>(emptyList())
    private val mockAssignments = MutableStateFlow<List<ReliefAssignment>>(emptyList())

    init {
        // Pre-populate with typical high-fidelity school teachers & admin
        seedMockData()
    }

    private fun seedMockData() {
        val mathTimetable = mapOf(
            "P1" to ClassDetails("Maths", "Grade 10A", "Room 101"),
            "P2" to ClassDetails("Maths", "Grade 10B", "Room 101"),
            "P3" to ClassDetails(), // Free
            "P4" to ClassDetails("Applied Algebra", "Grade 11S", "Room 102"),
            "P5" to ClassDetails()  // Free
        )

        val englishTimetable = mapOf(
            "P1" to ClassDetails(), // Free
            "P2" to ClassDetails("Literature", "Grade 9A", "Room 204"),
            "P3" to ClassDetails("Creative Writing", "Grade 12A", "Room 205"),
            "P4" to ClassDetails(), // Free
            "P5" to ClassDetails("English Core", "Grade 9B", "Room 204")
        )

        val scienceTimetable = mapOf(
            "P1" to ClassDetails("Chemistry", "Grade 11A", "Lab 2"),
            "P2" to ClassDetails(), // Free
            "P3" to ClassDetails("Physics", "Grade 12S", "Physics Gym"),
            "P4" to ClassDetails("Chemistry", "Grade 11B", "Lab 2"),
            "P5" to ClassDetails()  // Free
        )

        val historyTimetable = mapOf(
            "P1" to ClassDetails("World War II", "Grade 9C", "Room 312"),
            "P2" to ClassDetails("Ancient Civilizations", "Grade 8A", "Room 312"),
            "P3" to ClassDetails(), // Free
            "P4" to ClassDetails(), // Free
            "P5" to ClassDetails("History Honors", "Grade 12B", "Room 314")
        )

        val geographyTimetable = mapOf(
            "P1" to ClassDetails(), // Free
            "P2" to ClassDetails(), // Free
            "P3" to ClassDetails("Physical Geography", "Grade 8B", "Room 301"),
            "P4" to ClassDetails("Cartography", "Grade 10C", "Room 301"),
            "P5" to ClassDetails()  // Free
        )

        val sportsTimetable = mapOf(
            "P1" to ClassDetails("Athletics", "Grade 7A", "Field"),
            "P2" to ClassDetails(), // Free
            "P3" to ClassDetails("Swimming", "Grade 8A", "Pool"),
            "P4" to ClassDetails("Athletics", "Grade 7B", "Field"),
            "P5" to ClassDetails()  // Free
        )

        val sampleUsers = listOf(
            User("admin_1", "Mrs. Margaret Vance", "principal@school.edu", "Administration", "Admin", emptyMap()),
            User("teacher_david", "Mr. David Miller", "david.miller@school.edu", "Mathematics", "Teacher", mathTimetable),
            User("teacher_sarah", "Ms. Sarah Jenkins", "sarah.jenkins@school.edu", "English Literature", "Teacher", englishTimetable),
            User("teacher_clara", "Mrs. Clara Oswald", "clara.oswald@school.edu", "Science", "Teacher", scienceTimetable),
            User("teacher_james", "Mr. James Smith", "james.smith@school.edu", "History", "Teacher", historyTimetable),
            User("teacher_chloe", "Ms. Chloe Watson", "chloe.watson@school.edu", "Geography", "Teacher", geographyTimetable),
            User("teacher_sports", "Mr. Marcus Aurelius", "marcus.a@school.edu", "Physical Education", "Teacher", sportsTimetable)
        )

        mockUsers.value = sampleUsers

        // Seed some sample relief assignments for today
        val today = "2026-06-15"
        mockAssignments.value = listOf(
            ReliefAssignment(
                id = "assignment_1",
                date = today,
                period = "P1",
                absentTeacherId = "teacher_clara",
                absentTeacherName = "Mrs. Clara Oswald",
                reliefTeacherId = "teacher_sarah",
                reliefTeacherName = "Ms. Sarah Jenkins",
                classRoom = "Lab 2",
                subject = "Chemistry",
                grade = "Grade 11A",
                lessonNotes = "Worksheet on Periodic Table. Keep them focused please, they have a quiz tomorrow.",
                status = "Pending"
            ),
            ReliefAssignment(
                id = "assignment_2",
                date = today,
                period = "P4",
                absentTeacherId = "teacher_clara",
                absentTeacherName = "Mrs. Clara Oswald",
                reliefTeacherId = "",
                reliefTeacherName = "",
                classRoom = "Lab 2",
                subject = "Chemistry",
                grade = "Grade 11B",
                lessonNotes = "Read Chapter 4 on Chemical Bonds and summarize key concepts.",
                status = "Pending"
            )
        )
    }

    // --- REPOSITORY IMPLEMENTATIONS ---

    override fun getUsersFlow(): Flow<List<User>> {
        if (_isMockMode.value || firestore == null) {
            return mockUsers.asStateFlow()
        }

        // Real Firestore query flow
        return callbackFlow {
            val listenerRegistration = firestore!!.collection("users")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val users = mutableListOf<User>()
                        for (doc in snapshot.documents) {
                            try {
                                val id = doc.id
                                val name = doc.getString("name") ?: ""
                                val email = doc.getString("email") ?: ""
                                val department = doc.getString("department") ?: ""
                                val role = doc.getString("role") ?: "Teacher"
                                
                                // Parse the nested Map regularTimetable
                                val rawTimetable = doc.get("regularTimetable") as? Map<*, *>
                                val timetable = mutableMapOf<String, ClassDetails>()
                                rawTimetable?.forEach { (key, value) ->
                                    val periodKey = key as? String ?: ""
                                    val classMap = value as? Map<*, *>
                                    if (periodKey.isNotEmpty() && classMap != null) {
                                        val subject = classMap["subject"] as? String ?: ""
                                        val grade = classMap["grade"] as? String ?: ""
                                        val classRoom = classMap["classRoom"] as? String ?: ""
                                        timetable[periodKey] = ClassDetails(subject, grade, classRoom)
                                    }
                                }
                                users.add(User(id, name, email, department, role, timetable))
                            } catch (e: Exception) {
                                Log.e(TAG, "Error parsing user doc ${doc.id}: ${e.message}")
                            }
                        }
                        trySend(users)
                    }
                }
            awaitClose { listenerRegistration.remove() }
        }
    }

    override fun getReliefAssignmentsFlow(date: String): Flow<List<ReliefAssignment>> {
        if (_isMockMode.value || firestore == null) {
            return callbackFlow {
                val subscription = mockAssignments.collect { list ->
                    trySend(list.filter { it.date == date })
                }
                awaitClose { /* No-op, handled by coroutine scope */ }
            }
        }

        // Real Firestore real-time query for specific date
        return callbackFlow {
            val listenerRegistration = firestore!!.collection("relief_assignments")
                .whereEqualTo("date", date)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val assignments = snapshot.documents.mapNotNull { doc ->
                            try {
                                val id = doc.id
                                val d = doc.getString("date") ?: ""
                                val p = doc.getString("period") ?: ""
                                val absentId = doc.getString("absentTeacherId") ?: ""
                                val absentName = doc.getString("absentTeacherName") ?: ""
                                val reliefId = doc.getString("reliefTeacherId") ?: ""
                                val reliefName = doc.getString("reliefTeacherName") ?: ""
                                val cr = doc.getString("classRoom") ?: ""
                                val sub = doc.getString("subject") ?: ""
                                val gr = doc.getString("grade") ?: ""
                                val notes = doc.getString("lessonNotes") ?: ""
                                val status = doc.getString("status") ?: "Pending"
                                ReliefAssignment(id, d, p, absentId, absentName, reliefId, reliefName, cr, sub, gr, notes, status)
                            } catch (e: Exception) {
                                Log.e(TAG, "Error parsing ReliefAssignment doc ${doc.id}: ${e.message}")
                                null
                            }
                        }
                        trySend(assignments)
                    }
                }
            awaitClose { listenerRegistration.remove() }
        }
    }

    override suspend fun saveReliefAssignment(assignment: ReliefAssignment): Result<Unit> {
        return try {
            val id = assignment.id.ifEmpty { UUID.randomUUID().toString() }
            val resolvedAssignment = assignment.copy(id = id)

            if (_isMockMode.value || firestore == null) {
                val current = mockAssignments.value.toMutableList()
                // Remove existing with same ID if exists (edit mode)
                current.removeAll { it.id == id }
                current.add(resolvedAssignment)
                mockAssignments.value = current
                Log.d(TAG, "Saved ReliefAssignment in-memory: $resolvedAssignment")
                Result.success(Unit)
            } else {
                // Real Firestore WRITE
                val data = hashMapOf(
                    "date" to resolvedAssignment.date,
                    "period" to resolvedAssignment.period,
                    "absentTeacherId" to resolvedAssignment.absentTeacherId,
                    "absentTeacherName" to resolvedAssignment.absentTeacherName,
                    "reliefTeacherId" to resolvedAssignment.reliefTeacherId,
                    "reliefTeacherName" to resolvedAssignment.reliefTeacherName,
                    "classRoom" to resolvedAssignment.classRoom,
                    "subject" to resolvedAssignment.subject,
                    "grade" to resolvedAssignment.grade,
                    "lessonNotes" to resolvedAssignment.lessonNotes,
                    "status" to resolvedAssignment.status
                )
                firestore!!.collection("relief_assignments")
                    .document(id)
                    .set(data)
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save relief assignment: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun deleteReliefAssignment(id: String): Result<Unit> {
        return try {
            if (_isMockMode.value || firestore == null) {
                val current = mockAssignments.value.toMutableList()
                current.removeAll { it.id == id }
                mockAssignments.value = current
                Result.success(Unit)
            } else {
                firestore!!.collection("relief_assignments")
                    .document(id)
                    .delete()
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete ReliefAssignment: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun updateReliefAssignmentStatus(id: String, status: String): Result<Unit> {
        return try {
            if (_isMockMode.value || firestore == null) {
                val current = mockAssignments.value.map {
                    if (it.id == id) it.copy(status = status) else it
                }
                mockAssignments.value = current
                Result.success(Unit)
            } else {
                firestore!!.collection("relief_assignments")
                    .document(id)
                    .update("status", status)
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update Status: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun initializeSampleDatabase(): Result<Unit> {
        // Uploads the mock data into Firebase Firestore to initialize the remote collection for the user easily
        val fStore = firestore ?: return Result.failure(IllegalStateException("Firestore is not configured."))
        return try {
            mockUsers.value.forEach { user ->
                // Flat map nested Timetables
                val rawTimetable = mutableMapOf<String, Any>()
                user.regularTimetable.forEach { (pKey, details) ->
                    rawTimetable[pKey] = hashMapOf(
                        "subject" to details.subject,
                        "grade" to details.grade,
                        "classRoom" to details.classRoom
                    )
                }

                val userData = hashMapOf(
                    "name" to user.name,
                    "email" to user.email,
                    "department" to user.department,
                    "role" to user.role,
                    "regularTimetable" to rawTimetable
                )
                fStore.collection("users").document(user.id).set(userData)
            }

            mockAssignments.value.forEach { assignment ->
                val data = hashMapOf(
                    "date" to assignment.date,
                    "period" to assignment.period,
                    "absentTeacherId" to assignment.absentTeacherId,
                    "absentTeacherName" to assignment.absentTeacherName,
                    "reliefTeacherId" to assignment.reliefTeacherId,
                    "reliefTeacherName" to assignment.reliefTeacherName,
                    "classRoom" to assignment.classRoom,
                    "subject" to assignment.subject,
                    "grade" to assignment.grade,
                    "lessonNotes" to assignment.lessonNotes,
                    "status" to assignment.status
                )
                fStore.collection("relief_assignments").document(assignment.id).set(data)
            }

            _isMockMode.value = false
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize sample DB on Firebase: ${e.message}")
            Result.failure(e)
        }
    }
}
