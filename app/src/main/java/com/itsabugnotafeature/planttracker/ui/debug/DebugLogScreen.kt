package com.itsabugnotafeature.planttracker.ui.debug

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itsabugnotafeature.planttracker.data.entity.AiDiagnosisLog
import com.itsabugnotafeature.planttracker.data.entity.AuditLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugLogScreen(
    viewModel: DebugLogViewModel,
    onNavigateBack: () -> Unit
) {
    val auditLogs by viewModel.auditLogs.collectAsState()
    val aiLogs by viewModel.aiLogs.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Debug Logs") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = viewModel.selectedTab == DebugTab.AUDIT,
                    onClick = { viewModel.selectedTab = DebugTab.AUDIT },
                    label = { Text("Audit Log (${auditLogs.size})") }
                )
                FilterChip(
                    selected = viewModel.selectedTab == DebugTab.AI_LOG,
                    onClick = { viewModel.selectedTab = DebugTab.AI_LOG },
                    label = { Text("AI Log (${aiLogs.size})") }
                )
            }

            when (viewModel.selectedTab) {
                DebugTab.AUDIT -> AuditLogTable(auditLogs)
                DebugTab.AI_LOG -> AiLogTable(aiLogs)
            }
        }
    }
}

@Composable
private fun AuditLogTable(logs: List<AuditLog>) {
    if (logs.isEmpty()) {
        Text(
            "No audit log entries.",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeaderCell("Time", 140)
                HeaderCell("Plant", 50)
                HeaderCell("Action", 120)
                HeaderCell("Details", 200)
            }
            HorizontalDivider()
        }
        items(logs, key = { it.id }) { log ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DataCell(dateFormat.format(Date(log.timestamp)), 140)
                DataCell(log.plantId?.toString() ?: "—", 50)
                DataCell(log.action, 120)
                DataCell(log.details ?: "—", 200)
            }
        }
    }
}

@Composable
private fun AiLogTable(logs: List<AiDiagnosisLog>) {
    if (logs.isEmpty()) {
        Text(
            "No AI diagnosis logs.",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeaderCell("Time", 140)
                HeaderCell("Plant", 50)
                HeaderCell("Img", 30)
                HeaderCell("Prompt", 300)
                HeaderCell("Response", 300)
            }
            HorizontalDivider()
        }
        items(logs, key = { it.id }) { log ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DataCell(dateFormat.format(Date(log.createdAt)), 140)
                DataCell(log.plantId.toString(), 50)
                DataCell(if (log.hadImage) "Y" else "N", 30)
                DataCell(log.prompt.replace('\n', ' '), 300)
                DataCell(log.response.replace('\n', ' '), 300)
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, widthDp: Int) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier.width(widthDp.dp).padding(vertical = 4.dp)
    )
}

@Composable
private fun DataCell(text: String, widthDp: Int) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(widthDp.dp).padding(vertical = 2.dp)
    )
}
