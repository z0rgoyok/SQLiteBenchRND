package ru.fixprice.rnd.sqlitebench.domain

internal data class BenchmarkStats(
    val scenario: BenchmarkScenario,
    val iterations: Int,
    val passes: Int,
    val averageMs: Double,
    val minMs: Double,
    val maxMs: Double,
    val averagePerReadUs: Double,
)
