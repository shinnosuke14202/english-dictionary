package com.example.dictionary.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.dictionary.network.OKHttpWebClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class UpdateInfo(
    val versionTag: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val isUpdateAvailable: Boolean
)

object AppUpdateManager {
    const val CURRENT_VERSION_TAG = "v1.3.2"
    private const val GITHUB_RELEASES_API = "https://api.github.com/repos/shinnosuke14202/english-dictionary/releases/latest"
    private val webClient = OKHttpWebClient()

    suspend fun checkForUpdates(): UpdateInfo? {
        return withContext(Dispatchers.IO) {
            try {
                webClient.httpGet(GITHUB_RELEASES_API).use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) return@withContext null

                    val jsonObj = JSONObject(body)
                    val tagName = jsonObj.optString("tag_name", "").trim()
                    val bodyNotes = jsonObj.optString("body", "Bug fixes and improvements.").trim()
                    val htmlUrl = jsonObj.optString("html_url", "https://github.com/shinnosuke14202/english-dictionary/releases")

                    var downloadUrl = ""
                    val assetsArray = jsonObj.optJSONArray("assets")
                    if (assetsArray != null) {
                        for (i in 0 until assetsArray.length()) {
                            val asset = assetsArray.optJSONObject(i) ?: continue
                            val assetName = asset.optString("name", "")
                            if (assetName.endsWith(".apk", ignoreCase = true)) {
                                downloadUrl = asset.optString("browser_download_url", "")
                                break
                            }
                        }
                    }

                    if (downloadUrl.isBlank()) {
                        downloadUrl = htmlUrl
                    }

                    val isNewer = compareVersions(tagName, CURRENT_VERSION_TAG) > 0

                    UpdateInfo(
                        versionTag = if (tagName.startsWith("v")) tagName else "v$tagName",
                        releaseNotes = bodyNotes,
                        downloadUrl = downloadUrl,
                        releasePageUrl = htmlUrl,
                        isUpdateAvailable = isNewer
                    )
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    fun openDownloadUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Ignore
        }
    }

    private fun compareVersions(v1: String, v2: String): Int {
        val clean1 = v1.removePrefix("v").removePrefix("V").split(".")
        val clean2 = v2.removePrefix("v").removePrefix("V").split(".")
        val length = maxOf(clean1.size, clean2.size)

        for (i in 0 until length) {
            val p1 = clean1.getOrNull(i)?.toIntOrNull() ?: 0
            val p2 = clean2.getOrNull(i)?.toIntOrNull() ?: 0
            if (p1 != p2) {
                return p1.compareTo(p2)
            }
        }
        return 0
    }
}
