package ru.fixprice.rnd.sqlitebench.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.fixprice.rnd.sqlitebench.domain.BenchmarkRunner
import ru.fixprice.rnd.sqlitebench.domain.BenchmarkStats

@Composable
internal fun BenchmarkApp() {
    val context = LocalContext.current.applicationContext
    val coroutineScope = rememberCoroutineScope()
    val runner = remember(context) { BenchmarkRunner(context = context) }

    var isRunning by remember { mutableStateOf(false) }
    var selectedPasses by remember { mutableIntStateOf(5) }
    var lastIterations by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf<List<BenchmarkStats>>(emptyList()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "SQLite Bench RND",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            item {
                Text(
                    text = "Стенд меряет ровно один сценарий: одно и то же поле читается в цикле из одной строки одной таблицы.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            item {
                Text(
                    text = "Сравнение идёт между plain SQLite, encrypted SQLCipher и cached in memory.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            item {
                PassSelector(
                    selectedPasses = selectedPasses,
                    onSelectPasses = { selectedPasses = it },
                )
            }
            item {
                PresetSelector(
                    isRunning = isRunning,
                    onRun = { iterations ->
                        coroutineScope.launch {
                            isRunning = true
                            errorText = null
                            lastIterations = iterations
                            runCatching {
                                runner.run(
                                    iterations = iterations,
                                    passes = selectedPasses,
                                )
                            }.onSuccess {
                                results = it
                            }.onFailure { throwable ->
                                results = emptyList()
                                errorText = throwable.stackTraceToString()
                            }
                            isRunning = false
                        }
                    },
                )
            }

            if (isRunning) {
                item {
                    RunningCard()
                }
            }

            if (lastIterations > 0) {
                item {
                    Text(
                        text = "Последний прогон: $lastIterations reads, $selectedPasses passes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            items(results) { item ->
                ResultCard(stats = item)
            }

            if (errorText != null) {
                item {
                    ErrorCard(errorText = errorText.orEmpty())
                }
            }
        }
    }
}

@Composable
private fun PassSelector(
    selectedPasses: Int,
    onSelectPasses: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Количество проходов",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(3, 5, 10).forEach { passes ->
                Button(
                    onClick = { onSelectPasses(passes) },
                ) {
                    Text(
                        text = if (passes == selectedPasses) "$passes selected" else "$passes passes",
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetSelector(
    isRunning: Boolean,
    onRun: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Сценарии",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(20, 100).forEach { iterations ->
                Button(
                    onClick = { onRun(iterations) },
                    enabled = !isRunning,
                ) {
                    Text(text = "$iterations reads")
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(1000, 10000).forEach { iterations ->
                Button(
                    onClick = { onRun(iterations) },
                    enabled = !isRunning,
                ) {
                    Text(text = "$iterations reads")
                }
            }
        }
    }
}

@Composable
private fun RunningCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator()
            Text(
                text = "Идёт прогон. Экран считает среднее время по нескольким проходам.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ResultCard(
    stats: BenchmarkStats,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stats.scenario.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stats.scenario.summary,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "avg: ${stats.averageMs.formatMillis()} ms",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "min: ${stats.minMs.formatMillis()} ms",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "max: ${stats.maxMs.formatMillis()} ms",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "avg per read: ${stats.averagePerReadUs.formatMicros()} us",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ErrorCard(
    errorText: String,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Ошибка запуска",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun Double.formatMillis(): String {
    return String.format("%.3f", this)
}

private fun Double.formatMicros(): String {
    return String.format("%.3f", this)
}
