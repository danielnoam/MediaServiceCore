package com.liskovsoft.youtubeapi.browse.v2.gen

import com.liskovsoft.youtubeapi.common.models.gen.IconItem
import com.liskovsoft.youtubeapi.common.models.gen.TextItem
import com.liskovsoft.youtubeapi.common.models.gen.ThumbnailItem
import com.liskovsoft.youtubeapi.common.models.gen.getHighResThumbnailUrl
import com.liskovsoft.youtubeapi.common.models.gen.getText
import com.liskovsoft.youtubeapi.common.models.gen.getUrl

/**
 * NEWTUBE(channel-header): `tvSurfaceContentRenderer.header` of a channel's TV browse response - the
 * page the app loads anyway, with the account's token, so the header (and whether the account is
 * subscribed) costs no request of its own. Seen 2026-12-17:
 *
 * ```
 * channelHeaderRenderer
 *   backgroundImage.thumbnails[]   the whole banner image, 16:9, w320..w2120
 *   avatar.thumbnails[]            one 72px avatar (=s72-...; any size can be asked for)
 *   title.simpleText               "Marques Brownlee"
 *   subtitle.lineRenderer.items[]  "@mkbhd", "•", "21.5M subscribers"
 *   buttons[]                      buttonRenderer "Play mix", subscribeButtonRenderer{subscribed, channelId}
 *   selectableDescription.selectableTextRenderer
 *     compactDescription           first line + " ...more"
 *     onSelectCommand.showEngagementPanelEndpoint.engagementPanel
 *       .engagementPanelSectionListRenderer.content.aboutChannelViewModel
 *         description              the whole description
 *         infoRows[]{label, icon.iconType}  country, joined, subscribers, videos, views
 * ```
 *
 * The About links are not in it (the TV client leaves them out); see [ChannelLinksParser].
 */
internal data class TvSurfaceHeader(
    val channelHeaderRenderer: ChannelHeaderRendererTV?
)

internal data class ChannelHeaderRendererTV(
    val backgroundImage: ThumbnailItem?,
    val avatar: ThumbnailItem?,
    val title: TextItem?,
    val subtitle: Subtitle?,
    val buttons: List<Button?>?,
    val selectableDescription: SelectableDescription?
) {
    data class Subtitle(
        val lineRenderer: LineRenderer?
    ) {
        data class LineRenderer(
            val items: List<LineItem?>?
        )

        data class LineItem(
            val lineItemRenderer: LineItemRenderer?
        )

        data class LineItemRenderer(
            val text: TextItem?
        )
    }

    data class Button(
        val subscribeButtonRenderer: SubscribeButton?
    )

    data class SubscribeButton(
        val subscribed: Boolean?,
        val channelId: String?
    )

    data class SelectableDescription(
        val selectableTextRenderer: SelectableTextRenderer?
    ) {
        data class SelectableTextRenderer(
            val compactDescription: TextItem?,
            val onSelectCommand: OnSelectCommand?
        )

        data class OnSelectCommand(
            val showEngagementPanelEndpoint: ShowEngagementPanelEndpoint?
        )

        data class ShowEngagementPanelEndpoint(
            val engagementPanel: EngagementPanel?
        )

        data class EngagementPanel(
            val engagementPanelSectionListRenderer: EngagementPanelSectionListRenderer?
        )

        data class EngagementPanelSectionListRenderer(
            val content: PanelContent?
        )

        data class PanelContent(
            val aboutChannelViewModel: AboutChannelViewModel?
        )
    }

    data class AboutChannelViewModel(
        val description: String?,
        val infoRows: List<InfoRow?>?
    ) {
        data class InfoRow(
            val label: String?,
            val icon: IconItem?
        )
    }
}

/** NEWTUBE(channel-header): the header as the app reads it; see [ChannelHeaderRendererTV]. */
internal data class ChannelHeaderData(
    val channelId: String?,
    val title: String?,
    val handle: String?,
    val subscriberCount: String?,
    val videoCount: String?,
    val viewCount: String?,
    val joinedDate: String?,
    val country: String?,
    val description: String?,
    val avatarUrl: String?,
    val bannerUrl: String?,
    val subscribed: Boolean
)

