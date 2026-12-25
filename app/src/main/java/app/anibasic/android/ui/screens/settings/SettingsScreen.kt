package app.anibasic.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.anibasic.android.BuildConfig
import app.anibasic.android.domain.model.ConflictPolicy
import app.anibasic.android.domain.model.ExtendedThemeMode
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.ui.components.AniBackground
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSwatchInk
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.components.AniCard
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.components.AniIconButton
import app.anibasic.android.ui.components.AniPill
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AccentPreset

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
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 44.dp),
        ) {
            item(key = "settings_top") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .aniSurface(shape = MaterialTheme.shapes.large, elevated = true)
                        .padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AniIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PREFERENCES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.8.sp,
                        )
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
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
                            text = "NOTICE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.5.sp,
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
                            text = "AniList and MyAnimeList open your browser to approve access. Kitsu has no public browser sign-in, so AniBasic asks for your Kitsu credentials once inside the app.",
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
                        text = "After you approve access, AniList redirects to anibasic://anilist-callback. If AniBasic didn't catch that redirect automatically, paste the full redirect URL — or just the code or token — below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = anilistInput,
                        onValueChange = { anilistInput = it },
                        label = { Text("Redirect URL or token") },
                        placeholder = { Text("anibasic://anilist-callback?code=…") },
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
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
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
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        letterSpacing = 1.8.sp,
        modifier = Modifier.padding(start = 6.dp, top = 22.dp, bottom = 10.dp),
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
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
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
                        .background(AniSwatchInk),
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AniRadius.control))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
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
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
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
