package com.example.miplayerv13.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.miplayerv13.R
import com.example.miplayerv13.database.TrackEntity
import com.example.miplayerv13.streaming.IzemYouTubeMusicEngine
import com.example.miplayerv13.streaming.YtBrowseCard
import com.example.miplayerv13.streaming.YtBrowseKind
import com.example.miplayerv13.streaming.YtSearchFilter
import com.example.miplayerv13.streaming.YtSearchResults
import com.example.miplayerv13.streaming.YtShelf
import com.example.miplayerv13.ui.liquidglass.ContinuousSquircle
import com.example.miplayerv13.ui.theme.IzemTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.util.Locale

private const val STREAMING_PREFS_NAME = "izem_streaming_prefs"
private const val KEY_RECENT_SEARCHES = "recent_searches"
private const val MAX_RECENT_SEARCHES = 8
private const val SEARCH_DEBOUNCE_MS = 450L

private fun loadRecentSearches(context: Context): List<String> {
    val raw = context.getSharedPreferences(STREAMING_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_RECENT_SEARCHES, null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty() && !contains(item)) add(item)
            }
        }.take(MAX_RECENT_SEARCHES)
    }.getOrDefault(emptyList())
}

private fun saveRecentSearches(context: Context, items: List<String>) {
    val arr = JSONArray()
    items.take(MAX_RECENT_SEARCHES).forEach { arr.put(it) }
    context.getSharedPreferences(STREAMING_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_RECENT_SEARCHES, arr.toString())
        .apply()
}

/**
 * IZEM Streaming Player — YouTube Music Explore, Search & Radio Playback.
 * Uses clean square covers (`RoundedCornerShape(6.dp)`, zero overlays/badges).
 */
