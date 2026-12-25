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
    private lateinit var grid: FrameLayout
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
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            clipChildren = false
            clipToPadding = false
        }
        val w = resources.displayMetrics.widthPixels
        val h = resources.displayMetrics.heightPixels

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(43, 25, 43), Color.rgb(36, 35, 63), Color.rgb(87, 36, 43))
            ).apply { cornerRadius = dp(12).toFloat() }
            setPadding(dp(12), dp(8), dp(12), dp(8))
            alpha = 0.94f
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(label("Top charts     Categories     Wishlist", 7f, Color.LTGRAY), LinearLayout.LayoutParams(0, dp(17), 1f))
        top.addView(label("⌕  Search", 8f, Color.LTGRAY))
        panel.addView(top)
        panel.addView(label("Meta Quest Store", 13f, white, true), LinearLayout.LayoutParams(-1, dp(24)))
        panel.addView(label("Featured experiences and apps", 8f, muted), LinearLayout.LayoutParams(-1, dp(17)))
        val featured = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val featuredNames = apps.take(4).ifEmpty { emptyList() }
        featuredNames.forEach { app ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(Color.rgb(43, 47, 62), dp(7).toFloat())
                setPadding(dp(3), dp(3), dp(3), dp(3))
            }
            val im = ImageView(this).apply { setImageDrawable(app.icon); scaleType = ImageView.ScaleType.CENTER_CROP }
            card.addView(im, LinearLayout.LayoutParams(-1, dp(36)))
            card.addView(label(app.label.take(15), 6f, white, true), LinearLayout.LayoutParams(-1, dp(15)))
            val cp = LinearLayout.LayoutParams(0, dp(56), 1f)
            cp.setMargins(dp(2), 0, dp(2), 0)
            featured.addView(card, cp)
        }
        panel.addView(featured, LinearLayout.LayoutParams(-1, dp(58)))
        val see = label("See all     •     Discover more", 7f, Color.LTGRAY).apply { gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL }
        panel.addView(see, LinearLayout.LayoutParams(-1, dp(17)))
        root.addView(panel, FrameLayout.LayoutParams((w * 0.43f).toInt(), (h * 0.47f).toInt(), Gravity.TOP or Gravity.LEFT).apply {
            leftMargin = (w * 0.335f).toInt()
            topMargin = (h * 0.22f).toInt()
        })

        grid = FrameLayout(this).apply { id = R.id.apps_grid; clipChildren = false; clipToPadding = false }
        root.addView(grid, FrameLayout.LayoutParams(-1, -1))

        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val railItems = listOf(
            "⌕" to "Search",
            "☷" to "Library",
            "≡" to "Sort and filter",
            "▣" to "Store"
        )
        railItems.forEachIndexed { index, item ->
            val v = label(item.first, 21f, if (index == 3) Color.rgb(227, 145, 55) else Color.LTGRAY, true).apply {
                gravity = Gravity.CENTER
                contentDescription = item.second
                isClickable = true
                setOnClickListener {
                    when (index) {
                        0 -> showSearch()
                        1 -> openLibrary()
                        2 -> showFilterMenu(this)
                        3 -> openStore()
                    }
                }
            }
            rail.addView(v, LinearLayout.LayoutParams(dp(38), dp(40)))
        }
        root.addView(rail, FrameLayout.LayoutParams(dp(42), dp(176), Gravity.LEFT or Gravity.CENTER_VERTICAL).apply {
            leftMargin = (w * 0.135f).toInt()
            topMargin = dp(8)
        })

        val more = label("⋮", 28f, Color.LTGRAY, true).apply {
            gravity = Gravity.CENTER
            isClickable = true
            contentDescription = "More options"
            setOnClickListener { showMoreMenu(this) }
        }
        root.addView(more, FrameLayout.LayoutParams(dp(42), dp(80), Gravity.RIGHT or Gravity.CENTER_VERTICAL).apply {
            rightMargin = (w * 0.055f).toInt()
        })

        clock = label("--:--", 11f, Color.LTGRAY, true).apply { gravity = Gravity.CENTER }
        battery = label("--%", 10f, Color.LTGRAY, true).apply { gravity = Gravity.CENTER }
        val status = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(battery, LinearLayout.LayoutParams(dp(34), dp(22)))
            addView(label("  ϟ  ", 9f, Color.LTGRAY))
            addView(clock, LinearLayout.LayoutParams(dp(75), dp(22)))
            addView(label("  ◉", 9f, Color.LTGRAY))
            setOnClickListener { showQuickControls() }
        }
        root.addView(status, FrameLayout.LayoutParams(dp(190), dp(25), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(3) })

        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(4, 5, 8), dp(18).toFloat())
            setPadding(dp(5), dp(2), dp(5), dp(2))
        }
        val dockSymbols = listOf("◉", "▣", "▦", "♟", "☷", "♟")
        dockSymbols.forEachIndexed { index, symbol ->
            val item = label(symbol, if (index == 2) 20f else 15f, if (index == 2) Color.rgb(174, 139, 255) else Color.rgb(105, 109, 120), true).apply {
                gravity = Gravity.CENTER
                isClickable = true
                setOnClickListener {
                    when (index) {
                        0 -> openSettings()
                        1 -> openStore()
                        2 -> openLibrary()
                        3 -> { selectedCategory = "Social"; renderApps() }
                        4 -> showQuickControls()
                        5 -> openNotifications()
                    }
                }
            }
            dock.addView(item, LinearLayout.LayoutParams(dp(36), dp(34)))
        }
        root.addView(dock, FrameLayout.LayoutParams(dp(230), dp(38), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = dp(24)
        })

        setContentView(root)
        updateStatus()
        renderApps()
        window.decorView.postDelayed(object : Runnable {
            override fun run() {
                if (!isFinishing) {
                    updateStatus()
                    window.decorView.postDelayed(this, 30000)
                }
            }
        }, 1000)
    }

    private fun showSearch() {
        val field = EditText(this).apply { hint = "Search apps"; setSingleLine(true) }
        AlertDialog.Builder(this).setTitle("Search").setView(field)
            .setPositiveButton("Done") { _, _ -> query = field.text.toString(); renderApps() }
            .setNegativeButton("Cancel", null).show()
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
        val w = resources.displayMetrics.widthPixels
        val h = resources.displayMetrics.heightPixels
        val iconSize = (w * 0.058f).toInt().coerceIn(dp(42), dp(68))
        val tileWidth = (w * 0.105f).toInt().coerceIn(dp(64), dp(96))
        val positions = listOf(
            0.35f to 0.20f, 0.47f to 0.205f, 0.59f to 0.20f, 0.72f to 0.19f,
            0.29f to 0.405f, 0.41f to 0.415f, 0.53f to 0.40f, 0.65f to 0.405f, 0.78f to 0.40f,
            0.35f to 0.64f, 0.47f to 0.655f, 0.59f to 0.64f, 0.72f to 0.635f
        )
        filtered.take(positions.size).forEachIndexed { index, app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 0)
                isClickable = true
                isFocusable = true
                contentDescription = "app_" + app.label
                setOnClickListener {
                    packageManager.getLaunchIntentForPackage(app.packageName)?.let { startActivity(it) }
                }
            }
            val iconFrame = FrameLayout(this).apply {
                background = rounded(Color.rgb(31, 34, 44), dp(13).toFloat())
                elevation = dp(2).toFloat()
            }
            val icon = ImageView(this).apply {
                setImageDrawable(app.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(2), dp(2), dp(2), dp(2))
            }
            iconFrame.addView(icon, FrameLayout.LayoutParams(-1, -1))
            tile.addView(iconFrame, LinearLayout.LayoutParams(iconSize, iconSize))
            val appLabel = label("✦ " + app.label, 8f, white, true).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            tile.addView(appLabel, LinearLayout.LayoutParams(tileWidth, dp(17)))
            val pos = positions[index]
            val x = (w * pos.first).toInt() - tileWidth / 2
            val y = (h * pos.second).toInt()
            grid.addView(tile, FrameLayout.LayoutParams(tileWidth, iconSize + dp(20)).apply {
                leftMargin = x
                topMargin = y
            })
        }
        if (filtered.isEmpty()) {
            val empty = label("No matching apps", 11f, muted).apply { gravity = Gravity.CENTER }
            grid.addView(empty, FrameLayout.LayoutParams(dp(150), dp(30), Gravity.CENTER))
        }
    }

    private fun openLibrary() {
        val names = apps.map { it.label }.toTypedArray()
        AlertDialog.Builder(this).setTitle("App Library")
            .setItems(names) { _, which ->
                val app = apps.getOrNull(which) ?: return@setItems
                packageManager.getLaunchIntentForPackage(app.packageName)?.let { startActivity(it) }
            }.setNegativeButton("Close", null).show()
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
                .setMessage("Novus Vision · Version 73.0\nA headset-inspired Android launcher.")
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
