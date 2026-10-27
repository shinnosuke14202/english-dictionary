package com.example.dictionary.network

import android.content.Context
import com.example.dictionary.model.Word
import com.example.dictionary.utils.BASE_URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.select.Elements
import java.io.IOException
import java.net.URLEncoder

class DictionarySite(context: Context) {

    private val webClient = OKHttpWebClient()
    private val webViewFetcher = WebViewHtmlFetcher(context)

    /**
     * Try OkHttp first.
     * If the server returns a likely Cloudflare challenge,
     * use WebView to wait for the browser page.
     */
    private suspend fun fetchHtml(url: String): String {
        return try {
            withContext(Dispatchers.IO) {
                webClient.getHtml(url)
            }
        } catch (e: Exception) {
            webViewFetcher.fetchHtml(url)
        }
    }

    private fun buildDictionaryUrl(word: String): String {
        val formattedWord = word.trim().lowercase().replace("\\s+".toRegex(), "-")
        return BASE_URL.toHttpUrl()
            .newBuilder()
            .addPathSegments("dictionary/english")
            .addPathSegment(formattedWord)
            .build()
            .toString()
    }

    private fun buildAutocompleteUrl(word: String): String {
        return BASE_URL.toHttpUrl()
            .newBuilder()
            .addPathSegments("autocomplete/amp")
            .addQueryParameter("dataset", "english")
            .addQueryParameter("q", word.trim())
            .build()
            .toString()
    }

