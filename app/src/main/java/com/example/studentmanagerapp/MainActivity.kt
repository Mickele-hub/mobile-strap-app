package com.example.studentmanagerapp

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.google.gson.Gson
import kotlinx.coroutines.launch
import retrofit2.HttpException

sealed class Screen(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    object Statistics : Screen("statistics", "Statistiques", Icons.Filled.BarChart)
    object Students : Screen("students", "Étudiants", Icons.Filled.People)
}

data class StrapiError(val error: StrapiErrorDetails)
data class StrapiErrorDetails(val status: Int, val name: String, val message: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                MainApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp() {
    val navController = rememberNavController()
    val items = listOf(Screen.Statistics, Screen.Students)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Shared student state
    val students = remember { mutableStateListOf<Student>() }
    val showAddDialogState = remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isOperationPending by remember { mutableStateOf(false) }
    var currentSort by remember { mutableStateOf("name:asc") }

    val sortLabel = when (currentSort) {
        "name:asc" -> "Nom (A-Z)"
        "name:desc" -> "Nom (Z-A)"
        "average:asc" -> "Note croissante"
        "average:desc" -> "Note décroissante"
        else -> ""
    }

    fun parseStrapiError(e: Exception): String {
        return if (e is HttpException) {
            try {
                val errorBody = e.response()?.errorBody()?.string()
                val strapiError = Gson().fromJson(errorBody, StrapiError::class.java)
                when {
                    strapiError.error.message.contains("unique", ignoreCase = true) -> 
                        "Ce numéro matricule est déjà utilisé."
                    else -> strapiError.error.message
                }
            } catch (ex: Exception) {
                "Erreur serveur (${e.code()})"
            }
        } else {
            "Erreur de connexion. Vérifiez votre internet."
        }
    }

    fun refreshData() {
        scope.launch {
            isRefreshing = true
            try {
                Log.d("MainApp", "Fetching data from Strapi...")
                val response = RetrofitClient.instance.getStudents()
                Log.d("MainApp", "Response received successfully")
                Log.d("MainApp", "Data size: ${response.data.size}")
                
                students.clear()
                students.addAll(response.data)
                Log.d("MainApp", "Students list updated with ${students.size} items")
                
                // Log des étudiants pour debug
                students.forEachIndexed { index, student ->
                    Log.d("MainApp", "Student $index: ${student.nom} (${student.number}) - Math: ${student.noteMath}, Phys: ${student.notePhys}, Moyenne: ${student.moyenne}")
                }
                
            } catch (e: Exception) {
                Log.e("MainApp", "Error fetching data", e)
                Toast.makeText(context, parseStrapiError(e), Toast.LENGTH_LONG).show()
            } finally {
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(currentSort) {
        refreshData()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = when (currentRoute) {
                                Screen.Statistics.route -> "Statistiques"
                                Screen.Students.route -> "Étudiants"
                                else -> "EtuManager"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (currentRoute == Screen.Students.route) {
                            Text(
                                text = "${students.size} étudiant${if (students.size > 1) "s" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    }
                },
                actions = {
                    if (currentRoute == Screen.Students.route) {
                        var showMenu by remember { mutableStateOf(false) }
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Trier")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Nom (A-Z)") },
                                leadingIcon = { 
                                    RadioButton(selected = currentSort == "name:asc", onClick = null)
                                },
                                onClick = { currentSort = "name:asc"; showMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Nom (Z-A)") },
                                leadingIcon = { 
                                    RadioButton(selected = currentSort == "name:desc", onClick = null)
                                },
                                onClick = { currentSort = "name:desc"; showMenu = false }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Note (Croissante)") },
                                leadingIcon = { 
                                    RadioButton(selected = currentSort == "average:asc", onClick = null)
                                },
                                onClick = { currentSort = "average:asc"; showMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Note (Décroissante)") },
                                leadingIcon = { 
                                    RadioButton(selected = currentSort == "average:desc", onClick = null)
                                },
                                onClick = { currentSort = "average:desc"; showMenu = false }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar {
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == Screen.Students.route) {
                FloatingActionButton(
                    onClick = { showAddDialogState.value = true },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Ajouter un étudiant")
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { refreshData() }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Current sorting indicator chip
                    if (currentRoute == Screen.Students.route && students.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.FilterList,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Trié par : ",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = sortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Screen.Students.route,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Screen.Statistics.route) {
                            StatisticsScreen(students = students)
                        }
                        composable(Screen.Students.route) {
                            StudentsScreen(
                                students = students,
                                showAddDialog = showAddDialogState.value,
                                onDismissDialog = { showAddDialogState.value = false },
                                onStudentAdded = { student ->
                                    scope.launch {
                                        isOperationPending = true
                                        try {
                                            val response = RetrofitClient.instance.addStudent(StrapiRequest(student))
                                            students.add(response.data)
                                            showAddDialogState.value = false
                                            Toast.makeText(context, "Étudiant ajouté !", Toast.LENGTH_SHORT).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(context, parseStrapiError(e), Toast.LENGTH_LONG).show()
                                        } finally {
                                            isOperationPending = false
                                        }
                                    }
                                },
                                onStudentUpdated = { index, student ->
                                    val docId = students[index].documentId
                                    if (docId != null) {
                                        scope.launch {
                                            isOperationPending = true
                                            try {
                                                val response = RetrofitClient.instance.updateStudent(docId, StrapiRequest(student))
                                                students[index] = response.data
                                                Toast.makeText(context, "Modifié avec succès !", Toast.LENGTH_SHORT).show()
                                            } catch (e: Exception) {
                                                Toast.makeText(context, parseStrapiError(e), Toast.LENGTH_LONG).show()
                                            } finally {
                                                isOperationPending = false
                                            }
                                        }
                                    }
                                },
                                onStudentDeleted = { index ->
                                    val docId = students[index].documentId
                                    if (docId != null) {
                                        scope.launch {
                                            isOperationPending = true
                                            try {
                                                RetrofitClient.instance.deleteStudent(docId)
                                                students.removeAt(index)
                                                Toast.makeText(context, "Supprimé !", Toast.LENGTH_SHORT).show()
                                            } catch (e: Exception) {
                                                Toast.makeText(context, parseStrapiError(e), Toast.LENGTH_LONG).show()
                                            } finally {
                                                isOperationPending = false
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
            
            // Global Loading Overlay for operations (Delete/Add/Edit)
            if (isOperationPending) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black.copy(alpha = 0.3f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}