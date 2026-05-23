package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.database.AppDatabase
import com.example.data.repository.NewsRepository
import com.example.ui.NewsScreen
import com.example.ui.NewsViewModel
import com.example.ui.NewsViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import com.example.worker.NewsFetchWorker
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = AppDatabase.getDatabase(this)
    val repository = NewsRepository(database.newsDao())
    val viewModelFactory = NewsViewModelFactory(repository)
    val viewModel = ViewModelProvider(this, viewModelFactory)[NewsViewModel::class.java]

    setupWorkManager()

    setContent {
      MyApplicationTheme {
        NewsScreen(viewModel = viewModel)
      }
    }
  }

  private fun setupWorkManager() {
    val constraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .build()
            
    val periodicWorkRequest = PeriodicWorkRequestBuilder<NewsFetchWorker>(4, TimeUnit.HOURS)
      .setConstraints(constraints)
      .build()
            
    WorkManager.getInstance(this).enqueueUniquePeriodicWork(
      "NewsFetchWork",
      ExistingPeriodicWorkPolicy.UPDATE,
      periodicWorkRequest
    )
  }
}
