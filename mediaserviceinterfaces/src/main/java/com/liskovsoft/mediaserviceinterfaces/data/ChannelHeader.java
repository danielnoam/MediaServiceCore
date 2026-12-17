package com.liskovsoft.mediaserviceinterfaces.data;

/**
 * NEWTUBE(channel-header): the top of a channel page - banner, avatar, name, handle, counts, the
 * description and its About details, and whether the account (or, signed out, the phone's own list)
 * is subscribed. Every text is YouTube's own, already in the app's language ("21.5M subscribers").
 * Any of them may be null: channels leave fields out, and YouTube changes the response.
 */
public interface ChannelHeader {
    String getChannelId();
    String getTitle();
    /** "@handle", or null. */
    String getHandle();
    String getSubscriberCount();
    String getVideoCount();
    String getViewCount();
    String getJoinedDate();
    String getCountry();
    /** The full description; the page shows its first lines. */
    String getDescription();
    String getAvatarUrl();
    /** Wide banner, or null for a channel without one. */
    String getBannerUrl();
    boolean isSubscribed();
}
