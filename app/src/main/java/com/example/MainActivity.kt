package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AdminScreen
import com.example.ui.TeacherScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.GuruReliefViewModel
import com.example.viewmodel.GuruUiEvent

class MainActivity : ComponentActivity() {
    private val viewModel: GuruReliefViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                GuruReliefApp(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuruReliefApp(
    viewModel: GuruReliefViewModel
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val allUsers by viewModel.usersList.collectAsStateWithLifecycle()
    val isMock = viewModel.isMockMode

    // Navigation Tab state: 0 = Admin Board, 1 = My Teacher Timetable
    var selectedTab by remember { mutableStateOf(0) }
    var showProfileSelector by remember { mutableStateOf(false) }

    // Listen to ViewModel events (Toasts/Confirmations)
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is GuruUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is GuruUiEvent.AssignmentSaved -> {
                    selectedTab = 0 // Switch back to see assignments list automatically
                }
            }
        }
    }

    // Auto-update tab when role changes (convenience for testers)
    LaunchedEffect(currentUser) {
        currentUser?.let {
            if (it.role == "Admin") {
                selectedTab = 0
            } else {
                selectedTab = 1
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column {
                // Top Master Status & Controls Banner
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "Guru Relief",
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "Daily Substitution Manager",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { viewModel.toggleFirebaseMode() },
                            modifier = Modifier.testTag("database_mode_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isMock) Icons.Default.Info else Icons.Default.CheckCircle,
                                contentDescription = "Toggle Database Mode",
                                tint = if (isMock) Color.Gray else Color(0xFF2E7D32)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showProfileSelector = true },
                            modifier = Modifier.testTag("activate_profile_trigger")
                        ) {
                            Icon(
                                Icons.Default.AccountCircle,
                                contentDescription = "Active Profile Info",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Current Persona Status Indicator Line
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                size = 14.dp,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "Viewing as: ${currentUser?.name ?: "Loading.."} (${currentUser?.role ?: "Guest"})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { showProfileSelector = true }
                        ) {
                            Text(
                                text = "Switch",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                size = 14.dp,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            // Standard Bottom Navigation Bar respecting insets
            NavigationBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("app_navigation_bar"),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Create, contentDescription = "Admin View") },
                    label = { Text("Admin Panel") },
                    modifier = Modifier.testTag("nav_tab_admin")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Timetable View") },
                    label = { Text("My Timetable") },
                    modifier = Modifier.testTag("nav_tab_teacher")
                )
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Main screen selector
                @OptIn(ExperimentalAnimationApi::class)
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally { width -> width } + fadeIn()) togetherWith
                                    (slideOutHorizontally { width -> -width } + fadeOut())
                        } else {
                            (slideInHorizontally { width -> -width } + fadeIn()) togetherWith
                                    (slideOutHorizontally { width -> width } + fadeOut())
                        }
                    },
                    label = "tab_switching"
                ) { targetTab ->
                    when (targetTab) {
                        0 -> AdminScreen(viewModel = viewModel)
                        1 -> TeacherScreen(viewModel = viewModel)
                    }
                }

                // Persona Selector Bottom Slider Shelf
                if (showProfileSelector) {
                    AlertDialog(
                        onDismissRequest = { showProfileSelector = false },
                        icon = { Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(36.dp)) },
                        title = { Text("School Persona Simulator") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Select any workspace user to instantly simulate their dashboard viewpoint inside Guru Relief:",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(allUsers) { u ->
                                        val isCurrent = u.id == currentUser?.id
                                        Card(
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                            border = if (isCurrent) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                            modifier = Modifier
                                                .width(130.dp)
                                                .clickable {
                                                    viewModel.selectUserRole(u.id)
                                                    showProfileSelector = false
                                                }
                                                .testTag("persona_choice_${u.id}")
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = u.name,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    maxLines = 1
                                                )
                                                Text(u.role, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                                                Text(u.department, fontSize = 9.sp, color = Color.Gray, maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                Divider(modifier = Modifier.padding(vertical = 4.dp))
                                
                                Text(
                                    text = "Database Operations:",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isMock) "Mode: Mock (Offline)" else "Mode: Firestore Live",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                            Switch(
                                                checked = !isMock,
                                                onCheckedChange = { viewModel.toggleFirebaseMode() },
                                                thumbContent = {
                                                    Icon(
                                                        imageVector = if (isMock) Icons.Default.Info else Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                                    )
                                                }
                                            )
                                        }
                                        
                                        Spacer(modifier = Modifier.height(4.dp))
                                        
                                        FilledTonalButton(
                                            onClick = {
                                                viewModel.uploadSamplesToFirestore()
                                                showProfileSelector = false
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Initialize Firestore Schema with Samples", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            Button(onClick = { showProfileSelector = false }) {
                                Text("Close")
                            }
                        }
                    )
                }
            }
        }
    }
}

// Help size helper
@Composable
fun Icon(imageVector: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String?, size: androidx.compose.ui.unit.Dp, tint: Color = LocalContentColor.current) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(size)
    )
}

// Backward-compatible composable for unit and screenshot testing
@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(text = "Hello $name!", modifier = modifier)
}

