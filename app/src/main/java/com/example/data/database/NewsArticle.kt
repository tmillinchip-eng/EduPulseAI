package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "articles")
data class NewsArticle(
    @PrimaryKey
    val link: String,
    val title: String,
    val description: String,
    val pubDate: Long,
    val source: String,
    val category: String, // "AI", "Education" or "Tech"
    val imageUrl: String? = null,
    val isBookmarked: Boolean = false
)
