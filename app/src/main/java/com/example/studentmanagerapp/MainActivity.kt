package com.example.studentmanagerapp

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.google.gson.Gson
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.text.DecimalFormat
import java.util.Locale

// Classes de données existantes
sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector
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
            ModernStudentAppTheme {
                MainApp()
            }
        }
    }
}

// Thème moderne avec dégradé
@Composable
fun ModernStudentAppTheme(
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = Color(0xFF6366F1),
        secondary = Color(0xFF8B5CF6),
        tertiary = Color(0xFFEC4899),
        background = Color(0xFF0F172A),
        surface = Color(0xFF1E293B),
        surfaceVariant = Color(0xFF334155),
        onPrimary = Color.White,
        onSecondary = Color.White,
        onTertiary = Color.White,
        onBackground = Color(0xFFF1F5F9),
        onSurface = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFFCBD5E1)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(
            headlineLarge = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            ),
            headlineMedium = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            ),
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White
            ),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFFF1F5F9)
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F172A),
                            Color(0xFF1E293B),
                            Color(0xFF334155)
                        )
                    )
                )
        ) {
            content()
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

    // États partagés
    val students = remember { mutableStateListOf<Student>() }
    val showAddDialogState = remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isOperationPending by remember { mutableStateOf(false) }
    var currentSort by remember { mutableStateOf("name:asc") }
    var searchQuery by remember { mutableStateOf("") }

    val sortLabel = when {
        currentSort == "name:asc" -> "Nom (A-Z)"
        currentSort == "name:desc" -> "Nom (Z-A)"
        currentSort == "average:asc" -> "Note croissante"
        currentSort == "average:desc" -> "Note décroissante"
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

    LaunchedEffect(Unit) {
        refreshData()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Filtrer les étudiants selon la recherche
    val filteredStudents = remember(searchQuery, students) {
        if (searchQuery.isBlank()) {
            students
        } else {
            students.filter { student ->
                student.nom.contains(searchQuery, ignoreCase = true) ||
                student.number.toString().contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            AnimatedVisibility(
                visible = true,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
            ) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = when (currentRoute) {
                                    Screen.Statistics.route -> "Statistiques"
                                    Screen.Students.route -> "Étudiants"
                                    else -> "EtuManager"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            if (currentRoute == Screen.Students.route) {
                                Text(
                                    text = "${filteredStudents.size} étudiant${if (filteredStudents.size > 1) "s" else ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        if (currentRoute != Screen.Students.route) {
                            IconButton(onClick = { navController.navigateUp() }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Retour",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentRoute == Screen.Students.route) {
                            IconButton(onClick = { showAddDialogState.value = true }) {
                                Icon(
                                    Icons.Filled.Add,
                                    contentDescription = "Ajouter",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent
                    )
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = true,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                ) {
                    items.forEach { screen ->
                        NavigationBarItem(
                            icon = { 
                                Icon(screen.icon, contentDescription = screen.label)
                            },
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
            }
        },
        floatingActionButton = {
            if (currentRoute == Screen.Students.route && filteredStudents.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAddDialogState.value = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.shadow(16.dp, CircleShape)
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
                NavHost(
                    navController = navController,
                    startDestination = Screen.Students.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(Screen.Statistics.route) {
                        ModernStatisticsScreen(students = students)
                    }
                    composable(Screen.Students.route) {
                        ModernStudentsScreen(
                            students = filteredStudents,
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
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
                                val originalIndex = students.indexOf(filteredStudents[index])
                                val docId = students[originalIndex].documentId
                                if (docId != null) {
                                    scope.launch {
                                        isOperationPending = true
                                        try {
                                            val response = RetrofitClient.instance.updateStudent(docId, StrapiRequest(student))
                                            students[originalIndex] = response.data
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
                                val originalIndex = students.indexOf(filteredStudents[index])
                                val docId = students[originalIndex].documentId
                                if (docId != null) {
                                    scope.launch {
                                        isOperationPending = true
                                        try {
                                            RetrofitClient.instance.deleteStudent(docId)
                                            students.removeAt(originalIndex)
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
    }

    // Dialog d'ajout global
    if (showAddDialogState.value) {
        ModernStudentDialog(
            title = "Nouvel étudiant",
            initialStudent = null,
            onDismiss = { showAddDialogState.value = false },
            onConfirm = { student ->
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
            }
        )
    }
}

// Écran statistiques moderne
@Composable
fun ModernStatisticsScreen(students: List<Student>) {
    val average = if (students.isEmpty()) 0.0 else students.map { it.moyenne }.average()
    val min = if (students.isEmpty()) 0.0 else students.minOf { it.moyenne }
    val max = if (students.isEmpty()) 0.0 else students.maxOf { it.moyenne }
    
    val admisCount = students.count { it.moyenne >= 10f }
    val redoublantCount = students.count { it.moyenne in 5f..9.99f }
    val exclusCount = students.count { it.moyenne < 5f }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Header animé
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Statistiques",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Icon(
                    Icons.Filled.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        item {
            // Cartes de statistiques principales
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Moyenne générale",
                    value = String.format("%.2f", average),
                    icon = Icons.Filled.TrendingUp,
                    iconColor = MaterialTheme.colorScheme.primary
                )
                
                StatCard(
                    title = "Meilleure note",
                    value = String.format("%.2f", max),
                    icon = Icons.Filled.EmojiEvents,
                    iconColor = Color(0xFF10B981)
                )
                
                StatCard(
                    title = "Note la plus basse",
                    value = String.format("%.2f", min),
                    icon = Icons.Filled.TrendingDown,
                    iconColor = Color(0xFFEF4444)
                )
            }
        }

        item {
            // Histogramme des moyennes
            AverageHistogram(
                students = students,
                min = min.toFloat(),
                max = max.toFloat(),
                average = average.toFloat()
            )
        }

        item {
            // Répartition des étudiants
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Répartition des étudiants",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    DistributionRow(
                        label = "Admis (≥10)",
                        count = admisCount,
                        color = Color(0xFF10B981),
                        percentage = if (students.isNotEmpty()) (admisCount * 100 / students.size) else 0
                    )
                    
                    DistributionRow(
                        label = "Redoublant (5-9.99)",
                        count = redoublantCount,
                        color = Color(0xFFF59E0B),
                        percentage = if (students.isNotEmpty()) (redoublantCount * 100 / students.size) else 0
                    )
                    
                    DistributionRow(
                        label = "Exclus (<5)",
                        count = exclusCount,
                        color = Color(0xFFEF4444),
                        percentage = if (students.isNotEmpty()) (exclusCount * 100 / students.size) else 0
                    )
                }
            }
        }

        if (students.isNotEmpty()) {
            item {
                // Liste des meilleurs étudiants
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text(
                            text = "Top 5 des étudiants",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                        
                        students
                            .sortedByDescending { it.moyenne }
                            .take(5)
                            .forEachIndexed { index, student ->
                                TopStudentItem(
                                    rank = index + 1,
                                    student = student,
                                    isTop = index == 0
                                )
                            }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        iconColor.copy(alpha = 0.2f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun DistributionRow(
    label: String,
    count: Int,
    color: Color,
    percentage: Int
) {
    Column(
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$count étudiant${if (count > 1) "s" else ""} ($percentage%)",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
        
        // Barre de progression
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                    RoundedCornerShape(4.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(percentage / 100f)
                    .fillMaxHeight()
                    .background(
                        color,
                        RoundedCornerShape(4.dp)
                    )
            )
        }
    }
}

@Composable
fun TopStudentItem(
    rank: Int,
    student: Student,
    isTop: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rang
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        if (isTop) Color(0xFFFFD700) else MaterialTheme.colorScheme.primary,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column {
                Text(
                    text = student.nom,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "N°${student.number}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
        
        Column(
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = String.format("%.2f", student.moyenne),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = if (isTop) Color(0xFFFFD700) else MaterialTheme.colorScheme.primary
            )
            Text(
                text = student.status,
                style = MaterialTheme.typography.bodySmall,
                color = when (student.status) {
                    "ADMIS" -> Color(0xFF10B981)
                    "REDOUBLANT" -> Color(0xFFF59E0B)
                    else -> Color(0xFFEF4444)
                }
            )
        }
    }
}

// Étudiants moderne
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernStudentsScreen(
    students: List<Student>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    showAddDialog: Boolean,
    onDismissDialog: () -> Unit,
    onStudentAdded: (Student) -> Unit,
    onStudentUpdated: (Int, Student) -> Unit,
    onStudentDeleted: (Int) -> Unit
) {
    val editingIndexState = remember { mutableStateOf<Int?>(null) }
    val editingIndex = editingIndexState.value

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Barre de recherche
        SearchBar(
            query = searchQuery,
            onQueryChange = onSearchChange,
            modifier = Modifier.padding(16.dp)
        )

        if (students.isEmpty()) {
            // État vide moderne
            EmptyState(
                onAddStudent = { onStudentAdded(Student(null, null, 0, "", 0f, 0f)) }
            )
        } else {
            // Liste des étudiants
            LazyColumn(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(students) { index, student ->
                    ModernStudentCard(
                        student = student,
                        onEdit = { editingIndexState.value = index },
                        onDelete = { onStudentDeleted(index) }
                    )
                }
            }
        }
    }

    // Dialog d'édition
    if (editingIndex != null) {
        ModernStudentDialog(
            title = "Modifier l'étudiant",
            initialStudent = students.getOrNull(editingIndex),
            onDismiss = { editingIndexState.value = null },
            onConfirm = { student ->
                onStudentUpdated(editingIndex, student)
                editingIndexState.value = null
            }
        )
    }
}

@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text("Rechercher un étudiant...") },
        leadingIcon = {
            Icon(
                Icons.Outlined.Search,
                contentDescription = "Rechercher",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        singleLine = true
    )
}

@Composable
fun EmptyState(
    onAddStudent: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Outlined.PersonAdd,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Aucun étudiant trouvé",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Commencez par ajouter un étudiant",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAddStudent,
            modifier = Modifier.shadow(8.dp, RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Ajouter un étudiant")
        }
    }
}

@Composable
fun ModernStudentCard(
    student: Student,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when {
        student.moyenne >= 10f -> Color(0xFF10B981)
        student.moyenne >= 5f -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clickable { onEdit() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header avec nom et actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = student.nom,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "N°${student.number}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Modifier",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                Color(0xFFEF4444).copy(alpha = 0.2f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Supprimer",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Notes et moyenne
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NoteItem(
                    label = "Math",
                    value = String.format("%.1f", student.noteMath),
                    color = MaterialTheme.colorScheme.primary
                )
                NoteItem(
                    label = "Phys",
                    value = String.format("%.1f", student.notePhys),
                    color = MaterialTheme.colorScheme.secondary
                )
                NoteItem(
                    label = "Moyenne",
                    value = String.format("%.2f", student.moyenne),
                    color = statusColor
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp)),
                    color = statusColor.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = student.status,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                }
            }
        }
    }
}

@Composable
fun NoteItem(
    label: String,
    value: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
fun ModernStudentDialog(
    title: String,
    initialStudent: Student?,
    onDismiss: () -> Unit,
    onConfirm: (Student) -> Unit
) {
    var number by remember { mutableStateOf(initialStudent?.number?.toString() ?: "") }
    var name by remember { mutableStateOf(initialStudent?.nom ?: "") }
    var noteMathText by remember { mutableStateOf(initialStudent?.noteMath?.toString() ?: "") }
    var notePhysText by remember { mutableStateOf(initialStudent?.notePhys?.toString() ?: "") }
    val errorState = remember { mutableStateOf("") }
    val error = errorState.value

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = number,
                    onValueChange = { 
                        if (it.all { char -> char.isDigit() }) {
                            number = it
                            if (errorState.value.isNotEmpty()) errorState.value = "" 
                        }
                    },
                    label = { Text("Numéro étudiant") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                
                OutlinedTextField(
                    value = name,
                    onValueChange = { 
                        name = it
                        if (errorState.value.isNotEmpty()) errorState.value = ""
                    },
                    label = { Text("Nom complet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = noteMathText,
                        onValueChange = { 
                            val input = it.replace(",", ".")
                            if (input.isEmpty() || (input.count { c -> c == '.' } <= 1 && input.all { c -> c.isDigit() || c == '.' })) {
                                noteMathText = it
                                if (errorState.value.isNotEmpty()) errorState.value = ""
                            }
                        },
                        label = { Text("Note Math") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    
                    OutlinedTextField(
                        value = notePhysText,
                        onValueChange = { 
                            val input = it.replace(",", ".")
                            if (input.isEmpty() || (input.count { c -> c == '.' } <= 1 && input.all { c -> c.isDigit() || c == '.' })) {
                                notePhysText = it
                                if (errorState.value.isNotEmpty()) errorState.value = ""
                            }
                        },
                        label = { Text("Note Phys") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                
                if (error.isNotEmpty()) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val noteMath = noteMathText.replace(",", ".").toFloatOrNull()
                    val notePhys = notePhysText.replace(",", ".").toFloatOrNull()
                    val numAsInt = number.toIntOrNull()

                    val errorMessage = when {
                        number.isBlank() -> "Le numéro étudiant est requis"
                        numAsInt == null -> "Le numéro étudiant doit être un entier"
                        name.isBlank() -> "Le nom est requis"
                        noteMath == null -> "Note Math invalide"
                        notePhys == null -> "Note Phys invalide"
                        noteMath !in 0f..20f -> "La note Math doit être entre 0 et 20"
                        notePhys !in 0f..20f -> "La note Phys doit être entre 0 et 20"
                        else -> null
                    }
                    
                    if (errorMessage != null) {
                        errorState.value = errorMessage
                    } else if (noteMath != null && notePhys != null && numAsInt != null) {
                        onConfirm(Student(
                            id = null,
                            documentId = null,
                            number = numAsInt, 
                            nom = name.trim(), 
                            noteMath = noteMath, 
                            notePhys = notePhys
                        ))
                    }
                },
                modifier = Modifier.shadow(4.dp, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (initialStudent == null) "Ajouter" else "Sauvegarder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun AverageHistogram(
    students: List<Student>,
    min: Float,
    max: Float,
    average: Float
) {
    // Créer des plages pour l'histogramme
    val ranges = listOf(
        "0-5" to students.count { it.moyenne < 5f },
        "5-10" to students.count { it.moyenne in 5f..9.99f },
        "10-15" to students.count { it.moyenne in 10f..14.99f },
        "15-20" to students.count { it.moyenne >= 15f }
    )
    
    val maxCount = ranges.maxOfOrNull { it.second } ?: 1

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Distribution des moyennes",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Lignes de statistiques
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatisticRow(label = "Minimum", value = String.format("%.2f", min), color = Color(0xFFEF4444))
                StatisticRow(label = "Moyenne", value = String.format("%.2f", average), color = MaterialTheme.colorScheme.primary)
                StatisticRow(label = "Maximum", value = String.format("%.2f", max), color = Color(0xFF10B981))
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Histogramme
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                ranges.forEach { (range, count) ->
                    val percentage = if (students.isNotEmpty()) (count * 100f / students.size) else 0f
                    val barWidth = if (maxCount > 0) count.toFloat() / maxCount else 0f
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Label de la plage
                        Text(
                            text = range,
                            modifier = Modifier.width(40.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        // Barre de l'histogramme
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                                .background(
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                    RoundedCornerShape(4.dp)
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(barWidth)
                                    .fillMaxHeight()
                                    .background(
                                        getBarColorStatic(range),
                                        RoundedCornerShape(4.dp)
                                    )
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        // Nombre et pourcentage
                        Column(
                            modifier = Modifier.width(60.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${String.format("%.0f", percentage)}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Légende
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LegendItem(color = Color(0xFFEF4444), label = "Échec (<5)")
                LegendItem(color = Color(0xFFF59E0B), label = "Passable (5-10)")
                LegendItem(color = MaterialTheme.colorScheme.primary, label = "Bien (10-15)")
                LegendItem(color = Color(0xFF10B981), label = "Excellent (15-20)")
            }
        }
    }
}

@Composable
fun StatisticRow(
    label: String,
    value: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun LegendItem(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

fun getBarColorStatic(range: String): Color {
    return when (range) {
        "0-5" -> Color(0xFFEF4444)
        "5-10" -> Color(0xFFF59E0B)
        "10-15" -> Color(0xFF6366F1)
        "15-20" -> Color(0xFF10B981)
        else -> Color(0xFF6366F1) // Couleur par défaut statique
    }
}
