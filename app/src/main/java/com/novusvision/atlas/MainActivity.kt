package com.novusvision.atlas

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class MainActivity : Activity() {
    private data class AppEntry(
        val label: String,
        val packageName: String,
        val icon: android.graphics.drawable.Drawable,
        val category: String
    )

    private val apps = mutableListOf<AppEntry>()
    private var selectedCategory = "All"
    private var query = ""
    private var currentPage = 0
    private var pageDirection = 1
    private var activeSection: String? = null
    private var liveScrollOffset = 0f
    private var pageCount = 1
    private lateinit var grid: FrameLayout
    private lateinit var clock: TextView
    private lateinit var battery: TextView
    private lateinit var pageIndicator: LinearLayout
    private var rootContainer: FrameLayout? = null
    private var activePopup: Dialog? = null
    private val bg = Color.rgb(0, 0, 0)
    private val panel = Color.rgb(20, 22, 30)
    private val panelInner = Color.rgb(29, 32, 43)
    private val muted = Color.rgb(150, 156, 171)
    private val accent = Color.rgb(235, 149, 158)
    private val white = Color.rgb(247, 247, 250)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        @Suppress("DEPRECATION")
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
            val activityInfo = info.activityInfo ?: return@mapNotNull null
            val appInfo = activityInfo.applicationInfo ?: return@mapNotNull null
            if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return@mapNotNull null
            val name = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
            val pkg = activityInfo.packageName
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
        currentPage = 0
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
            includeFontPadding = false
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun action(value: String, description: String, onClick: () -> Unit): TextView =
        label(value, 12f, white, true).apply {
            contentDescription = description
            gravity = Gravity.CENTER
            background = rounded(panelInner, dp(13).toFloat())
            setPadding(dp(12), dp(8), dp(12), dp(8))
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    private fun imageAction(resourceName: String, description: String, size: Int, onClick: () -> Unit): ImageView =
        ImageView(this).apply {
            val resourceId = resources.getIdentifier(resourceName, "drawable", packageName)
            if (resourceId != 0) setImageResource(resourceId)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = description
            isClickable = true
            isFocusable = true
            setPadding(dp(5), dp(5), dp(5), dp(5))
            setOnClickListener { onClick() }
        }

    private fun buildScreen() {
        val screen = object : FrameLayout(this) {
            private var startX = 0f
            private var startY = 0f

            override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = event.x
                        startY = event.y
                        return false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.x - startX
                        val dy = event.y - startY
                        if (abs(dy) > dp(36) && abs(dy) > abs(dx) * 1.2f) return true
                    }
                }
                return false
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_MOVE -> {
                        val dy = event.y - startY
                        liveScrollOffset = dy
                        updateLiveScroll(dy)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        val dy = startY - event.y
                        liveScrollOffset = 0f
                        if (event.actionMasked == MotionEvent.ACTION_UP && abs(dy) > dp(54)) {
                            changePage(if (dy > 0) 1 else -1)
                        } else settleLiveScroll()
                    }
                }
                return true
            }
        }.apply {
            setBackgroundColor(bg)
            clipChildren = false
            clipToPadding = false
            isClickable = true
        }
        rootContainer = screen

        grid = FrameLayout(this).apply {
            id = R.id.apps_grid
            clipChildren = false
            clipToPadding = false
        }
        screen.addView(grid, FrameLayout.LayoutParams(-1, -1))

        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val railItems = listOf(
            Triple("ic_search", "Search", { openSection("Search") }),
            Triple("ic_apps", "Library", { openSection("Library") }),
            Triple("ic_filter", "Sort and filter", { openSection("Sort and filter") }),
            Triple("ic_store", "Store", { openStore() })
        )
        railItems.forEach { item ->
            rail.addView(imageAction(item.first, item.second, dp(26), item.third), LinearLayout.LayoutParams(dp(42), dp(48)))
        }

        screen.addView(rail, FrameLayout.LayoutParams(dp(42), dp(184), Gravity.LEFT or Gravity.CENTER_VERTICAL).apply {
            leftMargin = (resources.displayMetrics.widthPixels * 0.135f).toInt()
        })

        val more = label("⋮", 28f, Color.LTGRAY, true).apply {
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = "More options"
            setOnClickListener { showMoreMenu(this) }
        }
        screen.addView(more, FrameLayout.LayoutParams(dp(42), dp(80), Gravity.RIGHT or Gravity.CENTER_VERTICAL).apply {
            rightMargin = (resources.displayMetrics.widthPixels * 0.055f).toInt()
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
            isClickable = true
        }
        screen.addView(status, FrameLayout.LayoutParams(dp(190), dp(25), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = dp(3)
        })

        pageIndicator = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        screen.addView(pageIndicator, FrameLayout.LayoutParams(-2, dp(12), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = dp(71)
        })

        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(4, 5, 8), dp(18).toFloat())
            setPadding(dp(5), dp(2), dp(5), dp(2))
        }
        val dockItems = listOf(
            Triple("ic_profile", "Profile", { openSection("Profile") }),
            Triple("ic_store", "Store", { openStore() }),
            Triple("ic_apps", "App library", { openLibrary() }),
            Triple("ic_people", "People and chats", { openSection("People") }),
            Triple("ic_settings", "Quick controls", { openSection("Quick controls") }),
            Triple("ic_notifications", "Notifications", { openSection("Notifications") })
        )
        dockItems.forEach { item ->
            dock.addView(imageAction(item.first, item.second, dp(21), item.third), LinearLayout.LayoutParams(dp(38), dp(34)))
        }

        screen.addView(dock, FrameLayout.LayoutParams(dp(238), dp(40), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = dp(24)
        })

        setContentView(screen)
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

    private fun visibleApps(): List<AppEntry> =
        apps.filter {
            (selectedCategory == "All" || it.category == selectedCategory) &&
                it.label.contains(query, true)
        }

    private fun changePage(delta: Int) {
        if (pageCount <= 1) return
        val next = (currentPage + delta).coerceIn(0, pageCount - 1)
        if (next != currentPage) {
            pageDirection = if (delta > 0) 1 else -1
            currentPage = next
            renderApps()
        }
    }

    private fun renderApps() {
        if (!::grid.isInitialized) return
        grid.removeAllViews()
        val filtered = visibleApps()
        val pageSize = 13
        pageCount = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
        currentPage = currentPage.coerceIn(0, pageCount - 1)
        val pageApps = filtered.drop(currentPage * pageSize).take(pageSize)

        val w = resources.displayMetrics.widthPixels
        val h = resources.displayMetrics.heightPixels
        val iconSize = (w * 0.061f).toInt().coerceIn(dp(54), dp(70))
        val tileWidth = dp(94)

        // Regular 4-5-4 spacing on a single smooth 3D arc.
        val positions = listOf(
            0.35f to 0.205f, 0.45f to 0.205f, 0.55f to 0.205f, 0.65f to 0.205f,
            0.30f to 0.415f, 0.40f to 0.415f, 0.50f to 0.415f, 0.60f to 0.415f, 0.70f to 0.415f,
            0.35f to 0.625f, 0.45f to 0.625f, 0.55f to 0.625f, 0.65f to 0.625f
        )

        pageApps.forEachIndexed { index, app ->
            val pos = positions[index]
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                setPadding(0, 0, 0, 0)
                isClickable = true
                isFocusable = true
                contentDescription = app.label
                setOnClickListener {
                    try {
                        packageManager.getLaunchIntentForPackage(app.packageName)?.let { startActivity(it) }
                    } catch (_: Exception) {
                        Toast.makeText(this@MainActivity, "Couldn't open " + app.label, Toast.LENGTH_SHORT).show()
                    }
                }
            }

            val icon = ImageView(this).apply {
                setImageDrawable(app.icon)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = rounded(Color.rgb(27, 29, 39), dp(18).toFloat())
                clipToOutline = true
                elevation = dp(2).toFloat()
                contentDescription = app.label + " icon"
            }
            val horizontal = ((pos.first - 0.50f) / 0.20f).coerceIn(-1f, 1f)
            tile.rotationY = -horizontal * 25f
            tile.cameraDistance = dp(1800).toFloat() * resources.displayMetrics.density
            val perspectiveScale = 0.84f + abs(horizontal) * 0.16f
            tile.tag = perspectiveScale
            tile.scaleX = perspectiveScale
            tile.scaleY = perspectiveScale
            tile.translationZ = abs(horizontal) * dp(8)
            tile.pivotX = tileWidth / 2f
            tile.pivotY = iconSize / 2f
            tile.addView(icon, LinearLayout.LayoutParams(iconSize, iconSize))

            val appLabel = label(app.label, 8.5f, white, true).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                maxLines = 2
                minLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setLineSpacing(0f, 0.95f)
                setPadding(dp(1), dp(7), dp(1), 0)
            }
            tile.addView(appLabel, LinearLayout.LayoutParams(-1, dp(30)))

            val x = (w * pos.first).toInt() - tileWidth / 2
            val y = (h * pos.second).toInt()
            grid.addView(tile, FrameLayout.LayoutParams(tileWidth, iconSize + dp(34)).apply {
                leftMargin = x
                topMargin = y
            })
            tile.translationY = dp(54 * pageDirection).toFloat()
            tile.translationX = dp(18 * pageDirection).toFloat()
            tile.alpha = 0f
            tile.scaleX = 0.86f
            tile.scaleY = 0.86f
            tile.animate().translationY(0f).translationX(0f).alpha(1f).scaleX(perspectiveScale).scaleY(perspectiveScale)
                .setStartDelay(index * 22L).setDuration(520L)
                .setInterpolator(android.view.animation.PathInterpolator(0.18f, 0.82f, 0.25f, 1f)).start()
        }

        if (pageApps.isEmpty()) {
            val empty = label("No installed user apps match this view", 11f, muted).apply { gravity = Gravity.CENTER }
            grid.addView(empty, FrameLayout.LayoutParams(dp(260), dp(34), Gravity.CENTER))
        }
        pageDirection = 1
        updatePageIndicator()
    }

    private fun updateLiveScroll(offset: Float) {
        if (!::grid.isInitialized) return
        val travel = offset.coerceIn(-resources.displayMetrics.heightPixels * 0.72f, resources.displayMetrics.heightPixels * 0.72f)
        val progress = (abs(travel) / resources.displayMetrics.heightPixels.toFloat()).coerceIn(0f, 0.72f)
        val xPositions = floatArrayOf(0.35f,0.45f,0.55f,0.65f,0.30f,0.40f,0.50f,0.60f,0.70f,0.35f,0.45f,0.55f,0.65f)
        for (index in 0 until grid.childCount) {
            val tile = grid.getChildAt(index)
            val horizontal = (((xPositions.getOrNull(index) ?: 0.5f) - 0.50f) / 0.20f).coerceIn(-1f,1f)
            val baseScale = (tile.tag as? Float) ?: (0.84f + abs(horizontal)*0.16f)
            val direction = if (travel > 0) 1f else -1f
            tile.translationY = travel * 0.82f
            tile.translationX = horizontal * progress * dp(10)
            tile.rotationY = -horizontal * 25f + direction * progress * (1f-abs(horizontal)) * 9f
            val liveScale = baseScale * (1f - progress * (0.10f + (1f-abs(horizontal))*0.06f))
            tile.scaleX = liveScale
            tile.scaleY = liveScale
            tile.alpha = (1f - progress * 0.24f).coerceIn(0.65f,1f)
        }
    }

    private fun settleLiveScroll() {
        if (!::grid.isInitialized) return
        val xPositions = floatArrayOf(0.35f,0.45f,0.55f,0.65f,0.30f,0.40f,0.50f,0.60f,0.70f,0.35f,0.45f,0.55f,0.65f)
        for (index in 0 until grid.childCount) {
            val tile=grid.getChildAt(index)
            val horizontal=(((xPositions.getOrNull(index) ?: 0.5f)-0.50f)/0.20f).coerceIn(-1f,1f)
            val baseScale=(tile.tag as? Float) ?: (0.84f+abs(horizontal)*0.16f)
            tile.animate().translationY(0f).translationX(0f).rotationY(-horizontal*25f)
                .scaleX(baseScale).scaleY(baseScale).alpha(1f).setDuration(180L)
                .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
        }
    }

    private fun updatePageIndicator() {
        if (!::pageIndicator.isInitialized) return
        pageIndicator.removeAllViews()
        for (index in 0 until pageCount) {
            val marker = View(this).apply {
                background = rounded(
                    if (index == currentPage) Color.rgb(190, 190, 198) else Color.rgb(77, 79, 88),
                    dp(4).toFloat()
                )
            }
            val markerWidth = if (index == currentPage) dp(24) else dp(6)
            val params = LinearLayout.LayoutParams(markerWidth, dp(5))
            params.setMargins(dp(3), 0, dp(3), 0)
            pageIndicator.addView(marker, params)
        }
    }


    override fun onBackPressed() {
        if (activeSection != null) {
            activeSection = null
            buildScreen()
        } else super.onBackPressed()
    }

    private fun openSection(section: String) {
        activeSection = section
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(24), dp(18), dp(24), dp(18))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(action("‹  HOME", "Return to Atlas home") {
            activeSection = null
            buildScreen()
        }, LinearLayout.LayoutParams(dp(88), dp(42)))
        header.addView(label(section, 21f, white, true).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(0, dp(44), 1f))
        header.addView(label("ATLAS 3S", 10f, muted, true).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(dp(88), dp(42)))
        page.addView(header, LinearLayout.LayoutParams(-1, dp(48)))
        page.addView(View(this).apply { setBackgroundColor(Color.rgb(42,44,54)) },
            LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin=dp(12); bottomMargin=dp(14) })
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8),dp(4),dp(8),dp(18)) }
        scroll.addView(body)
        page.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        setContentView(page)

        fun heading(text: String) {
            body.addView(label(text,12f,muted,true),LinearLayout.LayoutParams(-1,dp(34)).apply { topMargin=dp(8) })
        }
        fun button(text: String, onClick: () -> Unit) {
            body.addView(action(text,text,onClick).apply { gravity=Gravity.CENTER_VERTICAL; textSize=14f },
                LinearLayout.LayoutParams(-1,dp(52)).apply { setMargins(0,dp(4),0,dp(4)) })
        }
        fun addApps(target: LinearLayout, list: List<AppEntry>) {
            list.forEach { app ->
                val row=LinearLayout(this).apply {
                    orientation=LinearLayout.HORIZONTAL
                    gravity=Gravity.CENTER_VERTICAL
                    background=rounded(panel,dp(14).toFloat())
                    setPadding(dp(10),dp(5),dp(12),dp(5))
                    isClickable=true
                    setOnClickListener { packageManager.getLaunchIntentForPackage(app.packageName)?.let { startActivity(it) } }
                }
                row.addView(ImageView(this).apply { setImageDrawable(app.icon) },LinearLayout.LayoutParams(dp(38),dp(38)))
                row.addView(label(app.label,13f,white,true).apply { setPadding(dp(12),0,0,0) },LinearLayout.LayoutParams(0,dp(44),1f))
                row.addView(label("›",22f,muted),LinearLayout.LayoutParams(dp(22),dp(44)))
                target.addView(row,LinearLayout.LayoutParams(-1,dp(50)).apply { setMargins(0,dp(3),0,dp(3)) })
            }
        }

        when(section) {
            "Search" -> {
                heading("SEARCH INSTALLED APPS")
                val field=EditText(this).apply {
                    hint="Search apps"; setHintTextColor(muted); setTextColor(white); textSize=16f
                    setSingleLine(true); setText(query); background=rounded(panelInner,dp(14).toFloat())
                    setPadding(dp(14),0,dp(14),0)
                }
                body.addView(field,LinearLayout.LayoutParams(-1,dp(52)))
                val results=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
                body.addView(results)
                fun refresh() {
                    results.removeAllViews()
                    addApps(results,apps.filter { it.label.contains(field.text?.toString().orEmpty(),true) }.take(60))
                }
                field.addTextChangedListener(object:android.text.TextWatcher {
                    override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                    override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){ refresh() }
                    override fun afterTextChanged(s:android.text.Editable?){}
                })
                refresh()
            }
            "Library" -> {
                heading("YOUR INSTALLED APPS")
                val filters=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
                listOf("All","Games","Social","Media","Tools").forEach { category ->
                    filters.addView(action(category,"Filter $category") { selectedCategory=category; openSection("Library") },
                        LinearLayout.LayoutParams(0,dp(40),1f).apply { setMargins(dp(2),0,dp(2),dp(8)) })
                }
                body.addView(filters)
                addApps(body,if(selectedCategory=="All") apps else apps.filter { it.category==selectedCategory })
            }
            "Sort and filter" -> {
                heading("APP CATEGORY")
                listOf("All","Games","Social","Media","Tools").forEach { category ->
                    button((if(selectedCategory==category) "✓  " else "")+category) {
                        selectedCategory=category; currentPage=0; activeSection=null; buildScreen()
                    }
                }
                heading("APP MANAGEMENT")
                button("Refresh installed apps") { loadApps(); openSection("Library") }
            }
            "People" -> {
                heading("SOCIAL APPS")
                body.addView(label("Meta puts friends and conversations in Chats. Atlas lists your installed social apps here.",13f,muted),
                    LinearLayout.LayoutParams(-1,dp(58)))
                addApps(body,apps.filter { it.category=="Social" })
            }
            "Notifications" -> {
                heading("ANDROID NOTIFICATION CONTROLS")
                body.addView(label("Android keeps notification content in its system shade. Atlas does not read private notifications.",13f,muted),
                    LinearLayout.LayoutParams(-1,dp(64)))
                button("Open Android notification settings") { startSystemSettings(Intent("android.settings.NOTIFICATION_SETTINGS")) }
                button("Atlas app notification settings") {
                    startSystemSettings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,packageName))
                }
            }
            "Quick controls" -> {
                val audio=getSystemService(AUDIO_SERVICE) as AudioManager
                heading("VOLUME")
                body.addView(SeekBar(this).apply {
                    max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    progress=audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                    setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(s:SeekBar?,p:Int,user:Boolean){ if(user) audio.setStreamVolume(AudioManager.STREAM_MUSIC,p,0) }
                        override fun onStartTrackingTouch(s:SeekBar?){}
                        override fun onStopTrackingTouch(s:SeekBar?){}
                    })
                },LinearLayout.LayoutParams(-1,dp(48)))
                heading("SCREEN BRIGHTNESS")
                body.addView(SeekBar(this).apply {
                    max=100
                    progress=if(window.attributes.screenBrightness<0f)55 else (window.attributes.screenBrightness*100).toInt()
                    setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(s:SeekBar?,p:Int,user:Boolean){ if(user){val a=window.attributes;a.screenBrightness=p.coerceAtLeast(5)/100f;window.attributes=a} }
                        override fun onStartTrackingTouch(s:SeekBar?){}
                        override fun onStopTrackingTouch(s:SeekBar?){}
                    })
                },LinearLayout.LayoutParams(-1,dp(48)))
                heading("DEVICE SETTINGS")
                button("Wi-Fi settings") { startSystemSettings(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                button("Bluetooth settings") { startSystemSettings(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                button("Android sound settings") { startSystemSettings(Intent(Settings.ACTION_SOUND_SETTINGS)) }
                button("Display settings") { startSystemSettings(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
                button("Open Android Settings") { openSettings() }
            }
            "Profile" -> {
                heading("NOVUS VISION")
                body.addView(label("Atlas 3S · Personal app space",14f,white,true),LinearLayout.LayoutParams(-1,dp(40)))
                button("Android account settings") { startSystemSettings(Intent(Settings.ACTION_SYNC_SETTINGS)) }
                button("About Atlas 3S") { openSection("About Atlas 3S") }
            }
            "About Atlas 3S" -> {
                heading("NOVUS VISION · ATLAS 3S")
                body.addView(label("A lightweight app launcher inspired by Meta Quest Navigator.",14f,white),LinearLayout.LayoutParams(-1,dp(60)))
            }
            "More" -> {
                button("Refresh installed apps") { loadApps(); openSection("Library") }
                button("Android Settings") { openSettings() }
                button("About Atlas 3S") { openSection("About Atlas 3S") }
            }
        }
    }

    private fun showCustomPopup(title: String, builder: (LinearLayout, Dialog) -> Unit) {
        activePopup?.dismiss()
        val dialog = Dialog(this)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, dp(22).toFloat(), Color.rgb(54, 56, 68))
            setPadding(dp(18), dp(14), dp(18), dp(16))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(label(title, 15f, white, true), LinearLayout.LayoutParams(0, dp(34), 1f))
        val close = label("×", 24f, muted, true).apply {
            gravity = Gravity.CENTER
            setOnClickListener { dialog.dismiss() }
        }
        header.addView(close, LinearLayout.LayoutParams(dp(32), dp(32)))
        card.addView(header)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        card.addView(body)
        builder(body, dialog)
        dialog.setContentView(card)
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(true)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        dialog.window?.setDimAmount(0.58f)
        dialog.setOnDismissListener { if (activePopup === dialog) activePopup = null }
        dialog.show()
        dialog.window?.setLayout(
            minOf(dp(390), resources.displayMetrics.widthPixels - dp(36)),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        activePopup = dialog
    }

    private fun popupButton(text: String, onClick: () -> Unit): TextView =
        action(text, text, onClick).apply {
            gravity = Gravity.CENTER
            minHeight = dp(42)
        }

    private fun showSearch() = openSection("Search")

    private fun openLibrary() = openSection("Library")

    private fun showFilterMenu(anchor: View) = openSection("Sort and filter")

    private fun showMoreMenu(anchor: View) = openSection("More")

    private fun showProfilePanel() = openSection("Profile")

    private fun showPeoplePanel() = openSection("People")

    private fun showNotificationsPanel() = openSection("Notifications")

    private fun openStore() {
        try {
            val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://home")).setPackage("com.android.vending")
            if (market.resolveActivity(packageManager) != null) startActivity(market)
            else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store")))
        } catch (_: Exception) {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store"))) }
            catch (_: Exception) { Toast.makeText(this, "Google Play Store is not available", Toast.LENGTH_LONG).show() }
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

    private fun showQuickControls() = openSection("Quick controls")

    private fun updateStatus() {
        clock.text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val manager = getSystemService(BATTERY_SERVICE) as BatteryManager
        val percent = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        battery.text = percent.toString() + "%"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
