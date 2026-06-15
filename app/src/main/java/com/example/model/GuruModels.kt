package com.example.model

/**
 * Represents a specific class details in a teacher's schedule.
 */
data class ClassDetails(
    val subject: String = "",
    val grade: String = "",
    val classRoom: String = ""
) {
    // Helper to print a short summary of the class
    fun toDisplayText(): String = if (subject.isNotEmpty()) "$grade - $subject ($classRoom)" else "Free Period"
}

/**
 * Represents a school teacher or admin.
 * @property id Unique user ID (from Firebase Auth)
 * @property name Full name of the teacher
 * @property email School email address
 * @property department Department (e.g., Mathematics, Science, English)
 * @property role Role of the user: "Admin" or "Teacher"
 * @property regularTimetable Key-value mapping of period identifiers (e.g., "P1", "P2", "P3", "P4", "P5") to regular class schedules
 */
data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val department: String = "",
    val role: String = "Teacher",
    val regularTimetable: Map<String, ClassDetails> = emptyMap()
) {
    // Check if the teacher is free during a specific period
    fun isFreeDuring(period: String): Boolean {
        val schedule = regularTimetable[period]
        return schedule == null || schedule.subject.isEmpty()
    }
}

/**
 * Represents a substitution/relief assignment for a particular school day.
 * @property id Unique assignment ID
 * @property date Assignment date in "YYYY-MM-DD" format
 * @property period Affected period (e.g., "P1", "P2" etc.)
 * @property absentTeacherId ID of the absent teacher requiring relief
 * @property absentTeacherName Helper field to avoid extra JOIN queries
 * @property reliefTeacherId ID of the assigned substitute/relief teacher (can be empty initially if unassigned)
 * @property reliefTeacherName Helper field for relief teacher's name
 * @property classRoom Class room where the substitution happens
 * @property subject Affected class subject (e.g. Maths)
 * @property grade Affected class grade (e.g. Grade 10)
 * @property lessonNotes Lesson plans or instructions specified by the Admin/Absent teacher
 * @property status Status of the assignment: "Pending" (assigned), "Accepted" (acknowledged by substitute), "Completed" (lesson done)
 */
data class ReliefAssignment(
    val id: String = "",
    val date: String = "",
    val period: String = "",
    val absentTeacherId: String = "",
    val absentTeacherName: String = "",
    val reliefTeacherId: String = "",
    val reliefTeacherName: String = "",
    val classRoom: String = "",
    val subject: String = "",
    val grade: String = "",
    val lessonNotes: String = "",
    val status: String = "Pending"
)