/** Banner width asked for: enough for a phone's full width at xxhdpi, a fraction of the 2120px one. */
private const val BANNER_WIDTH = 1280
/** Avatar size asked for: the 72dp header avatar at up to 3.5x. */
private const val AVATAR_SIZE = 256

internal fun BrowseResultTV.getChannelHeader(): ChannelHeaderRendererTV? =
    contents?.tvBrowseRenderer?.content?.tvSurfaceContentRenderer?.header?.channelHeaderRenderer

internal fun ChannelHeaderRendererTV.toData(requestedChannelId: String?): ChannelHeaderData? {
    val name = title?.getText()?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val subscribe = buttons?.firstNotNullOfOrNull { it?.subscribeButtonRenderer }
    val about = selectableDescription?.selectableTextRenderer?.onSelectCommand?.showEngagementPanelEndpoint
        ?.engagementPanel?.engagementPanelSectionListRenderer?.content?.aboutChannelViewModel
    val subtitleParts = subtitle?.lineRenderer?.items
        ?.mapNotNull { it?.lineItemRenderer?.text?.getText()?.trim() }
        ?.filter { it.isNotEmpty() && it != "•" && it != "·" }
        .orEmpty()

    fun info(vararg icons: String): String? = about?.infoRows?.firstOrNull { row ->
        row?.icon?.iconType?.let { it in icons } == true && !row?.label.isNullOrBlank()
    }?.label?.trim()

    val handle = subtitleParts.firstOrNull { it.startsWith("@") }
    // The subtitle's count is the short form YouTube puts under the name ("21.5M subscribers");
    // the About row says the same.
    val subscribers = subtitleParts.firstOrNull { it != handle } ?: info("PERSON_RADAR")

    return ChannelHeaderData(
        channelId = subscribe?.channelId ?: requestedChannelId,
        title = name,
        handle = handle,
        subscriberCount = subscribers,
        videoCount = info("MY_VIDEOS"),
        viewCount = info("TRENDING_UP"),
        joinedDate = info("INFO_OUTLINE"),
        country = info("PRIVACY_PUBLIC"),
        description = about?.description?.trim()?.takeIf { it.isNotEmpty() }
            ?: selectableDescription?.selectableTextRenderer?.compactDescription?.getDescriptionWithoutMore(),
        avatarUrl = avatar?.getHighResThumbnailUrl()?.let { resizeAvatar(it) },
        bannerUrl = backgroundImage?.getBannerUrl(),
        subscribed = subscribe?.subscribed == true
    )
}

/** The compact description ends with a " ...more" run that is a button, not text. */
private fun TextItem.getDescriptionWithoutMore(): String? {
    val parts = runs?.mapNotNull { it?.text } ?: return getText()?.trim()?.takeIf { it.isNotEmpty() }
    val kept = if (parts.size > 1) parts.dropLast(1) else parts
    return kept.joinToString("").trim().takeIf { it.isNotEmpty() }
}

/** The smallest banner at least [BANNER_WIDTH] wide, else the widest. */
private fun ThumbnailItem.getBannerUrl(): String? {
    val all = (thumbnails ?: sources)?.filterNotNull()?.filter { !it.url.isNullOrEmpty() } ?: return null
    val widthOf = { t: ThumbnailItem.Thumbnail -> t.width?.toIntOrNull() ?: 0 }
    val pick = all.filter { widthOf(it) >= BANNER_WIDTH }.minByOrNull(widthOf) ?: all.maxByOrNull(widthOf)
    return pick?.getUrl()
}

/** yt3 avatar URLs carry their size ("=s72-c-k..."); ask for one the header can show sharp. */
internal fun resizeAvatar(url: String): String = url.replace(Regex("=s\\d+(-|$)"), "=s$AVATAR_SIZE$1")
