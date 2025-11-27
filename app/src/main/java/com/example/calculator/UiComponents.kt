package com.example.calculator

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun CalculatorScreen(
    uiState: UiState,
    onButton: (String) -> Unit,
    onEvaluate: () -> Unit,
    onToggleMode: () -> Unit,
    onUseHistory: (String) -> Unit,
    // The onClear and onOpenSettings parameters are not used here, but kept for signature consistency
    onClear: () -> Unit,
    onOpenSettings: () -> Unit
) {
    // State to control the visibility of the history dialog
    var showHistory by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Show the History Dialog when showHistory is true
    if (showHistory) {
        HistoryDialog(
            history = uiState.history,
            onUse = onUseHistory,
            onDismiss = { showHistory = false }
        )
    }

    if (isLandscape) {
        // Landscape layout remains the same
        Row(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Display(
                    value = uiState.display,
                    onHistoryClick = { showHistory = true } // Pass handler to show dialog
                )
                ButtonsGrid(uiState, onButton, onEvaluate, onToggleMode)
            }
            // In landscape, we can still show the panel directly
            HistoryPanel(uiState.history, onUseHistory, Modifier.weight(0.6f))
        }
    } else {
        // CORRECTED: Portrait layout simplified. History is now a dialog.
        Column(modifier = Modifier.fillMaxSize()) {
            Display(
                value = uiState.display,
                modifier = Modifier.weight(0.35f), // Give more space to display
                onHistoryClick = { showHistory = true }
            )
            ButtonsGrid(
                uiState,
                onButton,
                onEvaluate,
                onToggleMode,
                modifier = Modifier.weight(0.65f) // Buttons get the rest of the space
            )
        }
    }
}

@Composable
fun Display(
    value: String,
    modifier: Modifier = Modifier,
    onHistoryClick: () -> Unit = {} // Add a callback for the history icon
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // History icon button at the top-start (top-left)
        IconButton(
            onClick = onHistoryClick,
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Icon(Icons.Default.History, contentDescription = "View History")
        }

        Text(
            text = value,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomEnd) // Align text to the bottom-end
                .padding(horizontal = 8.dp, vertical = 4.dp),
            fontSize = 48.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            textAlign = TextAlign.End,
            lineHeight = 56.sp
        )
    }
}


@Composable
fun ButtonsGrid(
    uiState: UiState,
    onButton: (String) -> Unit,
    onEvaluate: () -> Unit,
    onToggleMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = if (uiState.scientific) scientificLayout() else standardLayout()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (cell in row) {
                    CalculatorButton(label = cell, modifier = Modifier.weight(1f)) {
                        when (cell) {
                            // The onClear callback is not used here, "C" is handled by onButton
                            "C" -> onButton("C")
                            "⌫" -> onButton("⌫")
                            "=" -> onEvaluate()
                            "Sc" -> onToggleMode()
                            else -> onButton(cell)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalculatorButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(72.dp), // Maintained larger button height
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(text = label, fontSize = 24.sp)
    }
}

// This is now a helper for the Dialog
@Composable
fun HistoryPanel(history: List<String>, onUse: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.History, contentDescription = "History")
            Text(
                text = "History",
                modifier = Modifier.padding(start = 8.dp),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        if (history.isEmpty()) {
            Text("No history yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn {
                items(history) { item ->
                    Text(
                        text = item,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUse(item) }
                            .padding(vertical = 12.dp)
                    )
                }
            }
        }
    }
}

// NEW: A Dialog to host the HistoryPanel
@Composable
fun HistoryDialog(
    history: List<String>,
    onUse: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp, max = 400.dp), // Give dialog a reasonable size
            shape = RoundedCornerShape(16.dp),
        ) {
            HistoryPanel(history = history, onUse = {
                onUse(it)
                onDismiss() // Close dialog after using a history item
            })
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: UiState,
    onToggleSound: () -> Unit,
    onToggleHaptic: () -> Unit,
    onPrecisionChange: (Int) -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Settings", style = MaterialTheme.typography.headlineSmall)
            Button(onClick = onClose) { Text("Close") }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sound", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = uiState.soundEnabled, onCheckedChange = { onToggleSound() })
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Haptics", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = uiState.hapticsEnabled, onCheckedChange = { onToggleHaptic() })
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("Precision: ${uiState.precision}", style = MaterialTheme.typography.bodyLarge)
        Slider(
            value = uiState.precision.toFloat(),
            onValueChange = { onPrecisionChange(it.toInt()) },
            valueRange = 0f..12f,
            steps = 11
        )
    }
}


// --- Layout Definitions ---

fun standardLayout(): List<List<String>> {
    return listOf(
        listOf("C", "⌫", "%", "/"),
        listOf("7", "8", "9", "*"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("Sci", "0", ".", "=")
    )
}

fun scientificLayout(): List<List<String>> {
    return listOf(
        listOf("sin", "cos", "tan", "√"),
        listOf("C", "⌫", "%", "/"),
        listOf("7", "8", "9", "*"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("Sci", "0", ".", "=")
    )
}