@Composable
fun IzemStreamingScreen(
    currentTrackUri: String?,
    activeAccent: Color,
    sfProFont: FontFamily,
    onPlayStreamTrack: (TrackEntity, List<TrackEntity>?) -> Unit,
    onPlayNext: (TrackEntity) -> Unit = {},
    onAddToQueue: (TrackEntity) -> Unit = {},
    onStartRadio: (TrackEntity) -> Unit = { onPlayStreamTrack(it, null) },
    playbackErrorMessage: String? = null,
    onDismissPlaybackError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = IzemTheme.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(YtSearchFilter.ALL) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isShowingCachedExplore by remember { mutableStateOf(false) }
    var lastSearchedKey by remember { mutableStateOf<String?>(null) }
    var recentSearches by remember { mutableStateOf(loadRecentSearches(context)) }

    var shelves by remember { mutableStateOf<List<YtShelf>>(emptyList()) }
    var searchResults by remember { mutableStateOf<YtSearchResults?>(null) }

    var openedCard by remember { mutableStateOf<YtBrowseCard?>(null) }
    var openedTracks by remember { mutableStateOf<List<TrackEntity>>(emptyList()) }

    fun recordRecentSearch(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) return
        val updated = (listOf(clean) + recentSearches.filterNot { it.equals(clean, ignoreCase = true) })
            .take(MAX_RECENT_SEARCHES)
        recentSearches = updated
        saveRecentSearches(context, updated)
    }

    fun loadExplore() {
        scope.launch {
            isLoading = true
            errorMsg = null
            isShowingCachedExplore = false
            val loaded = IzemYouTubeMusicEngine.fetchExploreShelves()
            if (loaded.isNotEmpty()) {
                shelves = loaded
                isShowingCachedExplore = false
            } else {
                val cached = IzemYouTubeMusicEngine.lastExploreShelves
                if (cached.isNotEmpty()) {
                    shelves = cached
                    isShowingCachedExplore = true
                } else {
                    shelves = emptyList()
                    errorMsg = context.getString(R.string.streaming_no_connection)
                }
            }
            isLoading = false
        }
    }

    fun runSearch(
        targetFilter: YtSearchFilter = activeFilter,
        queryOverride: String = query,
        explicitSubmit: Boolean = false
    ) {
        val q = queryOverride.trim()
        if (q.isEmpty()) {
            searchResults = null
            lastSearchedKey = null
            return
        }
        val key = "$q|$targetFilter"
        if (!explicitSubmit && lastSearchedKey == key) return
        lastSearchedKey = key
        scope.launch {
            isLoading = true
            errorMsg = null
            openedCard = null
            val res = IzemYouTubeMusicEngine.searchMusic(q, targetFilter)
            searchResults = res
            val hasResults = res.songs.isNotEmpty() || res.albums.isNotEmpty() ||
                res.artists.isNotEmpty() || res.playlists.isNotEmpty()
            if (hasResults || explicitSubmit) {
                recordRecentSearch(q)
            }
            if (!hasResults) {
                errorMsg = context.getString(R.string.streaming_no_results, q)
            }
            isLoading = false
        }
    }

    fun openBrowse(card: YtBrowseCard) {
        openedCard = card
        openedTracks = emptyList()
        scope.launch {
            isLoading = true
            errorMsg = null
            val tracks = IzemYouTubeMusicEngine.fetchBrowseTracks(card.browseId)
            openedTracks = tracks
            if (tracks.isEmpty()) {
                errorMsg = context.getString(R.string.streaming_no_tracks, card.title)
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        if (shelves.isEmpty()) loadExplore()
    }

    LaunchedEffect(query, activeFilter) {
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            delay(SEARCH_DEBOUNCE_MS)
            if (openedCard == null) {
                runSearch(activeFilter, trimmed, explicitSubmit = false)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (openedCard != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(0.75.dp, colors.divider, CircleShape)
                        .clickable {
                            openedCard = null
                            openedTracks = emptyList()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.nav_back),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = openedCard?.title ?: stringResource(R.string.streaming_title),
                    color = colors.textPrimary,
                    fontFamily = sfProFont,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = openedCard?.subtitle?.ifBlank { stringResource(R.string.streaming_subtitle) }
                        ?: stringResource(R.string.streaming_subtitle),
                    color = colors.textSecondary,
                    fontFamily = sfProFont,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Liquid Glass Search Bar
        if (openedCard == null) {
            val glassShape = ContinuousSquircle(20.dp)
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isBlank()) {
                        searchResults = null
                        errorMsg = null
                        lastSearchedKey = null
                    }
                },
                placeholder = {
                    Text(
                        stringResource(R.string.streaming_search_placeholder),
                        color = colors.textMuted,
                        fontSize = 13.5.sp
                    )
                },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.nav_search),
                        tint = colors.accentText,
                        modifier = Modifier.size(23.dp)
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                query = ""
                                searchResults = null
                                errorMsg = null
                                lastSearchedKey = null
                            }) {
                                Icon(Icons.Rounded.Clear, stringResource(R.string.action_clear), tint = colors.textSecondary)
                            }
                        }
                        IconButton(onClick = { runSearch(explicitSubmit = true) }) {
                            Icon(Icons.Rounded.ArrowForward, stringResource(R.string.nav_search), tint = colors.accentText)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runSearch(explicitSubmit = true) }),
                shape = glassShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    focusedContainerColor = colors.surface.copy(alpha = 0.88f),
                    unfocusedContainerColor = colors.surface.copy(alpha = 0.72f),
                    focusedBorderColor = Color.White.copy(alpha = if (colors.isDark) 0.42f else 0.80f),
                    unfocusedBorderColor = Color.White.copy(alpha = if (colors.isDark) 0.22f else 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, glassShape, spotColor = Color.Black.copy(alpha = 0.16f))
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Filter chips
            val filterLabels = listOf(
                YtSearchFilter.ALL to stringResource(R.string.streaming_filter_all),
                YtSearchFilter.SONGS to stringResource(R.string.streaming_filter_songs),
                YtSearchFilter.ALBUMS to stringResource(R.string.streaming_filter_albums),
                YtSearchFilter.ARTISTS to stringResource(R.string.streaming_filter_artists),
                YtSearchFilter.PLAYLISTS to stringResource(R.string.streaming_filter_playlists)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filterLabels) { (f, label) ->
                    val selected = activeFilter == f
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) colors.textPrimary else colors.surface)
                            .border(0.75.dp, if (selected) colors.textPrimary else colors.divider, CircleShape)
                            .clickable {
                                activeFilter = f
                                if (query.isNotBlank()) runSearch(f, explicitSubmit = true)
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) colors.surface else colors.textPrimary,
                            fontFamily = sfProFont,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
            if (query.isBlank() && recentSearches.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.streaming_recent_searches),
                        color = colors.textSecondary,
                        fontFamily = sfProFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.streaming_clear_history),
                        color = colors.accentText,
                        fontFamily = sfProFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                recentSearches = emptyList()
                                saveRecentSearches(context, emptyList())
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recentSearches, key = { "recent_$it" }) { recent ->
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surface.copy(alpha = 0.8f))
                                .border(0.75.dp, colors.divider, CircleShape)
                                .clickable {
                                    query = recent
                                    runSearch(activeFilter, recent, explicitSubmit = true)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = recent,
                                color = colors.textPrimary,
                                fontFamily = sfProFont,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (isShowingCachedExplore && openedCard == null && searchResults == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(ContinuousSquircle(12.dp))
                    .background(colors.surface.copy(alpha = 0.85f))
                    .border(0.75.dp, colors.divider, ContinuousSquircle(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.streaming_cached_explore),
                    color = colors.textSecondary,
                    fontFamily = sfProFont,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.streaming_retry),
                    color = colors.accentText,
                    fontFamily = sfProFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { loadExplore() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        if (!playbackErrorMessage.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(ContinuousSquircle(14.dp))
                    .background(Color(0xFF4A1F1F).copy(alpha = 0.90f))
                    .border(0.75.dp, Color(0xFFE57373).copy(alpha = 0.55f), ContinuousSquircle(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = Color(0xFFFFB4AB),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = playbackErrorMessage,
                    color = Color(0xFFFFDAD6),
                    fontFamily = sfProFont,
                    fontSize = 12.5.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismissPlaybackError,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = Color(0xFFFFDAD6),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = activeAccent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
            }
        }

        if (errorMsg != null && !isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(errorMsg.orEmpty(), color = colors.textSecondary, fontFamily = sfProFont, fontSize = 13.5.sp)
                Button(
                    onClick = {
                        when {
                            openedCard != null -> openBrowse(openedCard!!)
                            query.isNotBlank() -> runSearch(explicitSubmit = true)
                            else -> loadExplore()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = activeAccent)
                ) {
                    Text(stringResource(R.string.streaming_retry), color = Color(0xFF1A120C), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Content area
        if (openedCard != null) {
            val card = openedCard!!
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "browse_hero") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.surfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!card.artworkUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = card.artworkUrl,
                                    contentDescription = card.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.Album, null, tint = colors.oakGrain, modifier = Modifier.size(36.dp))
                            }
                        }
                        if (openedTracks.isNotEmpty()) {
                            Button(
                                onClick = { onPlayStreamTrack(openedTracks.first(), openedTracks) },
                                colors = ButtonDefaults.buttonColors(containerColor = activeAccent)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF1A120C))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.streaming_play_all), color = Color(0xFF1A120C), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                itemsIndexed(openedTracks, key = { idx, t -> "yt_b_${idx}_${t.uri}" }) { _, track ->
                    StreamingTrackRow(
                        track = track,
                        isActive = track.uri == currentTrackUri,
                        activeAccent = activeAccent,
                        sfProFont = sfProFont,
                        onClick = { onPlayStreamTrack(track, openedTracks) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onStartRadio = { onStartRadio(track) }
                    )
                }
            }
        } else if (searchResults != null) {
            val res = searchResults!!
            val songsLabel = stringResource(R.string.streaming_filter_songs)
            val albumsLabel = stringResource(R.string.streaming_filter_albums)
            val artistsLabel = stringResource(R.string.streaming_filter_artists)
            val playlistsLabel = stringResource(R.string.streaming_filter_playlists)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (res.songs.isNotEmpty()) {
                    item {
                        Text(songsLabel, color = colors.textSecondary, fontFamily = sfProFont, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                    itemsIndexed(res.songs, key = { idx, t -> "yt_s_${idx}_${t.uri}" }) { _, track ->
                        StreamingTrackRow(
                            track = track,
                            isActive = track.uri == currentTrackUri,
                            activeAccent = activeAccent,
                            sfProFont = sfProFont,
                            onClick = { onPlayStreamTrack(track, null) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onStartRadio = { onStartRadio(track) }
                        )
                    }
                }
                if (res.albums.isNotEmpty()) {
                    item { StreamingCardCarousel(albumsLabel, res.albums, sfProFont, ::openBrowse) }
                }
                if (res.artists.isNotEmpty()) {
                    item { StreamingCardCarousel(artistsLabel, res.artists, sfProFont, ::openBrowse) }
                }
                if (res.playlists.isNotEmpty()) {
                    item { StreamingCardCarousel(playlistsLabel, res.playlists, sfProFont, ::openBrowse) }
                }
            }
        } else {
            // Explore shelves
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                itemsIndexed(shelves, key = { idx, s -> "shelf_${idx}_${s.title}" }) { _, shelf ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = shelf.title,
                            color = colors.textPrimary,
                            fontFamily = sfProFont,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (shelf.cards.isNotEmpty()) {
                            StreamingCardCarousel("", shelf.cards, sfProFont, ::openBrowse)
                        }
                        if (shelf.songs.isNotEmpty()) {
                            shelf.songs.take(6).forEach { track ->
                                StreamingTrackRow(
                                    track = track,
                                    isActive = track.uri == currentTrackUri,
                                    activeAccent = activeAccent,
                                    sfProFont = sfProFont,
                                    onClick = { onPlayStreamTrack(track, null) },
                                    onPlayNext = { onPlayNext(track) },
                                    onAddToQueue = { onAddToQueue(track) },
                                    onStartRadio = { onStartRadio(track) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingCardCarousel(
    title: String,
    cards: List<YtBrowseCard>,
    sfProFont: FontFamily,
    onCardClick: (YtBrowseCard) -> Unit
) {
    val colors = IzemTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title.isNotBlank()) {
            Text(title, color = colors.textSecondary, fontFamily = sfProFont, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(cards, key = { it.browseId }) { card ->
                val isArtist = card.kind == YtBrowseKind.ARTIST
                Column(
                    modifier = Modifier
                        .width(128.dp)
                        .clickable { onCardClick(card) },
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(128.dp)
                            .clip(if (isArtist) CircleShape else RoundedCornerShape(6.dp))
                            .background(colors.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!card.artworkUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = card.artworkUrl,
                                contentDescription = card.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = if (isArtist) Icons.Rounded.Person else Icons.Rounded.Album,
                                contentDescription = null,
                                tint = colors.oakGrain,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = card.title,
                        color = colors.textPrimary,
                        fontFamily = sfProFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (card.subtitle.isNotBlank()) {
                        Text(
                            text = card.subtitle,
                            color = colors.textSecondary,
                            fontFamily = sfProFont,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingTrackRow(
    track: TrackEntity,
    isActive: Boolean,
    activeAccent: Color,
    sfProFont: FontFamily,
    onClick: () -> Unit,
    onPlayNext: () -> Unit = {},
    onAddToQueue: () -> Unit = {},
    onStartRadio: () -> Unit = {}
) {
    val colors = IzemTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    val durText = remember(track.durationMs) {
        if (track.durationMs <= 0L) "" else {
            val s = track.durationMs / 1000L
            String.format(Locale.US, "%d:%02d", s / 60L, s % 60L)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ContinuousSquircle(12.dp))
            .background(if (isActive) activeAccent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            if (!track.albumArtPath.isNullOrBlank()) {
                AsyncImage(
                    model = track.albumArtPath,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.MusicNote, null, tint = colors.oakGrain, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isActive) activeAccent else colors.textPrimary,
                fontFamily = sfProFont,
                fontSize = 14.5.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                color = colors.textSecondary,
                fontFamily = sfProFont,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (durText.isNotEmpty()) {
            Text(
                text = durText,
                color = colors.textMuted,
                fontFamily = sfProFont,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.nav_more),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.streaming_action_play_next), fontFamily = sfProFont) },
                    leadingIcon = { Icon(Icons.Rounded.QueuePlayNext, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onPlayNext()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.streaming_action_add_queue), fontFamily = sfProFont) },
                    leadingIcon = { Icon(Icons.Rounded.AddToQueue, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onAddToQueue()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.streaming_action_start_radio), fontFamily = sfProFont) },
                    leadingIcon = { Icon(Icons.Rounded.Radio, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onStartRadio()
                    }
                )
            }
        }
    }
}
