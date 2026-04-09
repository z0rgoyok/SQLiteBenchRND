package ru.fixprice.rnd.sqlitebench.domain

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.fixprice.rnd.sqlitebench.data.BenchmarkDriverFactory
import ru.fixprice.rnd.sqlitebench.db.BenchmarkDatabase
import kotlin.system.measureNanoTime

internal class BenchmarkRunner(
    private val context: Context,
) {

    private companion object {
        const val FLAG_ID = 1L
        const val FLAG_VALUE = 1L
    }

    private val driverFactory = BenchmarkDriverFactory(context = context)

    suspend fun run(
        iterations: Int,
        passes: Int = 5,
    ): List<BenchmarkStats> = withContext(Dispatchers.IO) {
        BenchmarkScenario.entries.map { scenario ->
            runScenario(
                scenario = scenario,
                iterations = iterations,
                passes = passes,
            )
        }
    }

    private fun runScenario(
        scenario: BenchmarkScenario,
        iterations: Int,
        passes: Int,
    ): BenchmarkStats {
        val durationsMs: List<Double> = buildList {
            repeat(passes) {
                add(
                    when (scenario) {
                        BenchmarkScenario.PLAIN_SQLITE -> {
                            runDatabasePass(
                                encrypted = false,
                                iterations = iterations,
                            )
                        }

                        BenchmarkScenario.ENCRYPTED_SQLCIPHER -> {
                            runDatabasePass(
                                encrypted = true,
                                iterations = iterations,
                            )
                        }

                        BenchmarkScenario.CACHED_IN_MEMORY -> {
                            runCachedPass(
                                iterations = iterations,
                            )
                        }
                    },
                )
            }
        }

        val averageMs: Double = durationsMs.average()
        return BenchmarkStats(
            scenario = scenario,
            iterations = iterations,
            passes = passes,
            averageMs = averageMs,
            minMs = durationsMs.min(),
            maxMs = durationsMs.max(),
            averagePerReadUs = averageMs * 1000.0 / iterations,
        )
    }

    private fun runDatabasePass(
        encrypted: Boolean,
        iterations: Int,
    ): Double {
        prepareDatabase(encrypted = encrypted)

        val driver = driverFactory.create(encrypted = encrypted)
        return try {
            val database = BenchmarkDatabase(driver)
            val queries = database.benchmarkDatabaseQueries

            var sink = 0L
            val totalNs = measureNanoTime {
                repeat(iterations) {
                    sink += queries.selectValue(id = FLAG_ID).executeAsOne()
                }
            }
            check(sink == FLAG_VALUE * iterations.toLong())
            nanosToMillis(totalNs)
        } finally {
            closeAndDelete(
                driver = driver,
                encrypted = encrypted,
            )
        }
    }

    private fun runCachedPass(
        iterations: Int,
    ): Double {
        prepareDatabase(encrypted = false)

        val driver = driverFactory.create(encrypted = false)
        return try {
            val database = BenchmarkDatabase(driver)
            val queries = database.benchmarkDatabaseQueries
            val cachedValue = queries.selectValue(id = FLAG_ID).executeAsOne()

            var sink = 0L
            val totalNs = measureNanoTime {
                repeat(iterations) {
                    sink += cachedValue
                }
            }
            check(sink == FLAG_VALUE * iterations.toLong())
            nanosToMillis(totalNs)
        } finally {
            closeAndDelete(
                driver = driver,
                encrypted = false,
            )
        }
    }

    private fun prepareDatabase(
        encrypted: Boolean,
    ) {
        driverFactory.delete(encrypted = encrypted)
        val driver = driverFactory.create(encrypted = encrypted)
        try {
            val database = BenchmarkDatabase(driver)
            database.benchmarkDatabaseQueries.upsert(
                id = FLAG_ID,
                value_ = FLAG_VALUE,
            )
        } finally {
            driver.close()
        }
    }

    private fun closeAndDelete(
        driver: app.cash.sqldelight.db.SqlDriver,
        encrypted: Boolean,
    ) {
        driver.close()
        driverFactory.delete(encrypted = encrypted)
    }

    private fun nanosToMillis(value: Long): Double {
        return value / 1_000_000.0
    }
}
