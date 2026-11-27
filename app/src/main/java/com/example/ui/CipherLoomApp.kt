package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.EnhancedEncryption
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.crypto.CodeLanguage
import com.example.crypto.WebDecoderHtmlGenerator
import kotlinx.coroutines.launch
import java.io.File

private data class NavDestination(
    val tab: CipherTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(
        tab = CipherTab.ENCRYPT,
        labelRes = R.string.nav_encrypt,
        selectedIcon = Icons.Filled.EnhancedEncryption,
        unselectedIcon = Icons.Outlined.EnhancedEncryption,
        testTag = "nav_tab_encrypt"
    ),
    NavDestination(
        tab = CipherTab.DECRYPT,
        labelRes = R.string.nav_decrypt,
        selectedIcon = Icons.Filled.LockOpen,
        unselectedIcon = Icons.Outlined.LockOpen,
        testTag = "nav_tab_decrypt"
    ),
    NavDestination(
        tab = CipherTab.WEB_PORTAL,
        labelRes = R.string.nav_web_portal,
        selectedIcon = Icons.Filled.Language,
        unselectedIcon = Icons.Outlined.Language,
        testTag = "nav_tab_web_portal"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CipherLoomApp(
    viewModel: CipherViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.EnhancedEncryption,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.toggleDarkTheme() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_theme_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.darkTheme) {
                                    Icons.Filled.LightMode
                                } else {
                                    Icons.Filled.DarkMode
                                },
                                contentDescription = stringResource(R.string.cd_toggle_theme),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                modifier = Modifier.testTag(dest.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                modifier = Modifier.testTag(dest.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.activeTab) {
                        CipherTab.ENCRYPT -> {
                            EncryptScreen(
                                uiState = uiState,
                                onPlaintextChange = viewModel::onPlaintextChange,
                                onClearPlaintext = viewModel::clearPlaintext,
                                onUseCustomPassphraseChange = viewModel::setUseCustomPassphrase,
                                onPassphraseChange = viewModel::onEncryptPassphraseChange,
                                onEncryptClick = viewModel::encryptMessage,
                                onSelectFilter = viewModel::selectLanguageFilter,
                                onCopyCode = { lang, code ->
                                    copyToClipboard(context, "CipherLoom ${lang.id}", code)
                                    val langName = context.getString(lang.nameRes)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.copied_snackbar, langName)
                                        )
                                    }
                                },
                                onShareCode = { lang, code ->
                                    shareEncryptedText(context, lang, code)
                                },
                                onTestInDecrypt = viewModel::sendCodeToDecrypt,
                                onTestInWeb = viewModel::sendCodeToWebPortal
                            )
                        }

                        CipherTab.DECRYPT -> {
                            DecryptScreen(
                                uiState = uiState,
                                onBack = { viewModel.selectTab(CipherTab.ENCRYPT) },
                                onDecryptInputChange = viewModel::onDecryptInputChange,
                                onClearDecryptInput = viewModel::clearDecryptInput,
                                onDecryptPassphraseChange = viewModel::onDecryptPassphraseChange,
                                onDecryptClick = viewModel::decryptMessage,
                                onCopyPlaintext = { plain ->
                                    copyToClipboard(context, "CipherLoom Message", plain)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.plaintext_copied_snackbar)
                                        )
                                    }
                                }
                            )
                        }

                        CipherTab.WEB_PORTAL -> {
                            WebPortalScreen(
                                uiState = uiState,
                                onBack = { viewModel.selectTab(CipherTab.ENCRYPT) },
                                onExportWebDecoder = {
                                    exportAndShareWebDecoderHtml(context)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.web_portal_exported_snackbar)
                                        )
                                    }
                                },
                                onLoadLatestCode = viewModel::loadLatestIntoWebPortal,
                                onPayloadConsumed = viewModel::markWebPayloadConsumed
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareEncryptedText(context: Context, language: CodeLanguage, code: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "CipherLoom (${context.getString(language.nameRes)})")
        putExtra(Intent.EXTRA_TEXT, code)
    }
    val chooser = Intent.createChooser(
        sendIntent,
        context.getString(R.string.share_chooser_title)
    )
    context.startActivity(chooser)
}

private fun exportAndShareWebDecoderHtml(context: Context) {
    val dir = File(context.cacheDir, "web_decoder").apply { mkdirs() }
    val htmlFile = File(dir, "cipherloom_decoder.html")
    htmlFile.writeText(WebDecoderHtmlGenerator.buildHtml(), Charsets.UTF_8)

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        htmlFile
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/html"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "CipherLoom Encrypted Web Decoder")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(shareIntent, context.getString(R.string.web_portal_share_chooser))
    )
}
