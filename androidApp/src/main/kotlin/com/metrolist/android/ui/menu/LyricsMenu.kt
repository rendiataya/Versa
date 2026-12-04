/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.ui.menu

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.rememberSliderState
import com.metrolist.shared.ui.components.VersaSlider
import com.metrolist.shared.ui.menu.VersaMenuCircleActions
import com.metrolist.shared.ui.menu.VersaMenuSection
import com.metrolist.shared.ui.vt
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.metrolist.android.ui.component.AdaptiveModalBottomSheet
import com.metrolist.android.ui.component.Material3MenuGroup
import com.metrolist.android.ui.component.Material3MenuItemData
import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.ai_translation_for_track
import com.metrolist.shared.generated.resources.ai_translation_new_desc
import com.metrolist.shared.generated.resources.ai_translation_new_title
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.copied
import com.metrolist.shared.generated.resources.copy
import com.metrolist.shared.generated.resources.edit
import com.metrolist.shared.generated.resources.edit_lyrics
import com.metrolist.shared.generated.resources.lyrics_offset
import com.metrolist.shared.generated.resources.lyrics_romanization_show_original
import com.metrolist.shared.generated.resources.lyrics_romanize_title
import com.metrolist.shared.generated.resources.lyrics_show_translations
import com.metrolist.shared.generated.resources.no_lyrics_provider_results
import com.metrolist.shared.generated.resources.refetch
import com.metrolist.shared.generated.resources.save
import com.metrolist.shared.generated.resources.sources
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.LyricsProviderResult
import com.metrolist.shared.repository.LyricsProviderSearch
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.AlertDialog
import com.metrolist.shared.ui.components.ExpressiveSwitch
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.PlayerMenuPrimaryActions
import com.metrolist.shared.ui.components.PopupVisibility
import com.metrolist.shared.ui.components.lyrics.LyricsEditorScreen
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.ExpressiveMediaMenuHeader
import com.metrolist.shared.ui.menu.LyricsProviderDialog
import com.metrolist.shared.ui.menu.LyricsSearchDialog
import com.metrolist.shared.ui.theme.ComponentShapes
import com.metrolist.shared.ui.utils.setText
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsMenu(
    songId: String,
    lyrics: List<LyricsEntry>,
    rawLyrics: String? = null,
    songTitle: String,
    artistName: String,
    searchTitle: String = songTitle,
    searchArtist: String = artistName,
    artworkUrl: String? = null,
    lyricsOffsetMs: Int = 0,
    manualAiTranslationEnabled: Boolean = false,
    providerSearch: LyricsProviderSearch? = null,
    onDismiss: () -> Unit,
    onRefetchLyrics: ((title: String?, artist: String?) -> Unit)? = null,
    onLoadProviderResults: ((title: String?, artist: String?) -> Unit)? = null,
    onSelectProviderResult: ((LyricsProviderResult) -> Unit)? = null,
    onShowLyricsOffset: (() -> Unit)? = null,
    onManualAiTranslationChange: (Boolean) -> Unit = {},
    onLyricsChanged: (() -> Unit)? = null,
    onNewAiTranslation: () -> Unit = {},
    onLyricsOffsetChange: ((Int) -> Unit)? = null,
    onRefreshExtras: () -> Unit = {},
) {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(Res.string.copied)
    var showSearchDialog by rememberSaveable { mutableStateOf(false) }
    var editorSong by remember { mutableStateOf(songId to songTitle) }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var editText by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(text = rawLyrics.orEmpty())) }
    var showProviderDialog by rememberSaveable { mutableStateOf(false) }

    PopupVisibility(visible = showSearchDialog) {
        LyricsSearchDialog(
            initialTitle = searchTitle,
            initialArtist = searchArtist,
            onDismiss = { showSearchDialog = false },
            onSearch = { title, artist ->
                onLoadProviderResults?.invoke(title, artist)
                showSearchDialog = false
                showProviderDialog = true
            },
        )
    }

    val romanizeAsMain = Settings.shared.isLyricsRomanizationActive && Settings.shared.lyricsRomanizeAsMain
    val toggleChecked =
        if (romanizeAsMain) {
            Settings.shared.lyricsShowOriginalLyrics
        } else {
            Settings.shared.lyricsRomanizationEnabled
        }
    var manualAiTranslationChecked by remember(manualAiTranslationEnabled) { mutableStateOf(manualAiTranslationEnabled) }

    PopupVisibility(visible = showEditDialog) {
        LyricsEditorScreen(
            songId = editorSong.first,
            songTitle = editorSong.second,
            rawLyrics = editText.text,
            onChanged = { onLyricsChanged?.invoke() },
            onDismiss = {
                showEditDialog = false
                onDismiss()
            },
        )
    }

    PopupVisibility(visible = showProviderDialog) {
        LyricsProviderDialog(
            search = providerSearch,
            noResultsText = stringResource(Res.string.no_lyrics_provider_results),
            onDismiss = { showProviderDialog = false },
            onSelect = { result ->
                onSelectProviderResult?.invoke(result)
                showProviderDialog = false
                onDismiss()
            },
        )
    }

    // ---- Versa design A: "Lyrics. your way." ----------------------------------------------
    var showTranslation by remember { mutableStateOf(Settings.shared.lyricsShowTranslations) }
    var romanize by remember { mutableStateOf(toggleChecked) }
    var vocalSync by remember { mutableStateOf(Settings.shared.versaVocalSync) }
    var offset by remember(lyricsOffsetMs) { mutableStateOf(lyricsOffsetMs.toFloat()) }

    AdaptiveModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ComponentShapes.BottomSheetShape,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding =
                PaddingValues(
                    bottom = 12.dp + WindowInsets.systemBars.asPaddingValues().calculateBottomPadding(),
                ),
        ) {
            item {
                Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 10.dp)) {
                    Text(
                        buildAnnotatedString {
                            append(vt("Lyrics. ", "Lirik. "))
                            withStyle(SpanStyle(color = Color(0xFFC9B8FF), fontStyle = FontStyle.Italic)) {
                                append(vt("your way.", "gayamu."))
                            }
                        },
                        color = Color(0xFFF4F3EE),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "$songTitle · $artistName",
                        color = Color(0xFFF4F3EE).copy(alpha = 0.55f),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            item {
                VersaMenuCircleActions(
                    listOfNotNull(
                        PlayerMenuAction(
                            icon = MetrolistIcons.Outlined.Share,
                            title = vt("Share", "Bagikan"),
                            enabled = lyrics.any { it.text.isNotBlank() },
                            onClick = {
                                com.metrolist.shared.state.VersaLyricShare.picking.value = true
                                onDismiss()
                            },
                        ),
                        onLoadProviderResults?.let {
                            PlayerMenuAction(
                                icon = MetrolistIcons.Outlined.Search,
                                title = stringResource(Res.string.sources),
                                onClick = { showSearchDialog = true },
                            )
                        },
                        onRefetchLyrics?.let { refetch ->
                            PlayerMenuAction(
                                icon = MetrolistIcons.Outlined.Replay,
                                title = stringResource(Res.string.refetch),
                                onClick = {
                                    refetch(searchTitle, searchArtist)
                                    onDismiss()
                                },
                            )
                        },
                        onLyricsChanged?.takeIf { false }?.let {
                            PlayerMenuAction(
                                icon = MetrolistIcons.Outlined.Edit,
                                title = stringResource(Res.string.edit),
                                onClick = {
                                    editText = TextFieldValue(LyricsUtils.lyricsForEditing(rawLyrics, lyrics))
                                    editorSong = songId to songTitle
                                    showEditDialog = true
                                },
                            )
                        },
                        PlayerMenuAction(
                            icon = MetrolistIcons.Outlined.ContentCopy,
                            title = stringResource(Res.string.copy),
                            onClick = {
                                scope.launch {
                                    clipboard.setText(LyricsUtils.toPlainText(lyrics))
                                    Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                                }
                            },
                        ),
                    ),
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }

            item {
                VersaMenuSection(
                    caption = vt("Display", "Tampilan"),
                    actions =
                        listOfNotNull(
                            PlayerMenuAction(
                                icon = MetrolistIcons.Outlined.Translate,
                                title = vt("Show translation", "Tampilkan terjemahan"),
                                description = vt("Under each line", "Di bawah tiap baris"),
                                selected = showTranslation,
                                onClick = {
                                    showTranslation = !showTranslation
                                    Settings.shared.lyricsShowTranslations = showTranslation
                                    if (showTranslation) {
                                        // No translator set up yet: use the free Google Translate service.
                                        val provider = Settings.shared.lyricsAiProvider
                                        val keyless = provider == "Google Translate" || provider == "DeepL (keyless)"
                                        if (!Settings.shared.lyricsAiTranslationEnabled ||
                                            (!keyless && Settings.shared.lyricsAiApiKeyFor(provider).isBlank())
                                        ) {
                                            Settings.shared.lyricsAiProvider = "Google Translate"
                                            Settings.shared.lyricsAiTranslationEnabled = true
                                        }
                                        if (lyrics.none { !it.translatedText.isNullOrBlank() }) {
                                            manualAiTranslationChecked = true
                                            onManualAiTranslationChange(true)
                                        }
                                    }
                                },
                            ),
                            PlayerMenuAction(
                                icon = MetrolistIcons.Outlined.Language,
                                title =
                                    if (romanizeAsMain) {
                                        stringResource(Res.string.lyrics_romanization_show_original)
                                    } else {
                                        vt("Romanize", "Romanisasi")
                                    },
                                description = vt("Japanese, Korean, Chinese… in Latin letters", "Jepang, Korea, Mandarin… dalam huruf latin"),
                                selected = romanize,
                                onClick = {
                                    romanize = !romanize
                                    if (romanizeAsMain) {
                                        Settings.shared.lyricsShowOriginalLyrics = romanize
                                    } else {
                                        Settings.shared.lyricsRomanizationEnabled = romanize
                                    }
                                    if (romanize) onRefreshExtras()
                                },
                            ),
                            PlayerMenuAction(
                                icon = MetrolistIcons.Outlined.Replay,
                                title = vt("Translate again", "Terjemahkan ulang"),
                                description = vt("Fresh translation for this song", "Terjemahan baru untuk lagu ini"),
                                onClick = {
                                    if (!Settings.shared.lyricsAiTranslationEnabled) {
                                        Settings.shared.lyricsAiProvider = "Google Translate"
                                        Settings.shared.lyricsAiTranslationEnabled = true
                                    }
                                    showTranslation = true
                                    Settings.shared.lyricsShowTranslations = true
                                    onNewAiTranslation()
                                    onDismiss()
                                },
                            ),
                            onLyricsChanged?.let {
                                PlayerMenuAction(
                                    icon = MetrolistIcons.Outlined.Edit,
                                    title = stringResource(Res.string.edit),
                                    description = vt("Fix words or timing", "Perbaiki kata atau waktu"),
                                    onClick = {
                                        editText = TextFieldValue(LyricsUtils.lyricsForEditing(rawLyrics, lyrics))
                                        editorSong = songId to songTitle
                                        showEditDialog = true
                                    },
                                )
                            },
                        ),
                )
            }

            item {
                VersaMenuSection(
                    caption = vt("Timing", "Waktu"),
                    header =
                        onLyricsOffsetChange?.takeIf { lyrics.any { it.time > 0L } }?.let { change ->
                            {
                                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            stringResource(Res.string.lyrics_offset),
                                            color = Color(0xFFF4F3EE),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        val v = offset.toInt()
                                        Text(
                                            (if (v > 0) "+" else "") + "$v ms",
                                            color = Color(0xFFC9B8FF),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    val sliderState = rememberSliderState(value = (offset + 2000f) / 4000f)
                                    sliderState.value = (offset + 2000f) / 4000f
                                    VersaSlider(
                                        state = sliderState,
                                        onValueChange = { offset = ((it * 4000f - 2000f) / 50f).roundToInt() * 50f },
                                        onValueChangeFinished = { change(offset.toInt()) },
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                    )
                                }
                            }
                        },
                    actions =
                        listOf(
                            PlayerMenuAction(
                                icon = MetrolistIcons.Rounded.Mic,
                                title = vt("Vocal sync", "Sinkron vokal"),
                                description = vt("Experimental: follows the singer", "Eksperimen: ikut suara penyanyi"),
                                selected = vocalSync,
                                onClick = {
                                    vocalSync = !vocalSync
                                    Settings.shared.versaVocalSync = vocalSync
                                },
                            ),
                        ),
                )
            }
        }
    }
}
