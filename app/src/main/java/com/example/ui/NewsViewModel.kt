package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.NewsArticle
import com.example.data.repository.NewsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UserAccount(
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val provider: String = "Google"
)

class NewsViewModel(private val repository: NewsRepository) : ViewModel() {

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory

    // Authentication State
    private val _currentUser = MutableStateFlow<UserAccount?>(null)
    val currentUser: StateFlow<UserAccount?> = _currentUser

    // Notifications configuration
    private val _dailyBriefingTime = MutableStateFlow("08:30 AM")
    val dailyBriefingTime: StateFlow<String> = _dailyBriefingTime

    private val _isBreakingAlertsEnabled = MutableStateFlow(true)
    val isBreakingAlertsEnabled: StateFlow<Boolean> = _isBreakingAlertsEnabled

    private val _isDailyBriefingEnabled = MutableStateFlow(true)
    val isDailyBriefingEnabled: StateFlow<Boolean> = _isDailyBriefingEnabled
    
    val uiState: StateFlow<List<NewsArticle>> = repository.allArticles
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val bookmarkedArticles: StateFlow<List<NewsArticle>> = repository.bookmarkedArticles
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Selects high-priority articles for ticker (e.g. latest 5 elements containing hot AI topics)
    val breakingArticles: StateFlow<List<NewsArticle>> = uiState.map { list ->
        list.take(5)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.refreshNews()
            _isRefreshing.value = false
        }
    }
    
    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun toggleBookmark(article: NewsArticle) {
        viewModelScope.launch {
            repository.toggleBookmark(article)
        }
    }

    // Account logic
    fun signInWithGoogle(email: String, displayName: String) {
        _currentUser.value = UserAccount(
            email = email,
            displayName = displayName,
            avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=200",
            provider = "Google"
        )
    }

    fun signInWithEmail(email: String, displayName: String) {
        _currentUser.value = UserAccount(
            email = email,
            displayName = displayName,
            avatarUrl = null,
            provider = "Email"
        )
    }

    fun signOut() {
        _currentUser.value = null
    }

    // Settings modifiers
    fun setDailyBriefingTime(time: String) {
        _dailyBriefingTime.value = time
    }

    fun toggleBreakingAlerts(enabled: Boolean) {
        _isBreakingAlertsEnabled.value = enabled
    }

    fun toggleDailyBriefing(enabled: Boolean) {
        _isDailyBriefingEnabled.value = enabled
    }
}

class NewsViewModelFactory(private val repository: NewsRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NewsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NewsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
