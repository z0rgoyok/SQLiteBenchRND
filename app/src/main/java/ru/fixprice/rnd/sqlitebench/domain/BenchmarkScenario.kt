package ru.fixprice.rnd.sqlitebench.domain

internal enum class BenchmarkScenario(
    val title: String,
    val summary: String,
) {
    PLAIN_SQLITE(
        title = "Plain SQLite",
        summary = "Обычный SQLDelight + SQLite без шифрования.",
    ),
    ENCRYPTED_SQLCIPHER(
        title = "Encrypted SQLCipher",
        summary = "Тот же запрос, но через SQLCipher.",
    ),
    CACHED_IN_MEMORY(
        title = "Cached In Memory",
        summary = "Один read из БД, дальше только память.",
    ),
}
