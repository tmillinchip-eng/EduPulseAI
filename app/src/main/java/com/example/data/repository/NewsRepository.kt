package com.example.data.repository

import com.example.data.database.NewsArticle
import com.example.data.database.NewsDao
import com.example.data.rss.RssParser
import kotlinx.coroutines.flow.Flow

class NewsRepository(private val newsDao: NewsDao) {
    private val rssParser = RssParser()
    
    val allArticles: Flow<List<NewsArticle>> = newsDao.getAllArticles()
    val bookmarkedArticles: Flow<List<NewsArticle>> = newsDao.getBookmarkedArticles()

    suspend fun toggleBookmark(article: NewsArticle) {
        newsDao.updateBookmarkStatus(article.link, !article.isBookmarked)
    }

    suspend fun refreshNews(): List<NewsArticle> {
        val feeds = listOf(
            Triple("https://techcrunch.com/category/artificial-intelligence/feed/", "TechCrunch", "AI"),
            Triple("https://www.edsurge.com/articles_rss", "EdSurge", "Education"),
            Triple("https://news.mit.edu/rss/topic/artificial-intelligence2", "MIT AI", "AI"),
            Triple("https://www.wired.com/feed/tag/ai/latest/rss", "Wired", "AI"),
            Triple("https://techcrunch.com/category/education/feed/", "TechCrunch", "Education"),
            Triple("https://feeds.bbci.co.uk/news/education/rss.xml", "BBC Education", "Education"),
            Triple("https://www.tes.com/magazine/rss", "TES", "Education"),
            Triple("https://oneusefulthought.substack.com/feed", "One Useful Thought", "AI"),
            Triple("https://news.sky.com/feeds/technology.xml", "Sky News", "Tech"),
            Triple("https://rss.cnn.com/rss/edition_technology.rss", "CNN", "Tech"),
            Triple("https://www.france24.com/en/technology/rss", "France 24", "Tech"),
            Triple("https://medium.com/feed/tag/ai-in-education", "Medium", "Education"),
            Triple("https://medium.com/feed/tag/artificial-intelligence", "Medium", "AI"),
            Triple("https://futurism.com/feed", "Futurism", "Tech")
        )
        
        val newArticles = mutableListOf<NewsArticle>()
        for ((url, source, category) in feeds) {
            val articles = rssParser.fetchFeed(url, source, category)
            newArticles.addAll(articles)
        }
        
        if (newArticles.isNotEmpty()) {
            newsDao.insertArticles(newArticles)
            // Cleanup articles older than 7 days
            val sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000)
            newsDao.deleteOldArticles(sevenDaysAgo)
        }
        return newArticles
    }
}
