package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {
    @Query("SELECT * FROM articles ORDER BY pubDate DESC")
    fun getAllArticles(): Flow<List<NewsArticle>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertArticles(articles: List<NewsArticle>): List<Long>

    @Query("DELETE FROM articles WHERE pubDate < :timestamp")
    suspend fun deleteOldArticles(timestamp: Long)

    @Query("UPDATE articles SET isBookmarked = :isBookmarked WHERE link = :link")
    suspend fun updateBookmarkStatus(link: String, isBookmarked: Boolean)

    @Query("SELECT * FROM articles WHERE isBookmarked = 1 ORDER BY pubDate DESC")
    fun getBookmarkedArticles(): Flow<List<NewsArticle>>
}
