package com.liskovsoft.youtubeapi.browse.v2

import com.liskovsoft.mediaserviceinterfaces.data.ChannelHeader
import com.liskovsoft.youtubeapi.browse.v2.gen.ChannelHeaderData
import com.liskovsoft.youtubeapi.channelgroups.ChannelGroupServiceImpl
import com.liskovsoft.youtubeapi.service.YouTubeSignInService

/**
 * NEWTUBE(channel-header): the header of each channel page loaded lately, by channel id, read by the
 * page once its rows arrive (no request of its own; see [com.liskovsoft.youtubeapi.browse.v2.gen.ChannelHeaderRendererTV]).
 *
 * Several entries, not one: a channel opened from another channel's page must not evict the page
 * underneath, which is still on screen when Back returns to it. A load that brings no header
 * removes the channel's old one, so a stale header (an old subscribed state) is never shown.
 */
internal object ChannelHeaders {
    private const val MAX_ENTRIES = 16

    private val headers = object : LinkedHashMap<String, ChannelHeaderData>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ChannelHeaderData>?): Boolean =
            size > MAX_ENTRIES
    }

    /**
     * The header a channel load brought (or null: none). Signed in, YouTube's subscribed state is the
     * truth and the phone's own list follows it, as the watch page does (WatchNextService).
     */
    @Synchronized
    fun put(requestedChannelId: String, header: ChannelHeaderData?) {
        if (header == null) {
            headers.remove(requestedChannelId)
            return
        }

        headers[requestedChannelId] = header
        header.channelId?.let { if (it != requestedChannelId) headers[it] = header }

        val channelId = header.channelId ?: requestedChannelId
        if (YouTubeSignInService.instance().isSigned && header.subscribed != ChannelGroupServiceImpl.isSubscribed(channelId)) {
            ChannelGroupServiceImpl.subscribe(header.subscribed, channelId, header.title, header.avatarUrl)
        }
    }

    @Synchronized
    fun get(channelId: String?): ChannelHeader? {
        channelId ?: return null
        // A channel opened from an @handle link is asked for by its handle.
        val data = headers[channelId]
            ?: (if (channelId.startsWith("@")) headers.values.lastOrNull { it.handle.equals(channelId, ignoreCase = true) } else null)
            ?: return null
        val id = data.channelId ?: channelId.takeUnless { it.startsWith("@") } ?: return null
        // Signed out, YouTube always says "not subscribed": the phone's own list answers instead.
        val subscribed = if (YouTubeSignInService.instance().isSigned) data.subscribed else ChannelGroupServiceImpl.isSubscribed(id)
        return ChannelHeaderImpl(data, id, subscribed)
    }
}

private class ChannelHeaderImpl(
    private val data: ChannelHeaderData,
    private val id: String,
    private val subscribed: Boolean
) : ChannelHeader {
    override fun getChannelId(): String = id
    override fun getTitle(): String? = data.title
    override fun getHandle(): String? = data.handle
    override fun getSubscriberCount(): String? = data.subscriberCount
    override fun getVideoCount(): String? = data.videoCount
    override fun getViewCount(): String? = data.viewCount
    override fun getJoinedDate(): String? = data.joinedDate
    override fun getCountry(): String? = data.country
    override fun getDescription(): String? = data.description
    override fun getAvatarUrl(): String? = data.avatarUrl
    override fun getBannerUrl(): String? = data.bannerUrl
    override fun isSubscribed(): Boolean = subscribed
}
