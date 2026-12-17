package com.liskovsoft.youtubeapi.browse.v2

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.liskovsoft.youtubeapi.browse.v2.gen.BrowseResultTV
import com.liskovsoft.youtubeapi.browse.v2.gen.ChannelLinksParser
import com.liskovsoft.youtubeapi.browse.v2.gen.getChannelHeader
import com.liskovsoft.youtubeapi.browse.v2.gen.resizeAvatar
import com.liskovsoft.youtubeapi.browse.v2.gen.toData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * NEWTUBE(channel-header): offline parsing of the channel page header (TV browse response) and of
 * the About panel's links (WEB Search tab + its About continuation). Fixtures: Marques Brownlee,
 * 2026-12-17, trimmed to the header and one shelf.
 */
@RunWith(RobolectricTestRunner::class)
class ChannelHeaderParsingTest {
    private val gson = Gson()
    private val channelId = "UCBJycsmduvYEL83R_U4JriQ"

    @Test
    fun tvChannelPageCarriesTheWholeHeader() {
        val result = gson.fromJson(readResource("browse/tv/2026.12.17_channel.json"), BrowseResultTV::class.java)
        val header = result.getChannelHeader()!!.toData(channelId)!!

        assertEquals(channelId, header.channelId)
        assertEquals("Marques Brownlee", header.title)
        assertEquals("@mkbhd", header.handle)
        assertEquals("21.5M subscribers", header.subscriberCount)
        assertEquals("1,874 videos", header.videoCount)
        assertEquals("5,961,179,313 views", header.viewCount)
        assertEquals("Joined Mar 21, 2008", header.joinedDate)
        assertEquals("United States", header.country)
        // The whole description, not the compact one with its " ...more" button.
        assertTrue(header.description!!, header.description!!.startsWith("MKBHD: Quality Tech Videos"))
        assertTrue(header.description!!, header.description!!.contains("business@MKBHD.com"))
        assertFalse(header.description!!, header.description!!.contains("...more"))
        assertFalse(header.subscribed)
    }

    @Test
    fun headerImagesAreSizedForThePhone() {
        val result = gson.fromJson(readResource("browse/tv/2026.12.17_channel.json"), BrowseResultTV::class.java)
        val header = result.getChannelHeader()!!.toData(channelId)!!

        assertTrue(header.avatarUrl!!, header.avatarUrl!!.startsWith("https://yt3.googleusercontent.com/"))
        assertTrue(header.avatarUrl!!, header.avatarUrl!!.contains("=s256-"))
        assertTrue(header.bannerUrl!!, header.bannerUrl!!.contains("=w1280-"))
    }

    @Test
    fun signedInPageSaysSubscribed() {
        val result = gson.fromJson(readResource("browse/tv/2026.12.17_channel_subscribed.json"), BrowseResultTV::class.java)

        assertTrue(result.getChannelHeader()!!.toData(channelId)!!.subscribed)
    }

    @Test
    fun pageWithoutHeaderHasNone() {
        val result = gson.fromJson("{}", BrowseResultTV::class.java)

        assertNull(result.getChannelHeader()?.toData(channelId))
    }

    @Test
    fun avatarSizeIsRewritten() {
        assertEquals("https://yt3.googleusercontent.com/x=s256-c-k-c0x00ffffff-no-rj",
            resizeAvatar("https://yt3.googleusercontent.com/x=s72-c-k-c0x00ffffff-no-rj"))
        assertEquals("https://yt3.ggpht.com/x=s256", resizeAvatar("https://yt3.ggpht.com/x=s88"))
    }

    @Test
    fun searchTabLeadsToTheAboutPanel() {
        val tab = gson.fromJson(readResource("browse/chrome/2026.12.17_channel_search_tab.json"), JsonObject::class.java)

        assertNotNull(ChannelLinksParser.findAboutToken(tab))
        assertNull(ChannelLinksParser.findAboutToken(JsonObject()))
    }

    @Test
    fun aboutPanelListsTheLinksWithoutYouTubesRedirect() {
        val about = gson.fromJson(readResource("browse/chrome/2026.12.17_channel_about.json"), JsonObject::class.java)
        val links = ChannelLinksParser.parseLinks(about)

        assertTrue(links.isNotEmpty())
        val twitter = links.first { it.title == "Twitter" }
        assertEquals("twitter.com/MKBHD", twitter.displayUrl)
        assertEquals("http://twitter.com/MKBHD", twitter.url)
        links.forEach { assertFalse(it.url, it.url.contains("youtube.com/redirect")) }
    }

    @Test
    fun plainLinksAreKept() {
        assertEquals("https://example.com/a", ChannelLinksParser.unwrapRedirect("https://example.com/a"))
        assertEquals("https://example.com/a?b=c",
            ChannelLinksParser.unwrapRedirect("https://www.youtube.com/redirect?event=x&q=https%3A%2F%2Fexample.com%2Fa%3Fb%3Dc"))
    }

    private fun readResource(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.bufferedReader(Charsets.UTF_8).use { it.readText() }
}
