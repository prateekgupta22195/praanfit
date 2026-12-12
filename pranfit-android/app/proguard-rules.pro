# Default ProGuard rules for PranFit

# Keep Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Keep Room entities
-keep class com.pg.pranfit.data.local.entity.** { *; }

# Keep Retrofit models
-keep class com.pg.pranfit.ui.videos.VideoItem { *; }
-keep class com.pg.pranfit.ui.playlist.PlaylistItem { *; }
