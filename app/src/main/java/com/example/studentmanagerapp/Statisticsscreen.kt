package com.example.studentmanagerapp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StatisticsScreen(students: List<Student>) {
    val average = if (students.isEmpty()) 0f else students.map { it.moyenne }.average().toFloat()
    val min = if (students.isEmpty()) 0f else students.minOf { it.moyenne }
    val max = if (students.isEmpty()) 0f else students.maxOf { it.moyenne }
    
    val admisCount = students.count { it.moyenne >= 10f }
    val redoublantCount = students.count { it.moyenne in 5f..9.99f }
    val exclusCount = students.count { it.moyenne < 5f }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary stats row centered
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                label = "MOYENNE",
                value = if (students.isEmpty()) "-" else "%.2f".format(average),
                icon = Icons.Filled.BarChart,
                iconColor = Color(0xFF2196F3),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "MIN",
                value = if (students.isEmpty()) "-" else "%.2f".format(min),
                icon = Icons.AutoMirrored.Filled.TrendingDown,
                iconColor = Color(0xFFF44336),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "MAX",
                value = if (students.isEmpty()) "-" else "%.2f".format(max),
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                iconColor = Color(0xFF4CAF50),
                modifier = Modifier.weight(1f)
            )
        }

        // Admis / Redoublant / Exclus cards centered
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusCard(
                count = admisCount,
                label = "ADMIS",
                color = Color(0xFF4CAF50),
                bgColor = Color(0xFFE8F5E9),
                modifier = Modifier.weight(1f)
            )
            StatusCard(
                count = redoublantCount,
                label = "REDOUBLANTS",
                color = Color(0xFFFF9800),
                bgColor = Color(0xFFFFF3E0),
                modifier = Modifier.weight(1f)
            )
            StatusCard(
                count = exclusCount,
                label = "EXCLUS",
                color = Color(0xFFF44336),
                bgColor = Color(0xFFFFEBEE),
                modifier = Modifier.weight(1f)
            )
        }

        // Bar Chart
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally // Center the title and content
            ) {
                Text(
                    text = "Statistiques de classe",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (students.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aucune donnée à afficher",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    BarChart(
                        values = listOf(
                            "Min" to min,
                            "Moyenne" to average,
                            "Max" to max
                        ),
                        colors = listOf(
                            Color(0xFFF44336),
                            Color(0xFF2196F3),
                            Color(0xFF4CAF50)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                }
            }
        }

        // Distribution chart
        if (students.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Distribution des notes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    // Grade ranges
                    val ranges = listOf(
                        "0-5" to exclusCount,
                        "5-10" to redoublantCount,
                        "10-20" to admisCount
                    )
                    ranges.forEach { (label, count) ->
                        val pct = if (students.isEmpty()) 0f else count.toFloat() / students.size
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.width(36.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.width(20.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusCard(
    count: Int,
    label: String,
    color: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = count.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun BarChart(
    values: List<Pair<String, Float>>,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    val maxValue = 20f
    val barColors = colors + List(maxOf(0, values.size - colors.size)) { Color.Gray }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier
            .weight(1f)
            .fillMaxWidth()) {
            val barWidth = size.width / (values.size * 2f)
            val totalWidth = values.size * (barWidth + barWidth) - barWidth
            val startX = (size.width - totalWidth) / 2

            values.forEachIndexed { i, (_, value) ->
                val barHeight = (value / maxValue) * size.height
                val x = startX + i * (barWidth + barWidth)
                drawRect(
                    color = barColors[i],
                    topLeft = Offset(x, size.height - barHeight),
                    size = Size(barWidth, barHeight)
                )
            }
        }
        // X-axis labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            values.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}