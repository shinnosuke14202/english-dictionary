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

class DictionarySite(private val context: Context) {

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

                            val synonymsList = ArrayList<String>()
                            val antonymsList = ArrayList<String>()

                            val mSyns = mObj.optJSONArray("synonyms")
                            if (mSyns != null) {
                                for (s in 0 until mSyns.length()) {
                                    val syn = mSyns.optString(s, "")
                                    if (syn.isNotBlank() && !synonymsList.contains(syn)) synonymsList.add(syn)
                                }
                            }

                            val mAnts = mObj.optJSONArray("antonyms")
                            if (mAnts != null) {
                                for (a in 0 until mAnts.length()) {
                                    val ant = mAnts.optString(a, "")
                                    if (ant.isNotBlank() && !antonymsList.contains(ant)) antonymsList.add(ant)
                                }
                            }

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

                                    val dSyns = dObj.optJSONArray("synonyms")
                                    if (dSyns != null) {
                                        for (s in 0 until dSyns.length()) {
                                            val syn = dSyns.optString(s, "")
                                            if (syn.isNotBlank() && !synonymsList.contains(syn)) synonymsList.add(syn)
                                        }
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
                                                examples = examplesList,
                                                synonyms = synonymsList,
                                                antonyms = antonymsList,
                                                source = "Free Dictionary API"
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
                                    examples = examplesList,
                                    source = "Wiktionary"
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

    private suspend fun fetchFromCambridge(word: String): List<Word>? {
        val url = buildDictionaryUrl(word)
        val html = try {
            withContext(Dispatchers.IO) {
                webClient.getHtml(url)
            }
        } catch (e: Exception) {
            return null
        }

        return withContext(Dispatchers.IO) {
            val document: Document = Jsoup.parse(html, url)
            val results = ArrayList<Word>()

            val translationsMap = LinkedHashMap<String, String>()
            val transContainer = document.selectFirst("#translations, .cdo-translations")
            if (transContainer != null) {
                val transItems = transContainer.select(".pr.bw.lp-10.lmt-5, .lmb-10 .pr, .lmt-5")
                for (item in transItems) {
                    val lang = item.selectFirst(".tc-bd")?.text()?.trim().orEmpty()
                    val trans = item.selectFirst(".tc-bb")?.text()?.trim().orEmpty()
                    if (lang.isNotBlank() && trans.isNotBlank()) {
                        translationsMap[lang] = trans
                    }
                }
            }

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

                val rawIpa = e.select(".us .pron .ipa, .uk .pron .ipa, span.ipa.dipa, span.ipa, .pron.dpron, .dpron")
                    .firstOrNull()
                    ?.text()
                    ?.trim()
                    .orEmpty()

                val ipa = if (rawIpa.isNotBlank() && !rawIpa.startsWith("/")) "/$rawIpa/" else rawIpa

                val rawSoundUrl = e.select(
                    ".us.dpron-i source[type=audio/mpeg], .uk.dpron-i source[type=audio/mpeg], source[type=audio/mpeg], amp-audio source"
                ).attr("src")

                val soundUrl = if (rawSoundUrl.isBlank()) {
                    ""
                } else if (rawSoundUrl.startsWith("http")) {
                    rawSoundUrl
                } else {
                    document.baseUri().let { base ->
                        base.toHttpUrl()
                            .resolve(rawSoundUrl)
                            ?.toString()
                            .orEmpty()
                    }
                }

                val synonymsList = ArrayList<String>()
                val antonymsList = ArrayList<String>()

                e.select(".xref.opposite .x-h, .xref.opposites .x-h").forEach { opp ->
                    val txt = opp.text().trim()
                    if (txt.isNotBlank() && !antonymsList.contains(txt)) antonymsList.add(txt)
                }

                e.select(".xref.compare .x-h, .xref.related_words .x-h, .smartt .hw").forEach { rel ->
                    val txt = rel.text().trim()
                    if (txt.isNotBlank() && !synonymsList.contains(txt) && !txt.equals(title, ignoreCase = true)) synonymsList.add(txt)
                }

                val defBlocks = e.select(".def-block.ddef_block, .def-block, .pos-body .pr.dsense")

                if (defBlocks.isNotEmpty()) {
                    for (defBlock in defBlocks) {
                        val meaningText = defBlock.selectFirst(".def.ddef_d, .def.ddef_d.db, .def")?.text()?.trim() ?: continue
                        if (meaningText.isBlank()) continue

                        val examplesList = ArrayList<String>()

                        defBlock.select(".examp, .dexamp, .eg, .deg, span.eg, span.deg, .daccord .eg, ul.hul-u li.eg, li.eg").forEach { exBox ->
                            val egSpan = exBox.selectFirst(".eg, .deg, span.eg, span.deg")
                            val text = (egSpan ?: exBox).text().trim()
                            if (text.isNotBlank() && text.length > 3 && !examplesList.contains(text) && !text.startsWith("See all") && !text.startsWith("These examples")) {
                                examplesList.add(text)
                            }
                        }

                        results.add(
                            Word(
                                id = 0,
                                title = title,
                                type = type,
                                ipa = ipa,
                                soundUrl = soundUrl,
                                meaning = meaningText,
                                examples = examplesList,
                                synonyms = synonymsList,
                                antonyms = antonymsList,
                                translations = translationsMap,
                                source = "Cambridge Dictionary"
                            )
                        )
                    }
                } else {
                    val meaningText = e.selectFirst(".def.ddef_d, .def.ddef_d.db, .def")?.text()?.trim().orEmpty()
                    val examplesList = e.select(".examp, .dexamp, .eg, .deg, span.eg, span.deg, .daccord .eg, ul.hul-u li.eg, li.eg")
                        .map { (it.selectFirst(".eg, .deg, span.eg, span.deg") ?: it).text().trim() }
                        .filter { it.isNotBlank() && it.length > 3 && !it.startsWith("See all") && !it.startsWith("These examples") }
                        .distinct()

                    if (meaningText.isNotBlank()) {
                        results.add(
                            Word(
                                id = 0,
                                title = title,
                                type = type,
                                ipa = ipa,
                                soundUrl = soundUrl,
                                meaning = meaningText,
                                examples = examplesList,
                                synonyms = synonymsList,
                                antonyms = antonymsList,
                                translations = translationsMap,
                                source = "Cambridge Dictionary"
                            )
                        )
                    }
                }
            }

            if (results.isNotEmpty()) results else null
        }
    }

