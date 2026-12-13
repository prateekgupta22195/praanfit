# Default ProGuard rules for PraanFit

# Keep Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Keep Room entities
-keep class com.pg.praanfit.data.local.entity.** { *; }

# Gson fills these by field name, so R8 must not rename or strip them
-keep class com.pg.praanfit.data.remote.model.** { *; }
-keep class com.pg.praanfit.data.spotify.Spotify*Response { *; }
-keep class com.pg.praanfit.data.spotify.SpotifyPlaylist* { *; }
-keep class com.pg.praanfit.data.spotify.SpotifyImage { *; }
-keep class com.pg.praanfit.data.spotify.SpotifyOwner { *; }
-keep class com.pg.praanfit.data.spotify.SpotifyTracks { *; }
-keep class com.pg.praanfit.data.spotify.SpotifyExternalUrls { *; }