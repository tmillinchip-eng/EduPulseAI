package com.example.data.rss

import android.util.Log
import com.example.data.database.NewsArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RssParser {
    suspend fun fetchFeed(urlString: String, sourceName: String, category: String): List<NewsArticle> = withContext(Dispatchers.IO) {
        val articles = mutableListOf<NewsArticle>()
        try {
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.readTimeout = 12000
            connection.connectTimeout = 15000
            connection.requestMethod = "GET"
            // Set modern User-Agent to avoid HTTP 403 Forbidden / FileNotFoundException
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            connection.setRequestProperty("Accept", "application/xml,text/xml,application/xhtml+xml,text/html;q=0.9,image/webp,*/*;q=0.8")
            connection.setRequestProperty("Accept-Language", "en-US,en;q=0.5")
            connection.connect()

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.w("RssParser", "HTTP Response not OK ($responseCode) for $urlString")
                return@withContext emptyList()
            }

            val inputStream: InputStream = connection.inputStream
            val rawXml = inputStream.bufferedReader().use { it.readText() }
            inputStream.close()

            // Escape any raw or non-XML-standard ampersands to avoid under-the-hood parser crashes
            val sanitizedXml = rawXml.replace(Regex("&(?!(amp|lt|gt|quot|apos|#[0-9]+|#x[0-9a-fA-F]+);)"), "&amp;")
            
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(StringReader(sanitizedXml))

            var eventType = parser.eventType
            var title = ""
            var link = ""
            var description = ""
            var pubDate = 0L
            var imageUrl: String? = null
            var insideItem = false

            while (eventType != XmlPullParser.END_DOCUMENT) {
                val tagName = parser.name
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (tagName.equals("item", ignoreCase = true)) {
                            insideItem = true
                        } else if (insideItem) {
                            when {
                                tagName.equals("title", ignoreCase = true) -> {
                                    title = cleanText(parser.nextText())
                                }
                                tagName.equals("link", ignoreCase = true) -> {
                                    link = parser.nextText().trim()
                                }
                                tagName.equals("description", ignoreCase = true) -> {
                                    val desc = parser.nextText()
                                    description = cleanText(desc.replace(Regex("<[^>]*>"), ""))
                                    // Try to extract an image from description HTML if no other image is found
                                    if (imageUrl == null) {
                                        val imgRegex = Regex("<img[^>]+src\\s*=\\s*['\"]([^'\"]+)['\"][^>]*>")
                                        val match = imgRegex.find(desc)
                                        if (match != null) {
                                            imageUrl = match.groupValues[1]
                                        }
                                    }
                                }
                                tagName.equals("pubDate", ignoreCase = true) -> {
                                    val dateStr = parser.nextText().trim()
                                    pubDate = parseDateString(dateStr)
                                }
                                tagName.equals("media:content", ignoreCase = true) -> {
                                    val urlAttr = parser.getAttributeValue(null, "url")
                                    if (urlAttr != null) {
                                        imageUrl = urlAttr
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (tagName.equals("item", ignoreCase = true)) {
                            if (title.isNotEmpty() && link.isNotEmpty()) {
                                articles.add(
                                    NewsArticle(
                                        title = title,
                                        link = link,
                                        description = description,
                                        pubDate = pubDate,
                                        source = sourceName,
                                        category = category,
                                        imageUrl = imageUrl
                                    )
                                )
                            }
                            title = ""
                            link = ""
                            description = ""
                            pubDate = 0L
                            imageUrl = null
                            insideItem = false
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.e("RssParser", "Error parsing RSS from $urlString: ${e.message}", e)
        }
        return@withContext articles
    }

    private fun cleanText(input: String): String {
        var text = input.trim()
        
        // Unescape standard XML/HTML entities
        text = text.replace("&amp;", "&")
                   .replace("&lt;", "<")
                   .replace("&gt;", ">")
                   .replace("&quot;", "\"")
                   .replace("&apos;", "'")
                   .replace("&nbsp;", " ")
                   .replace("&rsquo;", "'")
                   .replace("&lsquo;", "'")
                   .replace("&rdquo;", "\"")
                   .replace("&ldquo;", "\"")
                   .replace("&ndash;", "–")
                   .replace("&mdash;", "—")
                   .replace("&hellip;", "...")
                   .replace("&bull;", "•")
                   .replace("&copy;", "©")
                   .replace("&reg;", "®")
                   .replace("&trade;", "™")
                   .replace("&#160;", " ")
                   .replace("&#8217;", "'")
                   .replace("&#8216;", "'")
                   .replace("&#8221;", "\"")
                   .replace("&#8220;", "\"")
                   .replace("&#8211;", "–")
                   .replace("&#8212;", "—")
                   .replace("&#8230;", "...")
                   
        return text
    }

    private fun parseDateString(dateString: String): Long {
        val formats = arrayOf(
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US),
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US),
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        )
        for (format in formats) {
            try {
                return format.parse(dateString)?.time ?: System.currentTimeMillis()
            } catch (e: Exception) {
                // Ignore and try next
            }
        }
        return System.currentTimeMillis()
    }
}