    private fun fetchFromFreeDictionaryApi(word: String): List<Word>? {
        val encodedWord = URLEncoder.encode(word.trim().lowercase(), "UTF-8")
        val url = "https://api.dictionaryapi.dev/api/v2/entries/en/$encodedWord"
        return try {
            webClient.httpGet(url).use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                val jsonArray = JSONArray(body)
                val results = ArrayList<Word>()

                for (i in 0 until jsonArray.length()) {
                    val entryObj = jsonArray.getJSONObject(i)
                    val entryTitle = entryObj.optString("word", word.trim())

                    var ipa = entryObj.optString("phonetic", "")
                    var soundUrl = ""

                    val phoneticsArray = entryObj.optJSONArray("phonetics")
                    if (phoneticsArray != null) {
                        for (p in 0 until phoneticsArray.length()) {
                            val pObj = phoneticsArray.getJSONObject(p)
                            if (ipa.isBlank() && pObj.has("text")) {
                                ipa = pObj.optString("text", "")
                            }
                            val audio = pObj.optString("audio", "")
                            if (audio.isNotBlank()) {
                                soundUrl = if (audio.startsWith("//")) "https:$audio" else audio
                                if (pObj.has("text") && pObj.optString("text").isNotBlank()) {
                                    ipa = pObj.optString("text")
                                }
                                break
                            }
                        }
                    }

                    val meaningsArray = entryObj.optJSONArray("meanings")
                    if (meaningsArray != null) {
                        for (m in 0 until meaningsArray.length()) {
                            val mObj = meaningsArray.getJSONObject(m)
                            val pos = mObj.optString("partOfSpeech", "")

                            val defsArray = mObj.optJSONArray("definitions")
                            if (defsArray != null) {
                                for (d in 0 until defsArray.length()) {
                                    val dObj = defsArray.getJSONObject(d)
                                    val meaningText = dObj.optString("definition", "")
                                    val exampleText = dObj.optString("example", "")

                                    val examplesList = ArrayList<String>()
                                    if (exampleText.isNotBlank()) {
                                        examplesList.add(exampleText)
                                    }

                                    if (meaningText.isNotBlank()) {
                                        results.add(
                                            Word(
                                                id = 0,
                                                title = entryTitle,
                                                type = pos,
                                                ipa = ipa,
                                                soundUrl = soundUrl,
                                                meaning = meaningText,
                                                examples = examplesList
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (results.isNotEmpty()) results else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun fetchFromWiktionaryApi(word: String): List<Word>? {
        val encodedWord = URLEncoder.encode(word.trim().lowercase().replace(" ", "_"), "UTF-8")
        val url = "https://en.wiktionary.org/api/rest_v1/page/definition/$encodedWord"
        return try {
            webClient.httpGet(url).use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null

                val jsonObj = JSONObject(body)
                val enArray = jsonObj.optJSONArray("en") ?: return null
                val results = ArrayList<Word>()

                for (i in 0 until enArray.length()) {
                    val sectionObj = enArray.getJSONObject(i)
                    val pos = sectionObj.optString("partOfSpeech", "")
                    val defsArray = sectionObj.optJSONArray("definitions") ?: continue

                    for (j in 0 until defsArray.length()) {
                        val defObj = defsArray.getJSONObject(j)
                        val rawDef = defObj.optString("definition", "")
                        val cleanDef = Jsoup.parse(rawDef).text().trim()

                        val examplesList = ArrayList<String>()
                        val examplesArray = defObj.optJSONArray("parsedExamples")
                        if (examplesArray != null) {
                            for (k in 0 until examplesArray.length()) {
                                val exObj = examplesArray.optJSONObject(k) ?: continue
                                val exText = Jsoup.parse(exObj.optString("example", "")).text().trim()
                                if (exText.isNotBlank()) {
                                    examplesList.add(exText)
                                }
                            }
                        }

                        if (cleanDef.isNotBlank()) {
                            results.add(
                                Word(
                                    id = 0,
                                    title = word.trim(),
                                    type = pos,
                                    ipa = "",
                                    soundUrl = "",
                                    meaning = cleanDef,
                                    examples = examplesList
                                )
                            )
                        }
                    }
                }
                if (results.isNotEmpty()) results else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun fetchFromDatamuseApi(word: String): List<String>? {
        val encodedWord = URLEncoder.encode(word.trim().lowercase(), "UTF-8")
        val url = "https://api.datamuse.com/sug?s=$encodedWord"
        return try {
            webClient.httpGet(url).use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                val jsonArray = JSONArray(body)
                val suggestions = ArrayList<String>()

                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.optJSONObject(i) ?: continue
                    val suggestion = obj.optString("word", "")
                    if (suggestion.isNotBlank()) {
                        suggestions.add(suggestion)
                    }
                }
                if (suggestions.isNotEmpty()) suggestions else null
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getWordMeaning(word: String): List<Word> {
        val freeApiResults = withContext(Dispatchers.IO) {
            fetchFromFreeDictionaryApi(word)
        }
        if (!freeApiResults.isNullOrEmpty()) {
            return freeApiResults
        }

        val wiktionaryResults = withContext(Dispatchers.IO) {
            fetchFromWiktionaryApi(word)
        }
        if (!wiktionaryResults.isNullOrEmpty()) {
            return wiktionaryResults
        }

        val url = buildDictionaryUrl(word)
        val html = fetchHtml(url)

        return withContext(Dispatchers.IO) {
            val document: Document = Jsoup.parse(html, url)
            val results = ArrayList<Word>()

            val ids = listOf("cald4", "cbed", "cacd")
            val nextBody = listOf(
                ".pr.entry-body__el",
                ".pr.di.superentry"
            )

            var wordElements: Elements =
                ids.asSequence()
                    .mapNotNull { id ->
                        document.select(
                            ".page .pr.dictionary[data-id=$id]"
                        ).takeIf { it.isNotEmpty() }
                    }
                    .map { dictElement ->
                        nextBody.asSequence()
                            .map { body ->
                                dictElement.select(body)
                            }
                            .firstOrNull { it.isNotEmpty() }
                            ?: dictElement
                    }
                    .firstOrNull()
                    ?: Elements()

            if (wordElements.isEmpty()) {
                wordElements = document.select(".pr.entry-body__el")
            }
            if (wordElements.isEmpty()) {
                wordElements = document.select(".entry-body, .di-body")
            }

            for (e: Element in wordElements) {
                val title = e.select(".di-title .headword, .headword, .hw.dhw")
                    .text()
                    .trim()
                    .ifBlank { word.trim() }

                val type = e.select(
                    ".posgram .pos.dpos, .di-info .pos.dpos, .pos.dpos"
                ).eachText().distinct().joinToString(", ")

                val ipa = e.select(".uk.dpron-i .pron.dpron, .dpron")
                    .firstOrNull()
                    ?.text()
                    ?.trim()
                    .orEmpty()

                val rawSoundUrl = e.select(
                    ".uk.dpron-i source[type=audio/mpeg], source[type=audio/mpeg]"
                ).attr("src")

                val soundUrl = if (rawSoundUrl.isBlank()) {
                    ""
                } else {
                    document.baseUri().let { base ->
                        base.toHttpUrl()
                            .resolve(rawSoundUrl)
                            ?.toString()
                            .orEmpty()
                    }
                }

                val wordBody: Element? =
                    e.selectFirst(".pos-body .pr.dsense .def-block")
                        ?: e.selectFirst(".idiom-body.didiom-body")
                        ?: e.selectFirst(".def-block")
                        ?: e.selectFirst(".dsense")

                val meaning = wordBody
                    ?.selectFirst(".def.ddef_d, .def.ddef_d.db, .def")
                    ?.text()

                val examples = wordBody
                    ?.select(".examp.dexamp .eg, .eg")
                    ?.map { it.text() }
                    ?.let { ArrayList(it) }
                    ?: arrayListOf()

                results.add(
                    Word(
                        id = 0,
                        title = title,
                        type = type,
                        ipa = ipa,
                        soundUrl = soundUrl,
                        meaning = meaning ?: "No meaning found!",
                        examples = examples
                    )
                )
            }

            if (results.isEmpty()) {
                throw IOException(
                    "No dictionary entries found for '$word'. " +
                            "The page may have changed or verification may not have completed."
                )
            }

            results
        }
    }

    suspend fun getSearchSuggestions(word: String): List<String> {
        val datamuseResults = withContext(Dispatchers.IO) {
            fetchFromDatamuseApi(word)
        }
        if (!datamuseResults.isNullOrEmpty()) {
            return datamuseResults
        }

        val url = buildAutocompleteUrl(word)
        val html = fetchHtml(url)

        return withContext(Dispatchers.IO) {
            // An ordinary JSON endpoint may be wrapped in a <pre>
            // element when its response is displayed in WebView.
            val text = Jsoup.parse(html, url).text().trim()

            val jsonArray = try {
                JSONArray(text)
            } catch (e: Exception) {
                throw IOException(
                    "Invalid autocomplete response: " +
                            text.take(200),
                    e
                )
            }

            buildList {
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.optJSONObject(i)
                        ?: continue

                    val suggestion = obj.optString("word")
                    if (suggestion.isNotBlank()) {
                        add(suggestion)
                    }
                }
            }
        }
    }
}