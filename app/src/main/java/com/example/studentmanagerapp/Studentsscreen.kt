package com.example.studentmanagerapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun StudentsScreen(
    students: List<Student>,
    showAddDialog: Boolean,
    onDismissDialog: () -> Unit,
    onStudentAdded: (Student) -> Unit,
    onStudentUpdated: (Int, Student) -> Unit,
    onStudentDeleted: (Int) -> Unit
) {
    val editingIndexState = remember { mutableStateOf<Int?>(null) }
    val editingIndex = editingIndexState.value

    // Calcul des statistiques de classe
    val classAverage = if (students.isEmpty()) 0f else students.map { it.moyenne }.average().toFloat()
    val minAverage = if (students.isEmpty()) 0f else students.minOf { it.moyenne }
    val maxAverage = if (students.isEmpty()) 0f else students.maxOf { it.moyenne }

    Box(modifier = Modifier.fillMaxSize()) {
        if (students.isEmpty()) {
            // Empty state
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.School,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Aucun étudiant",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Text(
                    text = "Commencez par ajouter un étudiant",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Tableau des étudiants
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // En-tête du tableau
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Numéro",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(0.8f)
                            )
                            Text(
                                text = "Nom",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1.5f)
                            )
                            Text(
                                text = "Math",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(0.8f)
                            )
                            Text(
                                text = "Phys",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(0.8f)
                            )
                            Text(
                                text = "Moyenne",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Actions",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        
                        HorizontalDivider()
                        
                        // Liste des étudiants
                        LazyColumn(
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(students) { index, student ->
                                StudentTableRow(
                                    student = student,
                                    onEdit = { editingIndexState.value = index },
                                    onDelete = { onStudentDeleted(index) }
                                )
                                if (index < students.size - 1) {
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
                
                // Statistiques de classe
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Moyenne classe",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            Text(
                                text = String.format("%.2f", classAverage),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Note minimale",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            Text(
                                text = String.format("%.2f", minAverage),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF44336)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Note maximale",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            Text(
                                text = String.format("%.2f", maxAverage),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4CAF50)
                            )
                        }
                    }
                }
            }
        }
    }

    // Add Dialog
    if (showAddDialog) {
        StudentDialog(
            title = "Nouvel étudiant",
            initialStudent = null,
            onDismiss = onDismissDialog,
            onConfirm = { student -> onStudentAdded(student) }
        )
    }

    // Edit Dialog
    if (editingIndex != null) {
        StudentDialog(
            title = "Modifier",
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
fun StudentTableRow(
    student: Student,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val admisColor = Color(0xFF4CAF50)
    val redoublantColor = Color(0xFFFF9800)
    val exclusColor = Color(0xFFF44336)
    
    val statusColor = when {
        student.moyenne >= 10f -> admisColor
        student.moyenne >= 5f -> redoublantColor
        else -> exclusColor
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = student.number.toString(),
            modifier = Modifier.weight(0.8f),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = student.nom,
            modifier = Modifier.weight(1.5f),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = String.format("%.1f", student.noteMath),
            modifier = Modifier.weight(0.8f),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = String.format("%.1f", student.notePhys),
            modifier = Modifier.weight(0.8f),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = String.format("%.2f", student.moyenne),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = statusColor
        )
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = "Modifier",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Supprimer",
                    tint = Color(0xFFF44336),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun StudentDialog(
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
        title = { Text(text = title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { 
                        name = it
                        if (errorState.value.isNotEmpty()) errorState.value = ""
                    },
                    label = { Text("Nom complet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteMathText,
                    onValueChange = { 
                        val input = it.replace(",", ".")
                        if (input.isEmpty() || (input.count { c -> c == '.' } <= 1 && input.all { c -> c.isDigit() || c == '.' })) {
                            noteMathText = it
                            if (errorState.value.isNotEmpty()) errorState.value = ""
                        }
                    },
                    label = { Text("Note Math (0 - 20)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                    label = { Text("Note Phys (0 - 20)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error.isNotEmpty()) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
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
                            id = null, // Pour l'ajout, Strapi va générer l'ID
                            documentId = null, // Pour l'ajout, Strapi va générer le documentId
                            number = numAsInt, 
                            nom = name.trim(), 
                            noteMath = noteMath, 
                            notePhys = notePhys
                        ))
                    }
                }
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
        }
    )
}
