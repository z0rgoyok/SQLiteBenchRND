package ru.fixprice.rnd.sqlitebench.data

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import ru.fixprice.rnd.sqlitebench.db.BenchmarkDatabase

internal class BenchmarkDriverFactory(
    private val context: Context,
) {

    private companion object {
        const val DATABASE_NAME = "benchmark_database_fixprice"
        const val DATABASE_PASSPHRASE = "sqlite-bench-passphrase"

        @Volatile
        private var isSqlCipherLibraryLoaded: Boolean = false
    }

    fun create(
        encrypted: Boolean,
    ): SqlDriver {
        return if (encrypted) {
            ensureSqlCipherLoaded()
            AndroidSqliteDriver(
                schema = BenchmarkDatabase.Schema,
                context = context,
                name = "$DATABASE_NAME-encrypted.db",
                factory = SupportOpenHelperFactory(DATABASE_PASSPHRASE.toByteArray()),
            )
        } else {
            AndroidSqliteDriver(
                schema = BenchmarkDatabase.Schema,
                context = context,
                name = "$DATABASE_NAME.db",
            )
        }
    }

    fun delete(
        encrypted: Boolean,
    ) {
        val databaseName = if (encrypted) {
            "$DATABASE_NAME-encrypted.db"
        } else {
            "$DATABASE_NAME.db"
        }
        context.deleteDatabase(databaseName)
    }

    private fun ensureSqlCipherLoaded() {
        if (isSqlCipherLibraryLoaded) {
            return
        }

        synchronized(BenchmarkDriverFactory::class.java) {
            if (!isSqlCipherLibraryLoaded) {
                System.loadLibrary("sqlcipher")
                isSqlCipherLibraryLoaded = true
            }
        }
    }
}
