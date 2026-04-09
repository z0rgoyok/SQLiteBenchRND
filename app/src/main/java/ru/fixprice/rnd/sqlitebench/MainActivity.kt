package ru.fixprice.rnd.sqlitebench

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import ru.fixprice.rnd.sqlitebench.ui.BenchmarkApp

internal class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                BenchmarkApp()
            }
        }
    }
}
