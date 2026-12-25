package com.novusvision.atlas

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

class MainActivity : Activity() {
    private data class AppEntry(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable, val category: String)
    private val apps = mutableListOf<AppEntry>()
    private var selectedCategory = "All"
    private var query = ""
    private lateinit var grid: GridLayout
    private lateinit var clock: TextView
    private lateinit var battery: TextView
    private lateinit var searchInput: EditText
    private lateinit var appCount: TextView
    private lateinit var mainScroll: ScrollView
    private lateinit var categoryRow: LinearLayout
    private val bg = Color.rgb(5, 6, 10)
    private val panel = Color.rgb(21, 24, 34)
    private val panelSoft = Color.rgb(26, 29, 41)
    private val muted = Color.rgb(151, 158, 176)
    private val accent = Color.rgb(139, 119, 255)
    private val white = Color.rgb(245, 246, 251)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        loadApps()
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::clock.isInitialized) updateStatus()
    }

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val results: List<ResolveInfo> = packageManager.queryIntentActivities(intent, 0)
        apps.clear()
        results.mapNotNull { info ->
            val name = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == packageName || name.isBlank()) return@mapNotNull null
            val category = when {
                listOf("roblox", "minecraft", "pubg", "free fire", "call of duty", "clash", "asphalt", "game").any { name.contains(it, true) } -> "Games"
                listOf("youtube", "music", "spotify", "video", "gallery", "photos", "camera", "netflix").any { name.contains(it, true) } -> "Media"
                listOf("instagram", "facebook", "whatsapp", "telegram", "discord", "messenger", "tiktok", "snapchat").any { name.contains(it, true) } -> "Social"
                else -> "Tools"
            }
            AppEntry(name, pkg, info.loadIcon(packageManager), category)
        }.distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
            .forEach { apps.add(it) }
    }

    private fun rounded(color: Int, radius: Float, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun label(value: String, size: Float, color: Int = white, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun action(value: String, description: String, id: Int, onClick: () -> Unit): TextView =
        label(value, 12f, white, true).apply {
            this.id = id
            contentDescription = description
            gravity = Gravity.CENTER
            background = rounded(panelSoft, dp(14).toFloat())
            setPadding(dp(10), 0, dp(10), 0)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(16), dp(5), dp(16), dp(4))
        }

        val status = LinearLayout(this).apply {
            id = R.id.quick_controls_button
            contentDescription = "quick_controls"
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(19, 21, 29), dp(18).toFloat())
            isClickable = true
            isFocusable = true
            setOnClickListener { showQuickControls() }
        }
        clock = label("--:--", 12f, white, true)
        battery = label("--%", 12f, white, true)
        status.addView(label("●", 8f, Color.rgb(112, 218, 164)), LinearLayout.LayoutParams(dp(12), dp(30)))
        status.addView(clock, LinearLayout.LayoutParams(0, dp(30), 1f))
        status.addView(label("⌁", 14f, muted), LinearLayout.LayoutParams(dp(22), dp(30)))
        status.addView(battery, LinearLayout.LayoutParams(-2, dp(30)))
        root.addView(status, LinearLayout.LayoutParams(-1, dp(32)))

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(7))
        }
        val logo = label("N", 19f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = rounded(accent, dp(13).toFloat())
        }
        brandRow.addView(logo, LinearLayout.LayoutParams(dp(38), dp(38)))
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        brandText.addView(label("Novus Vision", 17f, white, true))
        brandText.addView(label("ATLAS 3S  ·  v71", 9f, muted, true))
        brandRow.addView(brandText, LinearLayout.LayoutParams(0, dp(42), 1f))
        brandRow.addView(action("⋮", "more_options", R.id.more_button) {
            showMoreMenu(brandRow.getChildAt(brandRow.childCount - 1))
        }, LinearLayout.LayoutParams(dp(42), dp(40)))
        root.addView(brandRow)

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val searchAction = action("⌕", "search_button", R.id.search_button) {
            searchInput.requestFocus()
            val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.showSoftInput(searchInput, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
        }
        val libraryAction = action("▦  Library", "library_button", R.id.library_button) { openLibrary() }
        val storeAction = action("▣  Store", "store_button", R.id.store_button) { openStore() }
        val filterAction = action("≡", "filter_button", R.id.filter_button) {
            showFilterMenu(toolbar.getChildAt(3))
        }
        listOf(searchAction, libraryAction, storeAction, filterAction).forEachIndexed { index, view ->
            val params = LinearLayout.LayoutParams(0, dp(42), if (index == 1 || index == 2) 1.35f else 0.8f)
            if (index > 0) params.setMargins(dp(6), 0, 0, 0)
            toolbar.addView(view, params)
        }
        root.addView(toolbar)

        mainScroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            setPadding(0, dp(8), 0, dp(8))
        }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        searchInput = EditText(this).apply {
            id = R.id.search_input
            contentDescription = "search_input"
            hint = "Search your apps"
            setHintTextColor(muted)
            setTextColor(white)
            textSize = 14f
            setSingleLine(true)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            background = rounded(panel, dp(16).toFloat())
            setPadding(dp(15), 0, dp(15), 0)
        }
        val searchParams = LinearLayout.LayoutParams(-1, dp(46))
        searchParams.setMargins(0, 0, 0, dp(12))
        content.addView(searchInput, searchParams)
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                query = s?.toString().orEmpty()
                renderApps()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val discover = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.rgb(29, 25, 46), dp(22).toFloat(), Color.rgb(54, 47, 77))
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val discoverTop = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        discoverTop.addView(label("DISCOVER", 10f, Color.rgb(193, 181, 255), true), LinearLayout.LayoutParams(0, dp(20), 1f))
        discoverTop.addView(label("PLAY STORE", 9f, muted, true))
        discover.addView(discoverTop)
        discover.addView(label("A bigger world of apps.", 20f, white, true), LinearLayout.LayoutParams(-1, dp(31)))
        discover.addView(label("Explore games, tools and experiences.", 11f, muted), LinearLayout.LayoutParams(-1, dp(22)))
        val openStore = action("Open Google Play Store  ↗", "open_play_store", R.id.discover_store_button) { openStore() }
        openStore.background = rounded(Color.rgb(86, 70, 150), dp(13).toFloat())
        val openStoreParams = LinearLayout.LayoutParams(-1, dp(38))
        openStoreParams.setMargins(0, dp(10), 0, 0)
        discover.addView(openStore, openStoreParams)
        val discoverParams = LinearLayout.LayoutParams(-1, -2)
        discoverParams.setMargins(0, 0, 0, dp(16))
        content.addView(discover, discoverParams)

        val section = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        section.addView(label("Your apps", 18f, white, true), LinearLayout.LayoutParams(0, dp(34), 1f))
        appCount = label(apps.size.toString() + " installed", 10f, muted)
        appCount.id = R.id.app_count
        section.addView(appCount)
        content.addView(section)

        val chipsScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        categoryRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(4), 0, dp(11)) }
        listOf("All", "Games", "Social", "Media", "Tools").forEach { category ->
            val chip = action(category, "category_" + category.lowercase(), 0) {
                selectedCategory = category
                refreshChips()
                renderApps()
            }
            chip.tag = category
            chip.background = rounded(if (category == selectedCategory) accent else panel, dp(14).toFloat())
            val params = LinearLayout.LayoutParams(-2, dp(32))
            params.setMargins(0, 0, dp(7), 0)
            categoryRow.addView(chip, params)
        }
        chipsScroll.addView(categoryRow)
        content.addView(chipsScroll)

        val shelf = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.rgb(16, 19, 27), dp(24).toFloat(), Color.rgb(35, 39, 52))
            setPadding(dp(7), dp(10), dp(7), dp(12))
        }
        val shelfHeader = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        shelfHeader.addView(label("APP LIBRARY", 9f, muted, true), LinearLayout.LayoutParams(0, dp(22), 1f))
        shelfHeader.addView(label("Tap to launch", 9f, muted))
        shelf.addView(shelfHeader)
        grid = GridLayout(this).apply {
            id = R.id.apps_grid
            columnCount = if (resources.configuration.screenWidthDp >= 350) 3 else 2
            useDefaultMargins = false
            alignmentMode = GridLayout.ALIGN_BOUNDS
            setPadding(0, dp(2), 0, dp(4))
        }
        shelf.addView(grid, LinearLayout.LayoutParams(-1, -2))
        content.addView(shelf)
        content.addView(label("NOVUS VISION  ·  YOUR SPACE", 9f, muted, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(8))
        })
        mainScroll.addView(content)
        root.addView(mainScroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(17, 19, 27), dp(21).toFloat())
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }
        val dockItems = listOf(
            Triple("⌂\nHome", "home_button", R.id.home_button),
            Triple("▦\nApps", "dock_library_button", R.id.dock_library_button),
            Triple("▣\nStore", "dock_store_button", R.id.dock_store_button),
            Triple("◉\nAlerts", "notifications_button", R.id.notifications_button),
            Triple("⚙\nSettings", "settings_button", R.id.settings_button)
        )
        dockItems.forEach { item ->
            val view = label(item.first, 10f, if (item.third == R.id.home_button) Color.rgb(205, 194, 255) else muted, true).apply {
                id = item.third
                contentDescription = item.second
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    when (item.third) {
                        R.id.home_button -> { selectedCategory = "All"; searchInput.setText(""); mainScroll.smoothScrollTo(0, 0); refreshChips() }
                        R.id.dock_library_button -> openLibrary()
                        R.id.dock_store_button -> openStore()
                        R.id.notifications_button -> openNotifications()
                        R.id.settings_button -> openSettings()
                    }
                }
            }
            dock.addView(view, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        root.addView(dock, LinearLayout.LayoutParams(-1, dp(58)))

        setContentView(root)
        updateStatus()
        renderApps()
        @Suppress("DEPRECATION")
        window.decorView.postDelayed(object : Runnable {
            override fun run() {
                if (!isFinishing) {
                    updateStatus()
                    window.decorView.postDelayed(this, 30000)
                }
            }
        }, 1000)
    }

    private fun refreshChips() {
        if (!::categoryRow.isInitialized) return
        for (i in 0 until categoryRow.childCount) {
            val child = categoryRow.getChildAt(i) as TextView
            child.background = rounded(
                if (child.tag?.toString() == selectedCategory) accent else panel,
                dp(14).toFloat()
            )
        }
    }

    private fun renderApps() {
        if (!::grid.isInitialized) return
        grid.removeAllViews()
        val filtered = apps.filter {
            (selectedCategory == "All" || it.category == selectedCategory) &&
                it.label.contains(query, true)
        }
        appCount.text = filtered.size.toString() + " / " + apps.size + " apps"
        val columns = grid.columnCount.coerceAtLeast(2)
        val availableDp = resources.configuration.screenWidthDp - 42
        val cellWidth = dp((availableDp / columns).coerceAtLeast(82))
        filtered.forEachIndexed { index, app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(2), dp(5), dp(2), dp(5))
                isClickable = true
                isFocusable = true
                contentDescription = "app_" + app.label
                setOnClickListener {
                    val launch = packageManager.getLaunchIntentForPackage(app.packageName)
                    if (launch != null) {
                        try { startActivity(launch) }
                        catch (_: Exception) { Toast.makeText(this@MainActivity, "Could not open " + app.label, Toast.LENGTH_SHORT).show() }
                    } else {
                        Toast.makeText(this@MainActivity, "App cannot be opened", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            val iconFrame = FrameLayout(this).apply {
                background = rounded(Color.rgb(29, 33, 46), dp(22).toFloat())
                elevation = dp(2).toFloat()
            }
            val icon = ImageView(this).apply {
                setImageDrawable(app.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(7), dp(7), dp(7), dp(7))
            }
            iconFrame.addView(icon, FrameLayout.LayoutParams(-1, -1))
            tile.addView(iconFrame, LinearLayout.LayoutParams(dp(62), dp(62)))
            val appLabel = label(app.label, 10f, white, true).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(1), dp(4), dp(1), 0)
            }
            tile.addView(appLabel, LinearLayout.LayoutParams(-1, dp(32)))
            val wave = sin(index * 0.78)
            val diagonal = sin(index * 0.52 + 0.65)
            tile.translationY = (wave * dp(10)).toFloat()
            tile.translationX = (diagonal * dp(11)).toFloat()
            tile.rotation = (sin(index * 0.7) * 1.6).toFloat()
            grid.addView(tile, GridLayout.LayoutParams().apply {
                width = cellWidth
                height = dp(106)
                setMargins(dp(1), dp(2), dp(1), dp(2))
            })
        }
        if (filtered.isEmpty()) {
            val empty = label("No matching apps", 13f, muted)
            empty.id = R.id.empty_state
            empty.gravity = Gravity.CENTER
            grid.addView(empty, GridLayout.LayoutParams().apply {
                width = -1
                height = dp(70)
                columnSpec = GridLayout.spec(0, columns)
            })
        }
    }

    private fun openLibrary() {
        selectedCategory = "All"
        if (::searchInput.isInitialized) searchInput.setText("")
        refreshChips()
        if (::mainScroll.isInitialized) mainScroll.smoothScrollTo(0, 0)
    }

    private fun openStore() {
        try {
            val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://home")).setPackage("com.android.vending")
            if (market.resolveActivity(packageManager) != null) {
                startActivity(market)
            } else {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store")))
            }
        } catch (_: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store")))
            } catch (_: Exception) {
                Toast.makeText(this, "Google Play Store is not available", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openSettings() {
        startSystemSettings(Intent(Settings.ACTION_SETTINGS))
    }

    private fun openNotifications() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        startSystemSettings(intent)
    }

    private fun startSystemSettings(intent: Intent) {
        try { startActivity(intent) }
        catch (_: Exception) { Toast.makeText(this, "This settings page is unavailable", Toast.LENGTH_SHORT).show() }
    }

    private fun showFilterMenu(anchor: View) {
        val popup = android.widget.PopupMenu(this, anchor)
        listOf("All", "Games", "Social", "Media", "Tools").forEach { category ->
            popup.menu.add(category).setOnMenuItemClickListener {
                selectedCategory = category
                refreshChips()
                renderApps()
                true
            }
        }
        popup.menu.add("Refresh app list").setOnMenuItemClickListener {
            loadApps()
            renderApps()
            true
        }
        popup.show()
    }

    private fun showMoreMenu(anchor: View) {
        val popup = android.widget.PopupMenu(this, anchor)
        popup.menu.add("Refresh apps").setOnMenuItemClickListener {
            loadApps()
            renderApps()
            true
        }
        popup.menu.add("Android Settings").setOnMenuItemClickListener {
            openSettings()
            true
        }
        popup.menu.add("About Novus Atlas 3S").setOnMenuItemClickListener {
            AlertDialog.Builder(this)
                .setTitle("Novus Atlas 3S")
                .setMessage("Novus Vision · Version 71.0\nA headset-inspired Android launcher.")
                .setPositiveButton("Done", null)
                .show()
            true
        }
        popup.show()
    }

    private fun showQuickControls() {
        val audio = getSystemService(AUDIO_SERVICE) as AudioManager
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        layout.addView(label("Volume", 13f, white, true))
        val volume = SeekBar(this).apply {
            max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            progress = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) audio.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        layout.addView(volume)
        layout.addView(label("Brightness", 13f, white, true), LinearLayout.LayoutParams(-1, dp(30)))
        val brightness = SeekBar(this).apply {
            max = 100
            progress = if (window.attributes.screenBrightness < 0f) 55 else (window.attributes.screenBrightness * 100).toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val attributes = window.attributes
                        attributes.screenBrightness = progress.coerceAtLeast(5) / 100f
                        window.attributes = attributes
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        layout.addView(brightness)
        val shortcuts = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf(
            "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS,
            "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
            "Notifications" to Settings.ACTION_APP_NOTIFICATION_SETTINGS
        ).forEach { pair ->
            val name = pair.first
            val setting = pair.second
            val button = action(name, "quick_" + name, 0) {
                val intent = Intent(setting)
                if (setting == Settings.ACTION_APP_NOTIFICATION_SETTINGS) intent.putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                startSystemSettings(intent)
            }
            val params = LinearLayout.LayoutParams(0, dp(40), 1f)
            params.setMargins(dp(3), dp(10), dp(3), 0)
            shortcuts.addView(button, params)
        }
        layout.addView(shortcuts)
        AlertDialog.Builder(this)
            .setTitle("Quick controls")
            .setView(layout)
            .setPositiveButton("Done", null)
            .show()
    }

    private fun updateStatus() {
        clock.text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val manager = getSystemService(BATTERY_SERVICE) as BatteryManager
        val percent = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        battery.text = percent.toString() + "%"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
