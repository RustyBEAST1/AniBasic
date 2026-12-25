package app.anibasic.android.ui.screens.settings

import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.anibasic.android.core.ApiConfig
import app.anibasic.android.ui.components.AniActionPill
import app.anibasic.android.ui.components.AniDivider
import app.anibasic.android.ui.theme.AniLayout
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniSpacingScale
import app.anibasic.android.ui.theme.AniType
import app.anibasic.android.ui.theme.LocalAniSurfaces
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Settings & Appearance dialogs extracted in Phase 3K.
 *
 * Contains the shared destructive confirmation, the account sign-in dialogs preserved from the
 * legacy Settings screen, and the inline dialog error panel. Every error is rendered in the
 * dialog that owns the failed operation so failures stay visible while the dialog is open.
 */

/** Inline error panel with a polite live region, used inside destructive confirmation dialogs. */
@Composable
internal fun SettingsDialogError(
    message: String,
    modifier: Modifier = Modifier,
) {
    val errorColor = MaterialTheme.colorScheme.error
    val shape = RoundedCornerShape(AniRadius.compact)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(errorColor.copy(alpha = 0.12f))
            .border(1.dp, errorColor.copy(alpha = 0.35f), shape)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(AniSpacingScale.space3),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = errorColor,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(18.dp),
        )
        Spacer(Modifier.width(AniSpacingScale.space2))
        Text(
            text = message,
            style = AniType.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Shared destructive confirmation used by Settings and Appearance. Opening the dialog never runs
 * the action; Cancel/dismiss is the safe default, and confirms are blocked and show progress while
 * the ViewModel is busy. Failures stay visible inline and only a successful result closes it.
 */
@Composable
internal fun DestructiveConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    busy: Boolean,
    error: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        shape = MaterialTheme.shapes.extraLarge,
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = LocalAniSurfaces.current.contentSurfaceRaised,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AniSpacingScale.space3)) {
                Text(
                    text = message,
                    style = AniType.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (error != null) {
                    SettingsDialogError(message = error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !busy,
                modifier = Modifier.heightIn(min = AniLayout.touchTargetMin),
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.width(AniSpacingScale.space2))
                }
                Text(
                    text = confirmLabel,
                    style = AniType.button,
                    color = if (busy) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.heightIn(min = AniLayout.touchTargetMin),
            ) {
                Text(
                    text = "Cancel",
                    style = AniType.button,
                    color = if (busy) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        },
    )
}

/** Kitsu credential exchange dialog. Fields are cleared before sign-in or dismissal. */
@Composable
internal fun KitsuSignInDialog(
    onDismiss: () -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
) {
    var kitsuEmail by remember { mutableStateOf("") }
    var kitsuPassword by remember { mutableStateOf("") }
    val canSubmit = kitsuEmail.isNotBlank() && kitsuPassword.isNotEmpty()
    val clearAndDismiss = {
        kitsuEmail = ""
        kitsuPassword = ""
        onDismiss()
    }
    AlertDialog(
        shape = MaterialTheme.shapes.extraLarge,
        onDismissRequest = clearAndDismiss,
        containerColor = LocalAniSurfaces.current.contentSurfaceRaised,
        title = {
            Text(
                text = "Connect Kitsu",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column {
                Text(
                    text = "Kitsu has no public browser sign-in. Your Kitsu email and password are sent once to Kitsu to obtain a token; the password itself is never stored by AniBasic.",
                    style = AniType.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(AniSpacingScale.space3))
                OutlinedTextField(
                    value = kitsuEmail,
                    onValueChange = { kitsuEmail = it },
                    label = { Text("Kitsu email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = settingsFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(AniSpacingScale.space2))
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
                    onSignIn(email, password)
                },
                enabled = canSubmit,
            ) {
                Text(
                    text = "Sign in",
                    style = AniType.button,
                    color = if (canSubmit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = clearAndDismiss) {
                Text(
                    text = "Cancel",
                    style = AniType.button,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    )
}

/** Manual AniList redirect fallback dialog. Input is cleared before completing or dismissing. */
@Composable
internal fun AniListCallbackDialog(
    onDismiss: () -> Unit,
    onComplete: (String) -> Unit,
) {
    var anilistInput by remember { mutableStateOf("") }
    val clearAndDismiss = {
        anilistInput = ""
        onDismiss()
    }
    AlertDialog(
        shape = MaterialTheme.shapes.extraLarge,
        onDismissRequest = clearAndDismiss,
        containerColor = LocalAniSurfaces.current.contentSurfaceRaised,
        title = {
            Text(
                text = "Finish AniList sign-in",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column {
                Text(
                    text = "After you approve access, AniList redirects to anibasic://anilist-callback. If AniBasic didn't catch that redirect automatically, paste the full redirect URL — or just the code or token — below.",
                    style = AniType.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(AniSpacingScale.space3))
                OutlinedTextField(
                    value = anilistInput,
                    onValueChange = { anilistInput = it },
                    label = { Text("Redirect URL or token") },
                    placeholder = { Text("anibasic://anilist-callback?code=…") },
                    maxLines = 4,
                    textStyle = AniType.bodySmall.copy(fontFamily = FontFamily.Monospace),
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
                    onComplete(input)
                },
                enabled = anilistInput.isNotBlank(),
            ) {
                Text(
                    text = "Finish",
                    style = AniType.button,
                    color = if (anilistInput.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = clearAndDismiss) {
                Text(
                    text = "Cancel",
                    style = AniType.button,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    )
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

/**
 * In-app AniList OAuth sheet. The WebView loads AniList's own authorization page, and the
 * redirect to the configured callback (normally anibasic://anilist-callback) is intercepted
 * before Android leaves the app, then handed to the auth repository. If the page cannot load
 * or the user prefers, they can switch to pasting the redirect link manually.
 */
@Composable
internal fun AniListSignInDialog(
    authUrl: String,
    onRedirect: (String) -> Unit,
    onDismiss: () -> Unit,
    onPasteInstead: () -> Unit,
) {
    val context = LocalContext.current
    val callbackBase = remember {
        ApiConfig.anilistRedirectUri.ifBlank { "anibasic://anilist-callback" }
    }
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
                        .padding(start = AniSpacingScale.space5, end = AniSpacingScale.space3, top = 10.dp, bottom = AniSpacingScale.space2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sign in to AniList",
                            style = AniType.cardTitle,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Approve access inside AniBasic. Your AniList password is only entered on AniList's page.",
                            style = AniType.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(AniSpacingScale.space2))
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Close",
                            style = AniType.button,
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
                                style = AniType.cardTitleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(AniSpacingScale.space2))
                            Text(
                                text = errorMessage.orEmpty(),
                                style = AniType.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            AniActionPill(
                                label = "Try again",
                                primary = true,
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
                                style = AniType.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                AniDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AniSpacingScale.space5, vertical = AniSpacingScale.space2),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Trouble signing in? Use the redirect link instead.",
                        style = AniType.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(AniSpacingScale.space3))
                    TextButton(
                        onClick = {
                            webView.stopLoading()
                            onPasteInstead()
                        },
                    ) {
                        Text(
                            text = "Paste link instead",
                            style = AniType.button,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
