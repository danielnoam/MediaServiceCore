package com.liskovsoft.mediaserviceinterfaces.data;

/**
 * NEWTUBE(channel-header): one of the links a channel lists on its About panel ("Website",
 * "Twitter"...).
 */
public interface ChannelLink {
    String getTitle();
    /** What YouTube shows for it, e.g. "twitter.com/MKBHD". */
    String getDisplayUrl();
    /** Where it leads, without YouTube's redirect page in between. */
    String getUrl();
}