    private fun fetchFromNewFreeDictionaryApi(word: String): List<Word>? {
        val encodedWord = URLEncoder.encode(word.trim().lowercase(), "UTF-8")
        val url = "https://freedictionaryapi.com/api/v1/entries/en/$encodedWord?translations=true"
        return try {
            webClient.httpGet(url).use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null

                val rootObj = JSONObject(body)
                val wordTitle = rootObj.optString("word", word.trim())
                val entriesArray = rootObj.optJSONArray("entries") ?: return null
                val results = ArrayList<Word>()

                for (i in 0 until entriesArray.length()) {
                    val entryObj = entriesArray.getJSONObject(i)
                    val pos = entryObj.optString("partOfSpeech", "")

                    var ipa = ""
                    val pronArray = entryObj.optJSONArray("pronunciations")
                    if (pronArray != null) {
                        for (p in 0 until pronArray.length()) {
                            val pObj = pronArray.getJSONObject(p)
                            val txt = pObj.optString("text", "")
                            if (txt.isNotBlank()) {
                                ipa = txt
                                break
                            }
                        }
                    }

                    val globalSynonyms = ArrayList<String>()
                    val globalAntonyms = ArrayList<String>()
                    entryObj.optJSONArray("synonyms")?.let { arr ->
                        for (s in 0 until arr.length()) {
                            val syn = arr.optString(s, "")
                            if (syn.isNotBlank() && !globalSynonyms.contains(syn)) globalSynonyms.add(syn)
                        }
                    }
                    entryObj.optJSONArray("antonyms")?.let { arr ->
                        for (a in 0 until arr.length()) {
                            val ant = arr.optString(a, "")
                            if (ant.isNotBlank() && !globalAntonyms.contains(ant)) globalAntonyms.add(ant)
                        }
                    }

                    val sensesArray = entryObj.optJSONArray("senses") ?: continue
                    for (s in 0 until sensesArray.length()) {
                        val senseObj = sensesArray.getJSONObject(s)
                        val definition = senseObj.optString("definition", "").trim()
                        if (definition.isBlank()) continue

                        val examplesList = ArrayList<String>()
                        senseObj.optJSONArray("examples")?.let { arr ->
                            for (e in 0 until arr.length()) {
                                val ex = arr.optString(e, "").trim()
                                if (ex.isNotBlank() && !examplesList.contains(ex)) examplesList.add(ex)
                            }
                        }

                        val quotesList = ArrayList<String>()
                        senseObj.optJSONArray("quotes")?.let { arr ->
                            for (q in 0 until arr.length()) {
                                val qObj = arr.optJSONObject(q) ?: continue
                                val qText = qObj.optString("text", "").trim()
                                val ref = qObj.optString("reference", "").trim()
                                val fullQuote = if (ref.isNotBlank()) "$qText — $ref" else qText
                                if (qText.isNotBlank() && !quotesList.contains(fullQuote)) quotesList.add(fullQuote)
                            }
                        }

                        val senseSynonyms = ArrayList(globalSynonyms)
                        senseObj.optJSONArray("synonyms")?.let { arr ->
                            for (synIdx in 0 until arr.length()) {
                                val syn = arr.optString(synIdx, "").trim()
                                if (syn.isNotBlank() && !senseSynonyms.contains(syn)) senseSynonyms.add(syn)
                            }
                        }

                        val senseAntonyms = ArrayList(globalAntonyms)
                        senseObj.optJSONArray("antonyms")?.let { arr ->
                            for (antIdx in 0 until arr.length()) {
                                val ant = arr.optString(antIdx, "").trim()
                                if (ant.isNotBlank() && !senseAntonyms.contains(ant)) senseAntonyms.add(ant)
                            }
                        }

                        val translationsMap = LinkedHashMap<String, String>()
                        senseObj.optJSONArray("translations")?.let { arr ->
                            for (t in 0 until arr.length()) {
                                val tObj = arr.optJSONObject(t) ?: continue
                                val langObj = tObj.optJSONObject("language")
                                val langName = langObj?.optString("name", "") ?: ""
                                val transWord = tObj.optString("word", "")
                                if (langName.isNotBlank() && transWord.isNotBlank()) {
                                    translationsMap[langName] = transWord
                                }
                            }
                        }

                        results.add(
                            Word(
                                id = 0,
                                title = wordTitle,
                                type = pos,
                                ipa = ipa,
                                soundUrl = "",
                                meaning = definition,
                                examples = examplesList,
                                synonyms = senseSynonyms,
                                antonyms = senseAntonyms,
                                translations = translationsMap,
                                source = "FreeDictionaryAPI.com",
                                quotes = quotesList
                            )
                        )
                    }
                }
                if (results.isNotEmpty()) results else null
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getWordMeaning(word: String): List<Word> {
        // Priority 1 (#1 PRIMARY SOURCE): FreeDictionaryAPI.com
        val newFreeApiResults = withContext(Dispatchers.IO) {
            fetchFromNewFreeDictionaryApi(word)
        }
        if (!newFreeApiResults.isNullOrEmpty()) {
            return newFreeApiResults
        }

        // Priority 2: FreeDictionaryAPI.dev
        val freeApiDevResults = withContext(Dispatchers.IO) {
            fetchFromFreeDictionaryApi(word)
        }
        if (!freeApiDevResults.isNullOrEmpty()) {
            return freeApiDevResults
        }

        // Priority 3: Wiktionary REST API
        val wiktionaryResults = withContext(Dispatchers.IO) {
            fetchFromWiktionaryApi(word)
        }
        if (!wiktionaryResults.isNullOrEmpty()) {
            return wiktionaryResults
        }

        // Priority 4 (DEPRECATED / OPTIONAL): Cambridge Dictionary Web Scraping
        val settingsManager = com.example.dictionary.data.preferences.SettingsManager(context)
        if (settingsManager.isCambridgeEnabled) {
            val cambridgeResults = fetchFromCambridge(word)
            if (!cambridgeResults.isNullOrEmpty()) {
                return cambridgeResults
            }
        }

        throw IOException("No dictionary entries found for '$word'.")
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