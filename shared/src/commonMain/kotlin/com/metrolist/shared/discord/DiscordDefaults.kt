package com.metrolist.shared.discord

fun resolveDiscordButtonLabel(
    configured: String,
    default: String,
    localized: String,
): String = if (configured.isEmpty() || configured == default) localized else configured

object DiscordDefaults {
    const val YOUTUBE_WATCH_URL = "https://music.youtube.com/watch?v="

    const val BUTTON1_LABEL = "Open in Versa"
    const val BUTTON1_URL_TEMPLATE = "https://rendiataya.github.io/Versa/s/?v={song.id}"

    const val BUTTON2_LABEL = "Get Versa"
    const val BUTTON2_URL = "https://github.com/rendiataya/Versa/releases/latest"

    // Versa mark shown as the small image (GitHub Pages).
    const val VERSA_ICON_URL = "https://rendiataya.github.io/Versa/versa-icon.png"

    const val STATE_TEMPLATE = "{artist.name}"
    const val DETAILS_TEMPLATE = "{song.name}"

    const val DISCORD_OAUTH_AUTHORIZE = "https://discord.com/oauth2/authorize"
    const val DISCORD_OAUTH_TOKEN = "https://discord.com/api/v10/oauth2/token"
    const val DISCORD_REDIRECT_URI = "metrolist-auth://discord/callback"

    const val DISCORD_SCOPES = "openid sdk.social_layer_presence"
}
