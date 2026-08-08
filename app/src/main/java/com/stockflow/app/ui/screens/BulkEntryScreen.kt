package com.stockflow.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stockflow.app.viewmodel.StockViewModel

/**
 * Free-text entry for many items at once: paste or type a list, review the parsed rows, save all.
 * Rows arriving from the OCR scanner land straight in the review step.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkEntryScreen(
    viewModel: StockViewModel,
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    var raw by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (drafts.isEmpty()) "Bulk add" else "Review ${drafts.size} entries") },
                navigationIcon = {
                    TextButton(onClick = {
                        viewModel.clearDrafts()
                        onBack()
                    }) { Text("Back") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (drafts.isEmpty()) {
                Text(
                    "One item per line, e.g. \"12 x Bolt M8 @ 4.50\" or \"SKU-201 Paint tin 3\".",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it },
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    label = { Text("Paste or type your list") }
                )
                Button(
                    enabled = raw.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { viewModel.loadDraftsFromText(raw) }
                ) { Text("Parse entries") }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(drafts, key = { index, draft -> "$index-${draft.source}" }) { index, draft ->
                        Card {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = draft.name,
                                        onValueChange = { viewModel.updateDraft(index, draft.copy(name = it)) },
                                        label = { Text("Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { viewModel.removeDraft(index) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove ${draft.name}")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = draft.quantity.toString(),
                                        onValueChange = {
                                            viewModel.updateDraft(
                                                index,
                                                draft.copy(quantity = it.filter(Char::isDigit).toIntOrNull() ?: 0)
                                            )
                                        },
                                        label = { Text("Qty") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                    )
                                    OutlinedTextField(
                                        value = if (draft.price > 0.0) draft.price.toString() else "",
                                        onValueChange = {
                                            viewModel.updateDraft(
                                                index,
                                                draft.copy(price = it.replace(',', '.').toDoubleOrNull() ?: 0.0)
                                            )
                                        },
                                        label = { Text("Price") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                    )
                                    OutlinedTextField(
                                        value = draft.sku,
                                        onValueChange = { viewModel.updateDraft(index, draft.copy(sku = it)) },
                                        label = { Text("SKU") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    "Existing items are matched by SKU or name and topped up; the rest are created.",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { viewModel.commitDrafts { onDone() } }
                ) { Text("Save ${drafts.size} entries") }
            }
        }
    }
}
