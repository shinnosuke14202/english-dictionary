package com.example.dictionary.network

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

class InMemoryCookieJar : CookieJar {

    private val cookies = mutableListOf<Cookie>()

    @Synchronized
    override fun saveFromResponse(
        url: HttpUrl,
        cookies: List<Cookie>
    ) {
        val now = System.currentTimeMillis()

        this.cookies.removeAll {
            it.expiresAt <= now ||
                cookies.any { incoming ->
                    incoming.name == it.name &&
                    incoming.domain == it.domain &&
                    incoming.path == it.path
                }
        }

        this.cookies.addAll(
            cookies.filter { it.expiresAt > now }
        )
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()

        cookies.removeAll { it.expiresAt <= now }

        return cookies.filter { it.matches(url) }
    }
}