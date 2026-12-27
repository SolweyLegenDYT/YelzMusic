package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import com.example.music.model.AppAppearanceConfig
import com.example.music.model.PlaybackState
import com.example.music.model.ProfileConfig
import com.example.music.ui.YelzAppearanceScreen
import com.example.music.ui.YelzHomeScreen
import com.example.music.ui.YelzProfileScreen
import com.example.music.ui.YelzSearchScreen
import com.example.ui.theme.YelzMusicTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProfileCrashTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun renderProfileScreenWithDiscordExpanded() {
        val state = PlaybackState(profile = ProfileConfig(discordEnabled = true))
        rule.setContent {
            YelzMusicTheme(appearance = AppAppearanceConfig(fontId = "poppins_wide")) {
                YelzProfileScreen(
                    state = state,
                    onUpdateProfile = {},
                    onUpdateAppearance = {},
                    onPickProfilePhoto = {},
                    onOpenAppearance = {},
                    onOpenWidgets = {},
                    onSetPinLock = {},
                    onExportBackup = {},
                    onImportBackup = {},
                    onClearCache = {},
                    onResetAll = {},
                    onShareCurrent = {},
                    onCopyDiscordStatus = {},
                )
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun renderSpotifyHomeAndSearch() {
        rule.setContent {
            YelzMusicTheme {
                YelzHomeScreen(
                    state = PlaybackState(),
                    onPlayTrackById = {},
                    onOpenNowPlaying = {},
                    onToggleLike = {},
                    onAddToPlaylist = {},
                    onShareTrack = {},
                    onSelectPlaylistAndOpen = {},
                    onOpenWidgets = {},
                    onOpenAppearance = {},
                    onOpenProfile = {},
                    onOpenNotifications = {},
                )
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun renderSearchGenreGrid() {
        rule.setContent {
            YelzMusicTheme {
                YelzSearchScreen(
                    state = PlaybackState(),
                    onPlayTrackById = {},
                    onOpenNowPlaying = {},
                    onToggleLike = {},
                    onAddToPlaylist = {},
                )
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun renderAppearanceScreen() {
        rule.setContent {
            YelzMusicTheme(appearance = AppAppearanceConfig(fontId = "bebas")) {
                YelzAppearanceScreen(
                    appearance = AppAppearanceConfig(fontId = "bebas"),
                    onUpdateAppearance = {},
                    onImportBgImage = {},
                    onImportBgVideo = {},
                    onImportCustomLogo = {},
                    onClose = {},
                )
            }
        }
        rule.waitForIdle()
    }
}
