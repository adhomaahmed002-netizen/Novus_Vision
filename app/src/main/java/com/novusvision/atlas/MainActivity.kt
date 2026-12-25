package com.novusvision.atlas

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private data class AppEntry(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable, val category: String)
    private val apps = mutableListOf<AppEntry>()
    private var selectedCategory = "All"
    private var query = ""
    private lateinit var grid: GridLayout
    private lateinit var clock: TextView
    private lateinit var battery: TextView
    private val bg = Color.rgb(7, 8, 12)
    private val panel = Color.rgb(22, 24, 32)
    private val muted = Color.rgb(154, 161, 178)
    private val accent = Color.rgb(126, 112, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        loadApps()
        buildScreen()
    }

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val results: List<ResolveInfo> = packageManager.queryIntentActivities(intent, 0)
        apps.clear()
        results.mapNotNull { info ->
            val name = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == packageName || name.isBlank()) return@mapNotNull null
            val cat = when {
                name.contains("game", true) -> "Games"
                listOf("roblox", "minecraft", "pubg", "free fire", "cod", "clash").any { name.contains(it, true) } -> "Games"
                listOf("youtube", "music", "spotify", "video", "gallery", "photos", "camera").any { name.contains(it, true) } -> "Media"
                listOf("instagram", "facebook", "whatsapp", "telegram", "discord", "messenger", "tiktok").any { name.contains(it, true) } -> "Social"
                else -> "Tools"
            }
            AppEntry(name, pkg, info.loadIcon(packageManager), cat)
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase(Locale.getDefault()) }.forEach { apps.add(it) }
    }

    private fun rounded(color: Int, radius: Float): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(bg)
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(12), 0, 0)
            layoutParams = LinearLayout.LayoutParams(dp(58), ViewGroup.LayoutParams.MATCH_PARENT)
        }
        val logo = text("N", 25f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = rounded(accent, dp(18).toFloat())
        }
        rail.addView(logo, LinearLayout.LayoutParams(dp(44), dp(44)))
        rail.addView(text("⌂", 27f, Color.WHITE).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(dp(48), dp(64)))
        rail.addView(text("▦", 24f, muted).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(dp(48), dp(58)))
        rail.addView(text("⚙", 23f, muted).apply {
            gravity = Gravity.CENTER
            setOnClickListener { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
        }, LinearLayout.LayoutParams(dp(48), dp(58)))
        root.addView(rail)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            setPadding(dp(8), 0, dp(4), 0)
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = text("NOVUS  /  ATLAS 3S", 12f, muted, true)
        top.addView(brand, LinearLayout.LayoutParams(0, dp(38), 1f))
        clock = text("", 13f, Color.WHITE, true)
        battery = text("", 13f, Color.WHITE, true).apply { setPadding(dp(12), 0, 0, 0) }
        top.addView(clock)
        top.addView(battery)
        content.addView(top)

        val title = text("Your space.", 25f, Color.WHITE, true)
        content.addView(title, LinearLayout.LayoutParams(-1, dp(40)))
        content.addView(text("Launch anything. Stay in your flow.", 12f, muted), LinearLayout.LayoutParams(-1, dp(24)))

        val search = EditText(this).apply {
            hint = "Search apps"
            setHintTextColor(muted)
            setTextColor(Color.WHITE)
            textSize = 14f
            setSingleLine(true)
            background = rounded(panel, dp(16).toFloat())
            setPadding(dp(16), 0, dp(16), 0)
        }
        val searchParams = LinearLayout.LayoutParams(-1, dp(46))
        searchParams.setMargins(0, dp(10), 0, dp(10))
        content.addView(search, searchParams)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { query = s?.toString().orEmpty(); renderApps() }
            override fun afterTextChanged(s: Editable?) {}
        })

        val categories = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("All", "Games", "Social", "Media", "Tools").forEach { label ->
            val chip = text(label, 11f, Color.WHITE, true).apply {
                gravity = Gravity.CENTER
                background = rounded(if (label == selectedCategory) accent else panel, dp(14).toFloat())
                setPadding(dp(13), 0, dp(13), 0)
                setOnClickListener { selectedCategory = label; refreshChips(categories); renderApps() }
            }
            val p = LinearLayout.LayoutParams(-2, dp(34)); p.setMargins(0, 0, dp(7), 0)
            categories.addView(chip, p)
        }
        content.addView(categories)

        val section = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        section.addView(text("Library", 18f, Color.WHITE, true), LinearLayout.LayoutParams(0, dp(44), 1f))
        section.addView(text("${apps.size} apps", 11f, muted))
        content.addView(section)

        val scroll = ScrollView(this).apply { isFillViewport = true }
        grid = GridLayout(this).apply { columnCount = 4; setPadding(0, dp(8), 0, dp(20)) }
        scroll.addView(grid)
        content.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        content.addView(text("NOVUS VISION     •     v71", 10f, muted).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, dp(28)))
        root.addView(content)
        setContentView(root)
        updateStatus()
        renderApps()
        @Suppress("DEPRECATION")
        window.decorView.postDelayed(object : Runnable {
            override fun run() { updateStatus(); window.decorView.postDelayed(this, 30000) }
        }, 1000)
    }

    private fun refreshChips(row: LinearLayout) {
        for (i in 0 until row.childCount) {
            val child = row.getChildAt(i) as TextView
            child.background = rounded(if (child.text.toString() == selectedCategory) accent else panel, dp(14).toFloat())
        }
    }

    private fun renderApps() {
        if (!::grid.isInitialized) return
        grid.removeAllViews()
        val filtered = apps.filter {
            (selectedCategory == "All" || it.category == selectedCategory) &&
            it.label.contains(query, true)
        }
        val cellWidth = (resources.displayMetrics.widthPixels - dp(120)) / 4
        filtered.forEach { app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), dp(8))
                setOnClickListener {
                    val launch = packageManager.getLaunchIntentForPackage(app.packageName)
                    if (launch != null) startActivity(launch)
                    else Toast.makeText(this@MainActivity, "App cannot be opened", Toast.LENGTH_SHORT).show()
                }
            }
            val icon = ImageView(this).apply { setImageDrawable(app.icon); scaleType = ImageView.ScaleType.FIT_CENTER }
            tile.addView(icon, LinearLayout.LayoutParams(dp(54), dp(54)))
            val label = text(app.label, 10f, Color.WHITE).apply { gravity = Gravity.CENTER; maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END }
            tile.addView(label, LinearLayout.LayoutParams(-1, dp(34)))
            grid.addView(tile, GridLayout.LayoutParams().apply {
                width = cellWidth.coerceAtLeast(dp(66)); height = dp(104)
                setMargins(dp(2), dp(2), dp(2), dp(2))
            })
        }
        if (filtered.isEmpty()) {
            val empty = text("No matching apps", 13f, muted)
            grid.addView(empty, GridLayout.LayoutParams().apply { width = -1; height = dp(70) })
        }
    }

    private fun updateStatus() {
        clock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        battery.text = "$pct%"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
