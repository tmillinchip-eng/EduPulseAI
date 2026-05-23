package com.example.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.database.NewsArticle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(viewModel: NewsViewModel) {
    val articles by viewModel.uiState.collectAsStateWithLifecycle()
    val bookmarkedArticles by viewModel.bookmarkedArticles.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    
    var currentTab by remember { mutableStateOf(0) }
    
    val categories = listOf("All", "AI", "Education", "Tech")
    val currentDate = SimpleDateFormat("EEEE, MMM dd", Locale.US).format(Date())
    val context = LocalContext.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = currentDate.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 2.sp,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Text(
                            text = "EduPulse", 
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineMedium
                        ) 
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                actions = {
                    IconButton(onClick = { viewModel.refresh() }, modifier = Modifier.testTag("refresh_button")) {
                        Icon(
                            imageVector = Icons.Filled.Refresh, 
                            contentDescription = "Refresh Feed", 
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                tonalElevation = 0.dp,
                modifier = Modifier.clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            ) {
                NavigationBarItem(
                    icon = { 
                        Icon(
                            imageVector = if (currentTab == 0) Icons.Filled.Newspaper else Icons.Outlined.Newspaper, 
                            contentDescription = "Daily Feed"
                        ) 
                    },
                    label = { Text("Daily Feed") },
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    modifier = Modifier.testTag("nav_feed")
                )
                NavigationBarItem(
                    icon = { 
                        Icon(
                            imageVector = if (currentTab == 1) Icons.Filled.Explore else Icons.Outlined.Explore, 
                            contentDescription = "Sources"
                        ) 
                    },
                    label = { Text("Sources") },
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    modifier = Modifier.testTag("nav_sources")
                )
                NavigationBarItem(
                    icon = { 
                        Icon(
                            imageVector = if (currentTab == 2) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, 
                            contentDescription = "Library"
                        ) 
                    },
                    label = { Text("Library") },
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    modifier = Modifier.testTag("nav_library")
                )
                NavigationBarItem(
                    icon = { 
                        Icon(
                            imageVector = if (currentTab == 3) Icons.Filled.Person else Icons.Outlined.Person, 
                            contentDescription = "Alerts"
                        ) 
                    },
                    label = { Text("Alerts") },
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    modifier = Modifier.testTag("nav_alerts")
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (currentTab) {
                0 -> {
                    // Daily Feed View
                    val filteredArticles = if (selectedCategory == "All") {
                        articles
                    } else {
                        articles.filter { it.category == selectedCategory }
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        // Breaking Ticker at top of feed
                        val tickerArticles = articles.filter { 
                            it.title.contains("AI", ignoreCase = true) || 
                            it.title.contains("break", ignoreCase = true) 
                        }.take(4)
                        
                        BreakingTicker(articles = tickerArticles)

                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp, horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(categories) { category ->
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = { viewModel.setCategory(category) },
                                    label = { Text(category) },
                                    modifier = Modifier.testTag("category_$category")
                                )
                            }
                        }
                        
                        if (isRefreshing && articles.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else if (filteredArticles.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No news available. Pull to refresh.", style = MaterialTheme.typography.bodyLarge)
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item {
                                    FeaturedArticleCard(
                                        article = filteredArticles.first(),
                                        onBookmarkClick = { viewModel.toggleBookmark(it) },
                                        onShareClick = { shareArticle(context, it) }
                                    )
                                }
                                if (filteredArticles.size > 1) {
                                    item {
                                        Text(
                                            text = "LATEST PERSPECTIVES",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                                        )
                                    }
                                    items(filteredArticles.drop(1), key = { it.link }) { article ->
                                        ArticleListItem(
                                            article = article,
                                            onBookmarkClick = { viewModel.toggleBookmark(it) },
                                            onShareClick = { shareArticle(context, it) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Sources Explorer View
                    var selectedSourceFilter by remember { mutableStateOf<String?>(null) }
                    val uniqueSources = articles.map { it.source }.distinct()

                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Text(
                            text = "PUBLISHER SOURCES",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedSourceFilter == null,
                                    onClick = { selectedSourceFilter = null },
                                    label = { Text("All Sources") }
                                )
                            }
                            items(uniqueSources) { src ->
                                FilterChip(
                                    selected = selectedSourceFilter == src,
                                    onClick = { selectedSourceFilter = src },
                                    label = { Text(src) }
                                )
                            }
                        }

                        val sourceFilteredArticles = if (selectedSourceFilter == null) {
                            articles
                        } else {
                            articles.filter { it.source == selectedSourceFilter }
                        }

                        if (sourceFilteredArticles.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No curated sources feed available currently.")
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(sourceFilteredArticles, key = { it.link }) { article ->
                                    ArticleListItem(
                                        article = article,
                                        onBookmarkClick = { viewModel.toggleBookmark(it) },
                                        onShareClick = { shareArticle(context, it) }
                                    )
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Bookmarked / Library View
                    var searchQuery by remember { mutableStateOf("") }
                    val matchingSaved = bookmarkedArticles.filter {
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.description.contains(searchQuery, ignoreCase = true)
                    }

                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Text(
                            text = "SAVED LIBRARY",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search offline bookmarks...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (matchingSaved.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize().weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(64.dp).alpha(0.3f),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (searchQuery.isEmpty()) "Your offline library is empty." else "No matches found.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Bookmark articles to read them anytime, offline.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize().weight(1f)
                            ) {
                                items(matchingSaved, key = { it.link }) { article ->
                                    ArticleListItem(
                                        article = article,
                                        onBookmarkClick = { viewModel.toggleBookmark(it) },
                                        onShareClick = { shareArticle(context, it) },
                                        showDeleteOption = true
                                    )
                                }
                            }
                        }
                    }
                }
                3 -> {
                    // Alerts / User Account Screen
                    AlertAndAccountView(
                        viewModel = viewModel,
                        articles = articles
                    )
                }
            }
        }
    }
}

@Composable
fun BreakingTicker(articles: List<NewsArticle>) {
    if (articles.isEmpty()) return
    
    var index by remember { mutableStateOf(0) }
    val context = LocalContext.current
    
    LaunchedEffect(articles) {
        while (articles.isNotEmpty()) {
            delay(6000)
            index = (index + 1) % articles.size
        }
    }
    
    val activeArticle = articles[index]
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(activeArticle.link))
                context.startActivity(intent)
            },
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFFD8E4).copy(alpha = 0.8f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = "Flash News",
                tint = Color(0xFF31111D)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "BREAKING:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF31111D)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = activeArticle.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF31111D),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = Color(0xFF31111D),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun FeaturedArticleCard(
    article: NewsArticle,
    onBookmarkClick: (NewsArticle) -> Unit,
    onShareClick: (NewsArticle) -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("featured_article_card_${article.title.take(10)}"),
        shape = RoundedCornerShape(28.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 220.dp)
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color(0xFF6750A4), Color(0xFF21005D))
                    )
                )
                .clickable {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.link))
                    context.startActivity(intent)
                }
        ) {
            if (!article.imageUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(article.imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Article Image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.35f)
                )
            }

            // Top action bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFFFD8E4))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FEATURED", 
                        color = Color(0xFF31111D),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { onBookmarkClick(article) },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(0.4f))
                    ) {
                        Icon(
                            imageVector = if (article.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = { onShareClick(article) },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(0.4f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share",
                            tint = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
                    .align(Alignment.BottomStart)
            ) {
                Text(
                    text = "${article.source} • Daily Digest",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Serif,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
fun ArticleListItem(
    article: NewsArticle,
    onBookmarkClick: (NewsArticle) -> Unit,
    onShareClick: (NewsArticle) -> Unit,
    showDeleteOption: Boolean = false
) {
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.link))
                context.startActivity(intent)
            }
            .padding(vertical = 8.dp)
            .testTag("article_list_item_${article.title.take(10)}"),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = article.source.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = MaterialTheme.typography.titleMedium.lineHeight * 0.9,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (showDeleteOption) {
                    Button(
                        onClick = { onBookmarkClick(article) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.height(28.dp).testTag("delete_saved_${article.title.take(10)}")
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    Button(
                        onClick = { onBookmarkClick(article) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (article.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (article.isBookmarked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.height(28.dp)
                    ) {
                        val icon = if (article.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder
                        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (article.isBookmarked) "Saved" else "Save", style = MaterialTheme.typography.labelSmall)
                    }
                }
                
                Button(
                    onClick = { onShareClick(article) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.height(28.dp)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        
        if (!article.imageUrl.isNullOrEmpty()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(article.imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "Article Image",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFE6E1E5))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFE6E1E5)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Article,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertAndAccountView(
    viewModel: NewsViewModel,
    articles: List<NewsArticle>
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val dailyTime by viewModel.dailyBriefingTime.collectAsStateWithLifecycle()
    val isDailyEnabled by viewModel.isDailyBriefingEnabled.collectAsStateWithLifecycle()
    val isBreakingEnabled by viewModel.isBreakingAlertsEnabled.collectAsStateWithLifecycle()
    
    val context = LocalContext.current
    var isTimeMenuExpanded by remember { mutableStateOf(false) }
    
    // Auth Input State variables
    var showAuthForm by remember { mutableStateOf(false) }
    var inputEmail by remember { mutableStateOf("") }
    var inputName by remember { mutableStateOf("") }
    var inputPassword by remember { mutableStateOf("") }
    
    // Permission launcher for simulating dynamic alerts
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            triggerLocalFakeNotification(context, articles.firstOrNull()?.title ?: "GPT Classroom shift reported")
        } else {
            Toast.makeText(context, "Local Simulation Triggered: " + (articles.firstOrNull()?.title ?: "AI Classroom impact"), Toast.LENGTH_LONG).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    if (currentUser == null) {
                        // Sign In Promo Header
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text("EduPulse Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Connect to sync your saved bookmarks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        if (!showAuthForm) {
                            // Main login action buttons
                            Button(
                                onClick = { 
                                    // Simulated premium Google Sign-In with target metadata
                                    viewModel.signInWithGoogle("tmillinchip@gmail.com", "Thomas Millinchip") 
                                    Toast.makeText(context, "Welcome back, Thomas!", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.AccountCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Continue with Google")
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            OutlinedButton(
                                onClick = { showAuthForm = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.Email, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sign In with Email")
                            }
                        } else {
                            // Expandable interactive email sign in form
                            Text("Email Authentication", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            OutlinedTextField(
                                value = inputName,
                                onValueChange = { inputName = it },
                                label = { Text("Display Name") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            OutlinedTextField(
                                value = inputEmail,
                                onValueChange = { inputEmail = it },
                                label = { Text("Email Address") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            OutlinedTextField(
                                value = inputPassword,
                                onValueChange = { inputPassword = it },
                                label = { Text("Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = { showAuthForm = false }) {
                                    Text("Cancel")
                                }
                                Button(
                                    onClick = {
                                        if (inputEmail.isNotEmpty() && inputName.isNotEmpty()) {
                                            viewModel.signInWithEmail(inputEmail, inputName)
                                            Toast.makeText(context, "Logged in as ${inputName}", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Please configure name and email", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Submit")
                                }
                            }
                        }
                    } else {
                        // Signed In Account detail view
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!currentUser?.avatarUrl.isNullOrEmpty()) {
                                AsyncImage(
                                    model = currentUser?.avatarUrl,
                                    contentDescription = "User avatar",
                                    modifier = Modifier.size(56.dp).clip(CircleShape).background(Color.LightGray)
                                )
                            } else {
                                Box(
                                    modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentUser?.displayName?.firstOrNull()?.toString()?.uppercase() ?: "U",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.width(16.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Text(currentUser?.displayName ?: "User", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(currentUser?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            
                            IconButton(onClick = { 
                                viewModel.signOut()
                                Toast.makeText(context, "Logged out", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Filled.Logout, contentDescription = "Log Out", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        
        item {
            Text(
                text = "PHONE ALERTS CONFIGURATION",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
            )
        }
        
        item {
            // Scheduled Briefing Panel
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.EventRepeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Condensed Briefing", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text("Sent once a day", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.7f))
                    }
                    Switch(
                        checked = isDailyEnabled,
                        onCheckedChange = { viewModel.toggleDailyBriefing(it) }
                    )
                }
                
                if (isDailyEnabled) {
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), modifier = Modifier.padding(horizontal = 16.dp))
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isTimeMenuExpanded = true }
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Scheduled Release Time", style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(dailyTime, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        
                        DropdownMenu(
                            expanded = isTimeMenuExpanded,
                            onDismissRequest = { isTimeMenuExpanded = false }
                        ) {
                            val timesList = listOf("07:00 AM", "08:00 AM", "08:30 AM", "09:00 AM", "06:00 PM")
                            timesList.forEach { timeStr ->
                                DropdownMenuItem(
                                    text = { Text(timeStr) },
                                    onClick = {
                                        viewModel.setDailyBriefingTime(timeStr)
                                        isTimeMenuExpanded = false
                                        Toast.makeText(context, "Briefing scheduled daily for $timeStr", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            // Breaking News Alert Toggle
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Breaking News Push Alerts", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text("Urgent flash notifications", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.7f))
                    }
                    Switch(
                        checked = isBreakingEnabled,
                        onCheckedChange = { viewModel.toggleBreakingAlerts(it) }
                    )
                }
            }
        }

        item {
            // Alert system hardware tester
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "ALERT SYSTEM HARWARE TEST", 
                        style = MaterialTheme.typography.labelSmall, 
                        fontWeight = FontWeight.Bold, 
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Simulate an urgent breaking push notification immediately on your phone using live RSS payloads.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                triggerLocalFakeNotification(context, articles.firstOrNull()?.title ?: "GPT Classroom shift reported")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.NotificationAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Trigger Push Simulation")
                    }
                }
            }
        }
    }
}

fun shareArticle(context: Context, article: NewsArticle) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, article.title)
        putExtra(Intent.EXTRA_TEXT, "${article.title}\n\nRead more at: ${article.link}")
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Article Link"))
}

fun triggerLocalFakeNotification(context: Context, headline: String) {
    val channelId = "news_channel"
    val notificationId = 1002
    
    // Create channel
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            channelId, 
            "News Updates", 
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Breaking news alert and briefings"
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }
    
    val intent = Intent(context, com.example.MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    val pendingIntent = PendingIntent.getActivity(
        context, 0, intent, PendingIntent.FLAG_IMMUTABLE
    )
    
    val builder = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("🚨 BREAKING AI ALERT")
        .setContentText(headline)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        
    try {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } else {
            Toast.makeText(context, "Alert: $headline\n\n(Please allow notification permission to see it in status bar!)", Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Alert: $headline", Toast.LENGTH_LONG).show()
    }
}
