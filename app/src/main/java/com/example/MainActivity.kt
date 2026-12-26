package com.example

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.repository.BookSidecarRepository
import com.example.ui.reader.ReaderScreen
import com.example.ui.reader.ReaderViewModel
import com.example.ui.shelf.ShelfScreen
import com.example.ui.shelf.ShelfViewModel
import com.example.ui.theme.BookReaderTheme
import com.example.ui.theme.ReaderThemeMode

private const val ROUTE_SHELF = "shelf"
private const val ROUTE_READER = "reader/{bookUri}"

class MainActivity : ComponentActivity() {
    private val incomingPdf = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) incomingPdf.value = extractViewUri(intent)
        setContent {
            BookReaderApp(
                incomingPdf = incomingPdf.value,
                onIncomingPdfHandled = { incomingPdf.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractViewUri(intent)?.let { incomingPdf.value = it }
    }

    private fun extractViewUri(intent: Intent?): Uri? =
        if (intent?.action == Intent.ACTION_VIEW) intent.data else null
}

@Composable
fun BookReaderApp(
    incomingPdf: Uri? = null,
    onIncomingPdfHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = BookSidecarRepository.getInstance(context)
    val themeMode by repository.themeMode.collectAsStateWithLifecycle(initialValue = ReaderThemeMode.SEPIA)
    val navController = rememberNavController()

    LaunchedEffect(incomingPdf) {
        val uri = incomingPdf ?: return@LaunchedEffect
        repository.registerPickedPdf(uri).onSuccess { book ->
            navController.navigate("reader/${Uri.encode(book.uriString)}")
        }
        onIncomingPdfHandled()
    }

    BookReaderTheme(themeMode = themeMode) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_SHELF
        ) {
            composable(ROUTE_SHELF) {
                val shelfViewModel: ShelfViewModel = viewModel()
                ShelfScreen(
                    viewModel = shelfViewModel,
                    onOpenBook = { uriString ->
                        val encoded = Uri.encode(uriString)
                        navController.navigate("reader/$encoded")
                    }
                )
            }

            composable(
                route = ROUTE_READER,
                arguments = listOf(
                    navArgument("bookUri") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val decodedUri = backStackEntry.arguments?.getString("bookUri").orEmpty()
                val application = context.applicationContext as Application
                val readerViewModel: ReaderViewModel = viewModel(
                    key = decodedUri,
                    factory = ReaderViewModel.Factory(application, decodedUri)
                )
                ReaderScreen(
                    viewModel = readerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenDroppedBook = { droppedUri ->
                        val encodedDropped = Uri.encode(droppedUri)
                        navController.navigate("reader/$encodedDropped") {
                            popUpTo(ROUTE_SHELF)
                        }
                    },
                    onRelinkedUri = { newUri ->
                        val encodedNew = Uri.encode(newUri)
                        navController.navigate("reader/$encodedNew") {
                            popUpTo(ROUTE_SHELF)
                        }
                    }
                )
            }
        }
    }
}
