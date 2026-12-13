# Default ProGuard rules for PraanFit

# Keep Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Keep Room entities
-keep class com.pg.pranfit.data.local.entity.** { *; }

# Gson fills these by field name, so R8 must not rename or strip them
-keep class com.pg.pranfit.data.remote.model.** { *; }
-keep class com.pg.pranfit.data.spotify.Spotify*Response { *; }
-keep class com.pg.pranfit.data.spotify.SpotifyPlaylist* { *; }
-keep class com.pg.pranfit.data.spotify.SpotifyImage { *; }
-keep class com.pg.pranfit.data.spotify.SpotifyOwner { *; }
-keep class com.pg.pranfit.data.spotify.SpotifyTracks { *; }
-keep class com.pg.pranfit.data.spotify.SpotifyExternalUrls { *; }