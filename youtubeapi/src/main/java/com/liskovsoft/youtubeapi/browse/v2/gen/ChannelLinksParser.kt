package com.liskovsoft.youtubeapi.browse.v2.gen

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.liskovsoft.mediaserviceinterfaces.data.ChannelLink
import java.net.URI
import java.net.URLDecoder

/**
 * NEWTUBE(channel-header): the links of a channel's About panel, which the TV header leaves out.
 * Two small anonymous WEB requests, made only when the About sheet opens:
 *
 * 1. the channel's Search tab (the lightest tab, ~8 KB gzipped; every tab carries the header):
 *    `header.pageHeaderRenderer...descriptionPreviewViewModel` holds the About panel's
 *    `continuationCommand.token`;
 * 2. that continuation: `aboutChannelViewModel.links[].channelExternalLinkViewModel`
 *    {title.content, link.content, link.commandRuns[].onTap.innertubeCommand.urlEndpoint.url}.
 *
 * Read as a JSON tree, by key, not by a fixed path: both responses are deep and YouTube moves
 * them around; finding the keys anywhere keeps working through most of those moves.
 */
internal object ChannelLinksParser {
    fun findAboutToken(searchTab: JsonElement?): String? {
        val header = (searchTab as? JsonObject)?.get("header") ?: return null
        // The description's panel first; the "and 4 more links" line opens the same panel.
        for (key in listOf("descriptionPreviewViewModel", "attributionViewModel")) {
            val owner = findFirst(header, key) ?: continue
            val command = findFirst(owner, "continuationCommand") as? JsonObject ?: continue
            command.string("token")?.let { return it }
        }
        return null
    }

    fun parseLinks(about: JsonElement?): List<ChannelLink> {
        val result = mutableListOf<ChannelLink>()
        about ?: return result
        findAll(about, "channelExternalLinkViewModel") { model ->
            val obj = model as? JsonObject ?: return@findAll
            val title = (obj.get("title") as? JsonObject)?.string("content")?.trim()
            val link = obj.get("link") as? JsonObject
            val display = link?.string("content")?.trim()
            val target = link?.let { findFirst(it, "urlEndpoint") as? JsonObject }?.string("url")
            val url = unwrapRedirect(target) ?: display?.let { if (it.contains("://")) it else "https://$it" }
            if (!display.isNullOrEmpty() && url != null) {
                result.add(ChannelLinkImpl(title?.takeIf { it.isNotEmpty() } ?: display, display, url))
            }
        }
        return result
    }

    /** youtube.com/redirect?...&q=<target>: the target itself, so the browser skips YouTube's warning page. */
    fun unwrapRedirect(url: String?): String? {
        url ?: return null
        val uri = try { URI(url) } catch (e: Exception) { return url }
        if (uri.host?.endsWith("youtube.com") != true || uri.path != "/redirect") {
            return url
        }
        val q = uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("q=") }?.substring(2) ?: return url
        return try { URLDecoder.decode(q, "UTF-8") } catch (e: Exception) { url }
    }

    private fun JsonObject.string(key: String): String? {
        val value = get(key)
        return if (value != null && value.isJsonPrimitive) value.asString else null
    }

    private fun findFirst(root: JsonElement, key: String): JsonElement? {
        when (root) {
            is JsonObject -> {
                root.get(key)?.let { return it }
                for ((_, value) in root.entrySet()) {
                    findFirst(value, key)?.let { return it }
                }
            }
            is JsonArray -> for (value in root) {
                findFirst(value, key)?.let { return it }
            }
            else -> {}
        }
        return null
    }

    private fun findAll(root: JsonElement, key: String, onFound: (JsonElement) -> Unit) {
        when (root) {
            is JsonObject -> for ((name, value) in root.entrySet()) {
                if (name == key) onFound(value) else findAll(value, key, onFound)
            }
            is JsonArray -> for (value in root) findAll(value, key, onFound)
            else -> {}
        }
    }
}

internal data class ChannelLinkImpl(
    private val title: String,
    private val displayUrl: String,
    private val url: String
) : ChannelLink {
    override fun getTitle(): String = title
    override fun getDisplayUrl(): String = displayUrl
    override fun getUrl(): String = url
}
