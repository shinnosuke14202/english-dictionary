package com.example.dictionary.network

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

class OKHttpWebClient {

    companion object {
        const val USER_AGENT = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
    }

    private val httpClient: OkHttpClient =
        OkHttpClient.Builder()
            .cookieJar(InMemoryCookieJar())
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

    fun httpGet(url: String): Response {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Sec-Ch-Ua", "\"Chromium\";v=\"124\", \"Google Chrome\";v=\"124\", \"Not-A.Brand\";v=\"99\"")
            .header("Sec-Ch-Ua-Mobile", "?1")
            .header("Sec-Ch-Ua-Platform", "\"Android\"")
            .header("Sec-Fetch-Dest", "document")
            .header("Sec-Fetch-Mode", "navigate")
            .header("Sec-Fetch-Site", "none")
            .header("Sec-Fetch-User", "?1")
            .header("Upgrade-Insecure-Requests", "1")
            .get()
            .build()

        return httpClient.newCall(request).execute()
    }

    fun getHtml(url: String): String {
        httpGet(url).use { response ->
            val body = response.body?.string().orEmpty()

            if (isCloudflareChallenge(body) || response.code == 403 || response.code == 503) {
                throw CloudflareChallengeException(url)
            }

            if (!response.isSuccessful) {
                throw IOException(
                    "HTTP ${response.code} for ${response.request.url}"
                )
            }

            return body
        }
    }

    private fun isCloudflareChallenge(html: String): Boolean {
        return html.contains(
            "cf-chl-",
            ignoreCase = true
        ) || html.contains(
            "Just a moment...",
            ignoreCase = true
        ) || html.contains(
            "Verify you are human",
            ignoreCase = true
        )
    }
}

class CloudflareChallengeException(
    val targetUrl: String
) : IOException("Browser verification may be required for $targetUrl")