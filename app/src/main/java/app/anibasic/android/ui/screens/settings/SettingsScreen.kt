package app.anibasic.android.ui.screens.settings

import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.BuildConfig
import app.anibasic.android.domain.model.ConflictPolicy
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.SwatchCheckInk
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.components.AniScreenHeader
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AccentPreset
import app.anibasic.android.ui.theme.pressScale
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences

    var kitsuEmail by remember { mutableStateOf("") }
    var kitsuPassword by remember { mutableStateOf("") }
    var anilistInput by remember { mutableStateOf("") }

    AniBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 44.dp),
        ) {
            item(key = "settings_top") {
                AniScreenHeader(
                    title = "Settings",
                    onBack = onBack,
                )
            }

            state.statusMessage?.let { message ->
                item(key = "settings_message") {
                    AniCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 6.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = "Notice",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // ---- Appearance shortcut + inline theme controls -------------------------------
            item(key = "appearance_section") {
                Column {
                    SectionLabel("Appearance")
                    SettingsCard {
                        SettingLinkRow(
                            icon = Icons.Rounded.Palette,
                            title = "Look, layout & typography",
                            subtitle = "${state.extendedThemeMode.label} theme · ${state.accentPalette.label} accent",
                            onClick = onOpenAppearance,
                        )
                        AniDivider()
                        Text(
                            text = "Theme",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ExtendedThemeMode.entries.forEach { mode ->
                                AniPill(
                                    label = mode.label,
                                    selected = state.extendedThemeMode == mode,
                                    onClick = { viewModel.setExtendedThemeMode(mode) },
                                )
                            }
                        }
                        Text(
                            text = "Accent",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 16.dp, bottom = 10.dp),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                AccentSwatch(
                                    preset = preset,
                                    selected = state.accentPreset == preset,
                                    onClick = { viewModel.setAccentPreset(preset) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            // ---- Accounts -----------------------------------------------------------------
            item(key = "accounts_section") {
                Column {
                    SectionLabel("Accounts")
                    SettingsCard {
                        Text(
                            text = "AniList sign-in opens inside the app once an AniList API client ID is set below. MyAnimeList opens your browser to approve access. Kitsu has no public browser sign-in, so AniBasic asks for your Kitsu credentials once inside the app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                        )
                        Provider.entries.forEachIndexed { index, provider ->
                            val account = state.accounts[provider]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = provider.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (account != null) "Connected as ${account.username}" else "Not connected",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (account != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                if (account != null) {
                                    AniPill(
                                        label = "Disconnect",
                                        selected = false,
                                        onClick = { viewModel.disconnectProvider(provider) },
                                    )
                                } else {
                                    AniPill(
                                        label = "Connect",
                                        selected = true,
                                        onClick = { viewModel.connectProvider(provider) },
                                    )
                                }
                            }
                            if (index < Provider.entries.lastIndex) AniDivider()
                        }
                        AniDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AniList API client",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = when {
                                        state.aniListClientIdFromBuild -> "Provided by this build."
                                        state.aniListConfigured -> "Client ID saved on this device."
                                        else -> "Add your AniList API client ID to sign in. It stays on this device."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!state.aniListClientIdFromBuild) {
                                Spacer(Modifier.width(10.dp))
                                AniPill(
                                    label = if (state.aniListConfigured) "Edit" else "Set up",
                                    selected = !state.aniListConfigured,
                                    onClick = { viewModel.openAniListConfig() },
                                )
                            }
                        }
                    }
                }
            }

            // ---- Catalog & sync -----------------------------------------------------------
            item(key = "catalog_section") {
                Column {
                    SectionLabel("Catalog & sync")
                    SettingsCard {
                        Text(
                            text = "Default catalog",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                        )
                        Text(
                            text = "Used for Discover, Browse and new searches.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Provider.entries.forEach { provider ->
                                AniPill(
                                    label = provider.displayName,
                                    selected = prefs.defaultCatalogProvider == provider,
                                    onClick = { viewModel.setDefaultCatalogProvider(provider) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        AniDivider()
                        ToggleRow(
                            title = "Sync automatically after connecting",
                            description = "Run a first sync as soon as an account finishes linking.",
                            checked = prefs.autoSyncOnConnect,
                            onCheckedChange = { viewModel.setAutoSyncOnConnect(it) },
                        )
                        AniDivider()
                        ToggleRow(
                            title = "High-quality artwork only",
                            description = "Prefer sharp, large posters. Smaller provider images are used only when nothing better exists.",
                            checked = prefs.highQualityArtworkOnly,
                            onCheckedChange = { viewModel.setHighQualityArtworkOnly(it) },
                        )
                        AniDivider()
                        ToggleRow(
                            title = "Show Anime Trailers",
                            description = "Show a trailer card on anime details when the catalog has one. Turn off to hide it and skip loading trailer data.",
                            checked = prefs.showTrailers,
                            onCheckedChange = { viewModel.setShowTrailers(it) },
                        )
                    }
                }
            }

            item(key = "conflict_section") {
                Column {
                    SectionLabel("When devices disagree")
                    SettingsCard {
                        Text(
                            text = "Conflict policy",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        ConflictPolicy.entries.forEach { policy ->
                            ChoiceRow(
                                selected = prefs.conflictPolicy == policy,
                                title = policy.label,
                                description = policy.description,
                                onClick = { viewModel.setConflictPolicy(policy) },
                            )
                        }
                    }
                }
            }

            // ---- Data ---------------------------------------------------------------------
            item(key = "data_section") {
                Column {
                    SectionLabel("Data on this device")
                    SettingsCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Search history",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Recent searches shown on the Search screen.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            AniPill(
                                label = "Clear",
                                selected = false,
                                onClick = { viewModel.clearSearchHistory() },
                            )
                        }
                    }
                }
            }

            item(key = "settings_footer") {
                Text(
                    text = "AniBasic ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\nNo API secrets are bundled with this build.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                )
            }
        }
    }

    if (state.showKitsuLoginDialog) {
        AlertDialog(
            shape = MaterialTheme.shapes.extraLarge,
            onDismissRequest = { viewModel.dismissKitsuDialog() },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Connect Kitsu",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column {
                    Text(
                        text = "Kitsu has no public browser sign-in. Your Kitsu email and password are sent once to Kitsu to obtain a token; the password itself is never stored by AniBasic.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = kitsuEmail,
                        onValueChange = { kitsuEmail = it },
                        label = { Text("Kitsu email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = settingsFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = kitsuPassword,
                        onValueChange = { kitsuPassword = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = settingsFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val email = kitsuEmail.trim()
                        val password = kitsuPassword
                        kitsuEmail = ""
                        kitsuPassword = ""
                        viewModel.signInKitsu(email, password)
                    },
                    enabled = kitsuEmail.isNotBlank() && kitsuPassword.isNotEmpty(),
                ) {
                    Text(
                        text = "Sign in",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (kitsuEmail.isNotBlank() && kitsuPassword.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        kitsuEmail = ""
                        kitsuPassword = ""
                        viewModel.dismissKitsuDialog()
                    },
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
        )
    }

    if (state.showAniListCallbackDialog) {
        AlertDialog(
            shape = MaterialTheme.shapes.extraLarge,
            onDismissRequest = { viewModel.dismissAniListDialog() },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Finish AniList sign-in",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column {
                    Text(
                        text = "After you approve access, AniList redirects to ${state.aniListRedirectUri}. If AniBasic didn't catch that redirect automatically, paste the full redirect URL or just the code or token below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = anilistInput,
                        onValueChange = { anilistInput = it },
                        label = { Text("Redirect URL or token") },
                        placeholder = { Text("anibasic://anilist-callback?code=...") },
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        colors = settingsFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val input = anilistInput.trim()
                        anilistInput = ""
                        viewModel.completeAniListRedirect(input)
                    },
                    enabled = anilistInput.isNotBlank(),
                ) {
                    Text(
                        text = "Finish",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (anilistInput.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        anilistInput = ""
                        viewModel.dismissAniListDialog()
                    },
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
        )
    }

    if (state.showAniListConfigDialog) {
        AniListConfigDialog(
            initialClientId = state.aniListSavedClientId,
            initialRedirectUri = state.aniListSavedRedirectUri.ifBlank { "anibasic://anilist-callback" },
            canRemove = state.aniListSavedClientId.isNotBlank(),
            onSave = { id, redirect -> viewModel.saveAniListConfig(id, redirect) },
            onRemove = { viewModel.clearAniListConfig() },
            onDismiss = { viewModel.dismissAniListConfig() },
        )
    }

    val aniListAuthUrl = state.aniListAuthUrl
    if (aniListAuthUrl != null) {
        AniListSignInDialog(
            authUrl = aniListAuthUrl,
            callbackBase = state.aniListRedirectUri,
            onRedirect = { viewModel.completeAniListRedirect(it) },
            onDismiss = { viewModel.dismissAniListAuth() },
            onPasteInstead = { viewModel.openAniListManualEntry() },
        )
    }
}

/**
 * Lets the user set the AniList API client ID used for sign-in when the build itself has none.
 * The client ID is public and stored only on this device; no client secret is collected here.
 */
@Composable
private fun AniListConfigDialog(
    initialClientId: String,
    initialRedirectUri: String,
    canRemove: Boolean,
    onSave: (String, String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var clientId by remember { mutableStateOf(initialClientId) }
    var redirectUri by remember { mutableStateOf(initialRedirectUri) }
    var invalidClientId by remember { mutableStateOf(false) }
    val trimmedId = clientId.trim()
    val validClientId = trimmedId.isNotEmpty() && trimmedId.all { it.isDigit() }
    AlertDialog(
        shape = MaterialTheme.shapes.extraLarge,
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "AniList API client",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column {
                Text(
                    text = "AniList sign-in uses an AniList API client. At anilist.co create an API client with the redirect URL anibasic://anilist-callback, then paste its numeric Client ID here. The ID stays on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = clientId,
                    onValueChange = {
                        clientId = it
                        invalidClientId = false
                    },
                    label = { Text("AniList client ID") },
                    singleLine = true,
                    isError = invalidClientId,
                    supportingText = if (invalidClientId) {
                        { Text("Enter the numeric client ID from AniList.") }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = settingsFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = redirectUri,
                    onValueChange = { redirectUri = it },
                    label = { Text("Redirect URI") },
                    singleLine = true,
                    colors = settingsFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (!validClientId) {
                        invalidClientId = true
                    } else {
                        onSave(trimmedId, redirectUri.trim())
                    }
                },
            ) {
                Text(
                    text = "Save and sign in",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (validClientId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (canRemove) {
                    TextButton(onClick = onRemove) {
                        Text(
                            text = "Remove",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
    )
}

/**
 * In-app AniList OAuth sheet. The WebView loads AniList's own authorization page, and the
 * redirect to the configured callback (normally anibasic://anilist-callback) is intercepted
 * before Android leaves the app, then handed to the auth repository. If the page cannot load
 * or the user prefers, they can switch to pasting the redirect link manually.
 */
@Composable
private fun AniListSignInDialog(
    authUrl: String,
    callbackBase: String,
    onRedirect: (String) -> Unit,
    onDismiss: () -> Unit,
    onPasteInstead: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnRedirect by rememberUpdatedState(onRedirect)
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val webView = remember(authUrl, callbackBase) {
        val handled = AtomicBoolean(false)
        val interceptCallback: (String) -> Boolean = { url ->
            val isCallback = url.startsWith("anibasic://", ignoreCase = true) ||
                (callbackBase.isNotBlank() && url.startsWith(callbackBase, ignoreCase = true))
            if (isCallback) {
                if (handled.compareAndSet(false, true)) currentOnRedirect(url)
                true
            } else {
                false
            }
        }
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val url = request?.url?.toString() ?: return false
                    return interceptCallback(url)
                }

                @Deprecated("Deprecated in Java")
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    return url != null && interceptCallback(url)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    if (url != null && interceptCallback(url)) {
                        view?.stopLoading()
                        return
                    }
                    super.onPageStarted(view, url, favicon)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (errorMessage == null) isLoading = false
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        isLoading = false
                        errorMessage = error?.description?.toString()?.takeIf { it.isNotBlank() }
                            ?: "AniList sign-in could not load."
                    }
                }
            }
            loadUrl(authUrl)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.webViewClient = WebViewClient()
            webView.destroy()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sign in to AniList",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Approve access inside AniBasic. Your AniList password is only entered on AniList's page.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Close",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                AniDivider()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        factory = { webView },
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (errorMessage != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "AniList sign-in couldn't load",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            AniPill(
                                label = "Try again",
                                selected = true,
                                onClick = {
                                    errorMessage = null
                                    isLoading = true
                                    webView.loadUrl(authUrl)
                                },
                            )
                        }
                    } else if (isLoading) {
                        Row(
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Loading AniList...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                AniDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Trouble signing in? Use the redirect link instead.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    TextButton(
                        onClick = {
                            webView.stopLoading()
                            onPasteInstead()
                        },
                    ) {
                        Text(
                            text = "Paste link instead",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = LocalAniSurfaces.current.card,
    unfocusedContainerColor = LocalAniSurfaces.current.card,
    disabledContainerColor = LocalAniSurfaces.current.card,
    errorContainerColor = LocalAniSurfaces.current.card,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp)
            .semantics { heading() },
    )
}

@Composable
internal fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AniCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        content = content,
    )
}

@Composable
private fun AccentSwatch(
    preset: AccentPreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val dot = preset.primaryDark
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(AniRadius.compact))
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = "${preset.label} accent"
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(dot)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(SwatchCheckInk),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = preset.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
internal fun SettingLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.985f)
            .clip(RoundedCornerShape(AniRadius.control))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }
}

@Composable
private fun ChoiceRow(
    selected: Boolean,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AniRadius.compact))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
