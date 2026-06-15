package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ReliefAssignment
import com.example.model.User
import com.example.viewmodel.GuruReliefViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    viewModel: GuruReliefViewModel,
    modifier: Modifier = Modifier
) {
    val users by viewModel.usersList.collectAsState()
    val assignments by viewModel.assignmentsList.collectAsState()
    val suggestedTeachers by viewModel.suggestedReliefTeachers.collectAsState()
    
    val selectedAbsent by viewModel.selectedAbsentTeacher.collectAsState()
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()
    val selectedRelief by viewModel.selectedReliefTeacher.collectAsState()
    
    val subject by viewModel.inputSubject.collectAsState()
    val grade by viewModel.inputGrade.collectAsState()
    val classRoom by viewModel.inputClassRoom.collectAsState()
    val notes by viewModel.inputLessonNotes.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    val absentError by viewModel.absentTeacherError.collectAsState()
    val reliefError by viewModel.reliefTeacherError.collectAsState()
    val subjectError by viewModel.subjectError.collectAsState()
    val gradeError by viewModel.gradeError.collectAsState()
    val classRoomError by viewModel.classRoomError.collectAsState()

    var showAbsentDropdown by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
    ) {
        // --- 1. ADMIN HEADER CARD ---
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Admin Mode",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Admin Relief Dashboard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Mark absences, view slot availabilities, and assign substitute relief teachers for today.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // --- 2. ASSIGNMENT SCHEDULER FORM ---
        item {
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assignment_form_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Create Relief Assignment",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // 2a. Absent Teacher Selection (Excluding Admins)
                    Text(
                        text = "1. Select Absent Teacher",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    
                    Box(modifier = Modifier.fillMaxWidth()) {
                        ExposedDropdownMenuBox(
                            expanded = showAbsentDropdown,
                            onExpandedChange = { showAbsentDropdown = it }
                        ) {
                            OutlinedTextField(
                                value = selectedAbsent?.name ?: "Tap to choose absent teacher",
                                onValueChange = {},
                                readOnly = true,
                                isError = absentError != null,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showAbsentDropdown) },
                                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                                    .testTag("absent_teacher_dropdown_trigger")
                            )
                            
                            ExposedDropdownMenu(
                                expanded = showAbsentDropdown,
                                onDismissRequest = { showAbsentDropdown = false },
                                modifier = Modifier.testTag("absent_teacher_dropdown_menu")
                            ) {
                                val teachers = users.filter { it.role == "Teacher" }
                                if (teachers.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("No teachers found.") },
                                        onClick = { showAbsentDropdown = false }
                                    )
                                } else {
                                    teachers.forEach { teacher ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(teacher.name, fontWeight = FontWeight.Bold)
                                                    Text(teacher.department, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                                }
                                            },
                                            onClick = {
                                                viewModel.selectedAbsentTeacher.value = teacher
                                                viewModel.onAbsentTeacherOrPeriodChanged()
                                                showAbsentDropdown = false
                                            },
                                            modifier = Modifier.testTag("absent_teacher_item_${teacher.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                    absentError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    // 2b. Period Selection Chips
                    Text(
                        text = "2. Select Affected Period",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    
                    val periods = listOf("P1", "P2", "P3", "P4", "P5")
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(periods) { p ->
                            val isSelected = selectedPeriod == p
                            
                            // Check if selected teacher has a regular class during this period
                            val regClass = selectedAbsent?.regularTimetable?.get(p)
                            val hasRegClass = regClass != null && regClass.subject.isNotEmpty()
                            
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    viewModel.selectedPeriod.value = p
                                    viewModel.onAbsentTeacherOrPeriodChanged()
                                },
                                label = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(p, fontWeight = FontWeight.Bold)
                                        if (hasRegClass && selectedAbsent != null) {
                                            Text(
                                                text = regClass!!.subject.take(6) + "..",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 9.sp
                                            )
                                        } else if (selectedAbsent != null) {
                                            Text("Free", style = MaterialTheme.typography.bodySmall, fontSize = 9.sp)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("period_chip_$p")
                            )
                        }
                    }

                    // Dynamic Alert showing details of absent teacher's regular class for this period
                    selectedAbsent?.let { teacher ->
                        val currentSlot = teacher.regularTimetable[selectedPeriod]
                        if (currentSlot != null && currentSlot.subject.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = "Class details",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Regular Schedule for Period ${selectedPeriod}:",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "${currentSlot.grade} • ${currentSlot.subject} in Room ${currentSlot.classRoom}",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        } else if (teacher.name.isNotEmpty()) {
                            Text(
                                text = "Notice: ${teacher.name} has a regular free period during $selectedPeriod.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    // 2c. Suggested Relief Teachers list
                    Text(
                        text = "3. Assign Suggested Relief Teacher",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    
                    if (selectedAbsent == null) {
                        Text(
                            "Choose an absent teacher first to see free replacements.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    } else if (suggestedTeachers.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚠️ No replacement teachers available with a free period for $selectedPeriod. Try another period or assign a free slot teacher.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Suggested substitutes who are currently FREE during $selectedPeriod:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            suggestedTeachers.forEach { teacher ->
                                val isChosen = selectedRelief?.id == teacher.id
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isChosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ),
                                    border = BorderStroke(
                                        width = 2.dp,
                                        color = if (isChosen) MaterialTheme.colorScheme.primary else Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.selectedReliefTeacher.value = teacher }
                                        .testTag("substitute_card_${teacher.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(teacher.name, fontWeight = FontWeight.Bold)
                                            Text(teacher.department, style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (isChosen) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        } else {
                                            Text(
                                                "Select",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    reliefError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    // 2d. Editable Details Form fields - auto populated on choosing period, but customizable!
                    Divider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "4. Confirm Assignment Details",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = subject,
                        onValueChange = { viewModel.inputSubject.value = it },
                        label = { Text("Subject") },
                        isError = subjectError != null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_subject")
                    )
                    subjectError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = grade,
                            onValueChange = { viewModel.inputGrade.value = it },
                            label = { Text("Grade / Class") },
                            isError = gradeError != null,
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_grade")
                        )

                        OutlinedTextField(
                            value = classRoom,
                            onValueChange = { viewModel.inputClassRoom.value = it },
                            label = { Text("Class Room") },
                            isError = classRoomError != null,
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_classroom")
                        )
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (gradeError != null) {
                            Text(
                                gradeError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (classRoomError != null) {
                            Text(
                                classRoomError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { viewModel.inputLessonNotes.value = it },
                        label = { Text("Lesson Notes / Relief Instructions") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_notes")
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { viewModel.submitAssignment() },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_assignment_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                        } else {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Confirm & Publish Assignment", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // --- 3. CURRENT DAILY ACTIVE ASSIGNMENTS HEADER ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Assignments List",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = "${assignments.size} Relief Published",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // --- 4. LIST OF DAILY ACTIVE ASSIGNMENTS ---
        if (assignments.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.List,
                            contentDescription = "Empty",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No relief assignments published for today.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = "Use the form above to record a teacher absence and designate a relief cover teacher.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(assignments) { assignment ->
                ReliefAssignmentCard(
                    assignment = assignment,
                    onDelete = { viewModel.deleteAssignment(assignment.id) },
                    onStatusChange = { newStatus -> viewModel.updateStatus(assignment.id, newStatus) },
                    modifier = Modifier.testTag("assignment_card_${assignment.id}")
                )
            }
        }
    }
}

@Composable
fun ReliefAssignmentCard(
    assignment: ReliefAssignment,
    onDelete: () -> Unit,
    onStatusChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Period Badge
                SuggestionChip(
                    onClick = {},
                    label = { Text(assignment.period, fontWeight = FontWeight.Bold) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )

                // Status Badge Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusColor = when (assignment.status) {
                        "Completed" -> Color(0xFF2E7D32)
                        "Accepted" -> Color(0xFF1565C0)
                        else -> Color(0xFFEF6C00) // Pending
                    }
                    
                    Badge(containerColor = statusColor) {
                        Text(
                            text = assignment.status,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Delete Assignment Button
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Subject detail
            Text(
                text = "${assignment.grade} • ${assignment.subject}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Staff mapping details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1.0f)) {
                    Text(
                        "Absent Teacher",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = Color.Red, modifier = Modifier.size(14.dp))
                        Text(assignment.absentTeacherName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Column(modifier = Modifier.weight(1.0f)) {
                    Text(
                        "Relief Cover",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Green, modifier = Modifier.size(14.dp))
                        Text(assignment.reliefTeacherName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Classroom info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Room: ${assignment.classRoom}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Instructions Text if available
            if (assignment.lessonNotes.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Lesson Notes:",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = assignment.lessonNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Status Toggler Actions for rapid demonstration/testing inside emulator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Change Status:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(end = 6.dp)
                )

                if (assignment.status == "Pending") {
                    TextButton(
                        onClick = { onStatusChange("Accepted") }
                    ) {
                        Text("Accept", fontSize = 12.sp)
                    }
                }
                if (assignment.status == "Accepted") {
                    TextButton(
                        onClick = { onStatusChange("Completed") }
                    ) {
                        Text("Complete", fontSize = 12.sp)
                    }
                }
                if (assignment.status != "Pending") {
                    TextButton(
                        onClick = { onStatusChange("Pending") }
                    ) {
                        Text("Reset Pending", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}
