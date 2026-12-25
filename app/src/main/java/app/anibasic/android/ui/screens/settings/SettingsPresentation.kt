package app.anibasic.android.ui.screens.settings

import app.anibasic.android.domain.model.AccentPalette
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.Provider

/**
 * User-initiated destructive Settings operations that must pass through an explicit confirmation.
 * Pure model so the dialog copy, ViewModel state and tests stay aligned.
 */
sealed interface SettingsDestructiveAction {
    data class DisconnectProvider(val provider: Provider) : SettingsDestructiveAction
    data object ClearSearchHistory : SettingsDestructiveAction
}

internal fun accountStatusText(account: ConnectedAccount?): String =
    if (account != null) "Connected as ${account.username}" else "Not connected"

internal fun settingsAppearanceSummary(
    themeMode: ExtendedThemeMode,
    accentPalette: AccentPalette,
): String = "${themeMode.label} theme · ${accentPalette.label} accent"

internal fun settingsVersionFooter(versionName: String, versionCode: Int): String =
    "AniBasic $versionName ($versionCode)\nNo API secrets are bundled with this build."

internal fun settingsDestructiveTitle(action: SettingsDestructiveAction): String = when (action) {
    is SettingsDestructiveAction.DisconnectProvider -> "Disconnect ${action.provider.displayName}?"
    SettingsDestructiveAction.ClearSearchHistory -> "Clear search history?"
}

internal fun settingsDestructiveMessage(action: SettingsDestructiveAction): String = when (action) {
    is SettingsDestructiveAction.DisconnectProvider ->
        "${action.provider.displayName} will be signed out on this device and its saved sign-in token removed. Your synced library and lists stay on this device."
    SettingsDestructiveAction.ClearSearchHistory ->
        "All recent searches shown on the Search screen will be removed from this device. This can't be undone."
}

internal fun settingsDestructiveConfirmLabel(action: SettingsDestructiveAction): String = when (action) {
    is SettingsDestructiveAction.DisconnectProvider -> "Disconnect"
    SettingsDestructiveAction.ClearSearchHistory -> "Clear history"
}

internal fun settingsDestructiveSuccessMessage(action: SettingsDestructiveAction): String = when (action) {
    is SettingsDestructiveAction.DisconnectProvider -> "Disconnected ${action.provider.displayName}"
    SettingsDestructiveAction.ClearSearchHistory -> "Search history cleared"
}

internal fun settingsDestructiveFailureMessage(action: SettingsDestructiveAction): String = when (action) {
    is SettingsDestructiveAction.DisconnectProvider ->
        "Couldn't disconnect ${action.provider.displayName}. Check your connection and try again."
    SettingsDestructiveAction.ClearSearchHistory ->
        "Couldn't clear search history. Try again."
}
