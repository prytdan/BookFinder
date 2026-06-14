package com.prytuladanyl.bookfinder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.prytuladanyl.bookfinder.ui.BookFinderApp
import com.prytuladanyl.bookfinder.ui.theme.BookFinderTheme
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BookFinderTheme {
                BookFinderApp(
                    searchViewModel = koinViewModel(),
                    detailsViewModel = koinViewModel(),
                )
            }
        }
    }
}
