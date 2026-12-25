package app.anibasic.android.ui.screens.settings

import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.Provider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsPresentationTest {

    @Test
    fun `account status distinguishes connected and disconnected accounts`() {
        assertEquals("Not connected", accountStatusText(null))
        val account = ConnectedAccount(
            provider = Provider.ANILIST,
            remoteUserId = "42",
            username = "mika",
            connectedAt = 1L,
        )
        assertEquals("Connected as mika", accountStatusText(account))
    }

    @Test
    fun `appearance summary combines the active theme and accent labels`() {
        assertEquals(
            "AMOLED theme · Emerald accent",
            settingsAppearanceSummary(ExtendedThemeMode.AMOLED, AccentPalette.EMERALD),
        )
        assertEquals(
            "System theme · Smoked Gold accent",
            settingsAppearanceSummary(ExtendedThemeMode.SYSTEM, AccentPalette.MIDNIGHT),
        )
    }

    @Test
    fun `version footer names the build and states no API secrets are bundled`() {
        val footer = settingsVersionFooter("2.7.5", 24)
        assertTrue(footer.contains("AniBasic 2.7.5 (24)"))
        assertTrue(footer.contains("No API secrets are bundled"))
    }

    @Test
    fun `disconnect copy names the provider and warns the token is removed`() {
        val action = SettingsDestructiveAction.DisconnectProvider(Provider.KITSU)
        assertEquals("Disconnect Kitsu?", settingsDestructiveTitle(action))
        val message = settingsDestructiveMessage(action)
        assertTrue(message.contains("Kitsu"))
        assertTrue(message.contains("signed out"))
        assertTrue(message.contains("token"))
        assertTrue(message.contains("stay on this device"))
        assertEquals("Disconnect", settingsDestructiveConfirmLabel(action))
        assertEquals("Disconnected Kitsu", settingsDestructiveSuccessMessage(action))
        assertTrue(settingsDestructiveFailureMessage(action).contains("Couldn't disconnect Kitsu"))
    }

    @Test
    fun `clear history copy states the consequence and is not confused with disconnect`() {
        val action = SettingsDestructiveAction.ClearSearchHistory
        assertEquals("Clear search history?", settingsDestructiveTitle(action))
        val message = settingsDestructiveMessage(action)
        assertTrue(message.contains("recent searches"))
        assertTrue(message.contains("can't be undone"))
        assertEquals("Clear history", settingsDestructiveConfirmLabel(action))
        assertEquals("Search history cleared", settingsDestructiveSuccessMessage(action))
        assertTrue(settingsDestructiveFailureMessage(action).contains("Couldn't clear search history"))

        val disconnect = SettingsDestructiveAction.DisconnectProvider(Provider.ANILIST)
        assertNotEquals(settingsDestructiveTitle(action), settingsDestructiveTitle(disconnect))
        assertNotEquals(settingsDestructiveConfirmLabel(action), settingsDestructiveConfirmLabel(disconnect))
    }

    @Test
    fun `every provider has distinct disconnect copy`() {
        val titles = Provider.entries.map {
            settingsDestructiveTitle(SettingsDestructiveAction.DisconnectProvider(it))
        }
        assertEquals(Provider.entries.size, titles.distinct().size)
        Provider.entries.forEach { provider ->
            val message = settingsDestructiveMessage(SettingsDestructiveAction.DisconnectProvider(provider))
            assertTrue(message.contains(provider.displayName))
        }
    }
}
