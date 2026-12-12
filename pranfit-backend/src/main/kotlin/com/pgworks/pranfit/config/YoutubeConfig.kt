package com.pgworks.pranfit.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@ConfigurationProperties(prefix = "pranfit.youtube")
class YoutubeConfig {
    var apiKey: String = ""
    var channelIds: List<String> = emptyList()
    var playlistIds: String = ""
}
