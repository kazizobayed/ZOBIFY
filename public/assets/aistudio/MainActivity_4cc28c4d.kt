package com.kazizobayed.zobify

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.pm.PackageManager
import android.database.Cursor
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import java.util.Locale

private data class Track(val id: Long, val title: String, val artist: String, val album: String, val duration: Long, val uri: Uri)

class MainActivity : Activity() {
    private val bg = Color.rgb(11, 11, 14)
    private val panel = Color.rgb(25, 25, 31)
    private val red = Color.rgb(225, 29, 63)
    private val white = Color.rgb(247, 247, 250)
    private val muted = Color.rgb(155, 155, 165)
    private val tracks = mutableListOf<Track>()
    private val favorites = mutableSetOf<Long>()
    private var player: MediaPlayer? = null
    private var currentIndex = -1
    private var currentTab = "Home"
    private var listContainer: LinearLayout? = null
    private var titleView: TextView? = null
    private var artistView: TextView? = null
    private var playButton: Button? = null
    private var statusView: TextView? = null
    private var searchText = ""
    private var shuffle = false
    private var repeat = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        favorites.addAll(getSharedPreferences("zobify", MODE_PRIVATE).getStringSet("favorites", emptySet())!!.mapNotNull { it.toLongOrNull() })
        render()
        requestMusicAccessAndScan()
    }

    private fun requestMusicAccessAndScan() {
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        if (Build.VERSION.SDK_INT < 23 || checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) scanMusic()
        else requestPermissions(arrayOf(permission), 410)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 410) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) scanMusic()
            else {
                statusView?.text = "Music access is off. Allow audio permission to scan songs."
                Toast.makeText(this, "Allow music access to scan your songs", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun scanMusic() {
        val collection = if (Build.VERSION.SDK_INT >= 29) MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL) else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.DURATION)
        val found = mutableListOf<Track>()
        var cursor: Cursor? = null
        try {
            cursor = contentResolver.query(collection, projection, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")
            cursor?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id)
                    found.add(Track(id, c.getString(titleCol) ?: "Unknown title", c.getString(artistCol) ?: "Unknown artist", c.getString(albumCol) ?: "", c.getLong(durationCol), uri))
                }
            }
            tracks.clear(); tracks.addAll(found)
            statusView?.text = "${tracks.size} songs found on this device"
            renderContent()
        } catch (e: Exception) {
            statusView?.text = "Could not scan music: ${e.localizedMessage ?: "unknown error"}"
        }
    }

    private fun render() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); setPadding(dp(16), dp(12), dp(16), dp(10)) }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = TextView(this).apply { text = "Z"; textSize = 25f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(white); setBackgroundColor(red); layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)); background = rounded(red, 14) }
        val brandBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(11), 0, 0, 0) }
        brandBox.addView(label("ZOBIFY", 22f, white, true)); brandBox.addView(label("YOUR MUSIC. YOUR RULES.", 9f, muted, true))
        header.addView(logo); header.addView(brandBox, LinearLayout.LayoutParams(0, -2, 1f))
        val scan = button("↻", red) { requestMusicAccessAndScan() }; header.addView(scan)
        root.addView(header)
        root.addView(label("Your Music", 29f, white, true).apply { setPadding(0, dp(20), 0, dp(3)) })
        root.addView(label("Your personal music space. Stored and played on this device.", 12f, muted, false))
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(14), 0, dp(12)) }
        listOf("Home", "My Songs", "Favorites", "Playlists", "Sound Lab").forEach { name ->
            val b = button(name, if (currentTab == name) red else panel) { currentTab = name; renderContent() }
            b.textSize = 11f; b.setPadding(dp(10), dp(10), dp(10), dp(10)); val lp = LinearLayout.LayoutParams(-2, dp(42)); lp.marginEnd = dp(6); tabs.addView(b, lp)
        }
        root.addView(tabs)
        val scroll = ScrollView(this).apply { isFillViewport = true }
        listContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(listContainer)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val mini = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(10), dp(9), dp(8), dp(9)); background = rounded(panel, 16) }
        val meta = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleView = label("Nothing playing", 13f, white, true); artistView = label("Choose a song from your library", 10f, muted, false)
        meta.addView(titleView); meta.addView(artistView)
        mini.addView(meta, LinearLayout.LayoutParams(0, -2, 1f))
        playButton = button("▶", red) { togglePlayback() }; mini.addView(playButton)
        root.addView(mini)
        setContentView(root)
        renderContent()
    }

    private fun renderContent() {
        val box = listContainer ?: return
        box.removeAllViews()
        when (currentTab) {
            "Home" -> {
                val card = card()
                card.addView(label("WELCOME TO ZOBIFY", 15f, white, true))
                card.addView(label("${tracks.size} LOCAL SONGS", 13f, muted, true).apply { setPadding(0, dp(12), 0, dp(8)) })
                statusView = label("Scanning your device…", 12f, muted, false); card.addView(statusView)
                card.addView(button("SCAN AGAIN", red) { requestMusicAccessAndScan() }.apply { setPadding(dp(14), dp(10), dp(14), dp(10)) })
                box.addView(card)
                addNowPlaying(box)
                addTrackRows(box, tracks.take(8))
            }
            "My Songs" -> {
                val card = card(); card.addView(label("MY SONGS · ${tracks.size}", 16f, white, true))
                val search = EditText(this).apply { hint = "Search songs or artists…"; setHintTextColor(muted); setTextColor(white); textSize = 14f; setSingleLine(true); setPadding(dp(12), dp(9), dp(12), dp(9)); background = rounded(Color.rgb(16,16,20), 12); setText(searchText) }
                search.addTextChangedListener(object : TextWatcher { override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {} ; override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { searchText = s?.toString() ?: ""; renderSongRowsOnly() }; override fun afterTextChanged(s: Editable?) {} })
                card.addView(search); box.addView(card); addTrackRows(box, filteredTracks())
            }
            "Favorites" -> { box.addView(card().apply { addView(label("YOUR FAVORITES", 16f, white, true)) }); addTrackRows(box, tracks.filter { favorites.contains(it.id) }) }
            "Playlists" -> box.addView(card().apply { addView(label("PLAYLISTS", 17f, white, true)); addView(label("Playlist creation is coming in the next update.", 12f, muted, false)) })
            else -> box.addView(card().apply { addView(label("SOUND LAB", 17f, white, true)); addView(label("Audio effects and equalizer controls will be added in a later update.", 12f, muted, false)) })
        }
    }

    private fun renderSongRowsOnly() {
        if (currentTab != "My Songs") return
        val box = listContainer ?: return
        // Re-render the current page; the search text is retained.
        renderContent()
    }

    private fun filteredTracks(): List<Track> = tracks.filter { it.title.contains(searchText, true) || it.artist.contains(searchText, true) }

    private fun addNowPlaying(parent: LinearLayout) {
        val c = card(); c.addView(label("NOW PLAYING", 14f, white, true))
        c.addView(label(titleView?.text?.toString() ?: "Nothing playing", 18f, white, true).apply { setPadding(0, dp(12), 0, dp(3)) })
        c.addView(label(artistView?.text?.toString() ?: "Choose a song", 11f, muted, false))
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        controls.addView(button("⤨", panel) { shuffle = !shuffle; Toast.makeText(this@MainActivity, if (shuffle) "Shuffle on" else "Shuffle off", Toast.LENGTH_SHORT).show() })
        controls.addView(button("⏮", panel) { playPrevious() })
        controls.addView(button("▶ / ❚❚", red) { togglePlayback() })
        controls.addView(button("⏭", panel) { playNext() })
        controls.addView(button("↻", panel) { repeat = !repeat; Toast.makeText(this@MainActivity, if (repeat) "Repeat on" else "Repeat off", Toast.LENGTH_SHORT).show() })
        c.addView(controls); parent.addView(c)
    }

    private fun addTrackRows(parent: LinearLayout, items: List<Track>) {
        if (items.isEmpty()) {
            parent.addView(card().apply { addView(label(if (tracks.isEmpty()) "No music found" else "No matching songs", 15f, white, true)); addView(label(if (tracks.isEmpty()) "Allow audio access, then tap Scan Again." else "Try another search.", 12f, muted, false)) })
            return
        }
        items.forEach { track ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(9), dp(10), dp(7), dp(10)); background = rounded(panel, 13); setOnClickListener { playTrack(track) } }
            val cover = TextView(this).apply { text = "♫"; textSize = 22f; gravity = Gravity.CENTER; setTextColor(Color.rgb(255,73,103)); background = rounded(Color.rgb(55,16,31), 10); layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)) }
            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, dp(5), 0) }
            info.addView(label(track.title, 13f, white, true)); info.addView(label(track.artist, 10f, muted, false))
            row.addView(cover); row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            val fav = button(if (favorites.contains(track.id)) "♥" else "♡", panel) { toggleFavorite(track) }; row.addView(fav)
            val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(5); parent.addView(row, lp)
        }
    }

    private fun playTrack(track: Track) {
        try {
            player?.release(); player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                setDataSource(this@MainActivity, track.uri)
                setOnCompletionListener { if (repeat) playTrack(track) else playNext() }
                prepare(); start()
            }
            currentIndex = tracks.indexOfFirst { it.id == track.id }
            titleView?.text = track.title; artistView?.text = track.artist; playButton?.text = "❚❚"
            Toast.makeText(this, "Playing ${track.title}", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { Toast.makeText(this, "Cannot play this file: ${e.localizedMessage}", Toast.LENGTH_LONG).show() }
    }

    private fun togglePlayback() {
        val p = player
        if (p == null) { if (tracks.isNotEmpty()) playTrack(tracks.first()) else Toast.makeText(this, "No songs found yet", Toast.LENGTH_SHORT).show(); return }
        if (p.isPlaying) { p.pause(); playButton?.text = "▶" } else { p.start(); playButton?.text = "❚❚" }
    }
    private fun playNext() { if (tracks.isEmpty()) return; val index = if (shuffle) tracks.indices.random() else (currentIndex + 1).mod(tracks.size); playTrack(tracks[index]) }
    private fun playPrevious() { if (tracks.isEmpty()) return; val index = if (currentIndex <= 0) tracks.lastIndex else currentIndex - 1; playTrack(tracks[index]) }
    private fun toggleFavorite(track: Track) { if (!favorites.add(track.id)) favorites.remove(track.id); getSharedPreferences("zobify", MODE_PRIVATE).edit().putStringSet("favorites", favorites.map { it.toString() }.toSet()).apply(); renderContent() }

    private fun card(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(15), dp(14), dp(15), dp(14)); background = rounded(panel, 19); val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(12); layoutParams = lp }
    private fun label(text: String, size: Float, color: Int, bold: Boolean): TextView = TextView(this).apply { this.text = text; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD }
    private fun button(text: String, color: Int, action: () -> Unit): Button = Button(this).apply { this.text = text; textSize = 12f; setTextColor(white); isAllCaps = false; background = rounded(color, 12); setOnClickListener { action() } }
    private fun rounded(color: Int, radius: Int): android.graphics.drawable.GradientDrawable = android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() { player?.release(); player = null; super.onDestroy() }
}
