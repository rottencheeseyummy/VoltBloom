package id.voltbloom

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*

class MainActivity:Activity() {
    private val dark=0xff090a13.toInt()
    private val card=0xff181b2b.toInt()
    private val muted=0xffb6b9d1.toInt()
    private val accent get()=palettes[option("color")][0]
    private lateinit var art:BloomView
    private lateinit var title:TextView
    private lateinit var power:TextView
    private lateinit var preview:TextView
    private val refreshers=mutableListOf<()->Unit>()
    private var waiting=false
    private lateinit var testPower:TextView
    private val statusListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, k ->
        if(k=="enabled") power.post { refresh() }
    }
    private var level=0
    private val batteryListener=object:BroadcastReceiver(){
        override fun onReceive(ctx:Context,intent:Intent){
            level=intent.level()
            art.percent=level
        }
    }
    private fun panel(color:Int,edge:Int=0,r:Int=18)=GradientDrawable().apply {
        setColor(color);cornerRadius=dp(r).toFloat()
        if(edge!=0)setStroke(dp(2),edge)
    }
    private fun label(s:String,size:Int=14,bold:Boolean=false)=TextView(this).apply {
        text=s;textSize=size.toFloat();setTextColor(-1);gravity=Gravity.CENTER
        if(bold)typeface=Typeface.DEFAULT_BOLD
    }
    private fun stack()=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
    private fun LinearLayout.put(v:View,h:Int=-2,gap:Int=0) {
        addView(v,LinearLayout.LayoutParams(-1,if(h<0)h else dp(h)).apply { topMargin=dp(gap) })
    }
    private fun LinearLayout.section(s:String) {
        put(label(s,17,true).apply { gravity=Gravity.START },gap=21)
    }
    private fun choose(k:String,i:Int) {
        prefs.edit().putInt(k,i).apply()
        refresh()
    }
    private fun refresh() {
        art.motif=option("style");art.colors(option("color"));art.speed=option("speed")
        title.text=styles[art.motif].uppercase()
        title.setTextColor(accent)
        preview.background=panel(accent,r=30)
        preview.setTextColor(dark)
        testPower.visibility=if(PowerService.running) View.VISIBLE else View.GONE
        power.text=if(PowerService.running) "Aktif  •  Matikan pemantauan" else "Aktifkan saat dicas"
        power.setTextColor(accent);power.background=panel(card,accent,30)
        refreshers.forEach { it() }
    }
    private fun LinearLayout.options(key:String,items:List<String>) {
        val row=LinearLayout(this@MainActivity)
        put(row,48,10)
        items.forEachIndexed { i,s ->
            val v=label(s,14,true)
            row.addView(v,LinearLayout.LayoutParams(0,-1,1f).apply {
                if(i>0)marginStart=dp(6)
            })
            v.setOnClickListener { choose(key,i) }
            refreshers.add {
                val active=option(key)==i
                v.background=panel(if(active)accent else card,r=15)
                v.setTextColor(if(active)dark else muted)
                v.isSelected=active
            }
        }
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        waiting=savedInstanceState?.getBoolean("waiting") ?: false
        val scroll=ScrollView(this)
        scroll.setBackgroundColor(dark)
        scroll.setOnApplyWindowInsetsListener { v,insets ->
            v.setPadding(insets.systemWindowInsetLeft,insets.systemWindowInsetTop,
                insets.systemWindowInsetRight,insets.systemWindowInsetBottom)
            insets
        }
        setContentView(scroll)
        val content=stack()
        scroll.addView(content)
        with(content) {
            setPadding(dp(18),dp(16),dp(18),dp(34))
            put(label("VoltBloom",29,true).apply { gravity=Gravity.START })
            put(label("Studio animasi pengisian",14).apply {
                gravity=Gravity.START;setTextColor(muted)
            },gap=3)
            art=BloomView(this@MainActivity)
            title=label("",12,true).apply { letterSpacing=.18f }
            val hero=FrameLayout(this@MainActivity)
            hero.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xff17182d.toInt(),0xff050710.toInt())).apply { cornerRadius=dp(26).toFloat() }
            hero.clipToOutline=true
            hero.addView(art,FrameLayout.LayoutParams(-1,-1).apply {topMargin=dp(23);bottomMargin=dp(10)})
            hero.addView(title,FrameLayout.LayoutParams(-1,dp(40)))
            hero.setOnClickListener { demo() }
            put(hero,285,16)
            preview=label("▷   Pratinjau layar penuh",15,true)
            preview.setOnClickListener { demo() }
            put(preview,50,12)
            power=label("",15,true)
            power.setOnClickListener {
                if(PowerService.running) {
                    prefs.edit().putBoolean("enabled",false).apply()
                    stopService(Intent(this@MainActivity,PowerService::class.java))
                    power.postDelayed({ refresh() },300)
                } else if(Settings.canDrawOverlays(this@MainActivity)) enable()
                else AlertDialog.Builder(this@MainActivity)
                    .setTitle("Tampilkan saat dicas")
                    .setMessage("Izinkan VoltBloom tampil di atas aplikasi lain untuk memutar animasi saat charger tersambung. Ketuk animasi untuk menutupnya.")
                    .setNegativeButton("Batal",null)
                    .setPositiveButton("Buka pengaturan") { _,_ ->
                        waiting=true
                        try { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName"))) }
                        catch(_:ActivityNotFoundException) {
                            waiting=false
                            Toast.makeText(this@MainActivity,"Izin overlay tidak tersedia di perangkat ini",Toast.LENGTH_LONG).show()
                        }
                    }.show()
            }
            put(power,50,10)
            testPower=label("Uji tampilan saat dicas",15,true).apply {
                background=panel(card)
                setOnClickListener {
                    if(Settings.canDrawOverlays(this@MainActivity)) {
                        startForegroundService(Intent(this@MainActivity,PowerService::class.java).setAction(PowerService.TEST))
                    } else {
                        Toast.makeText(this@MainActivity,"Aktifkan kembali izin tampil di atas aplikasi lain",Toast.LENGTH_LONG).show()
                    }
                }
            }
            put(testPower,48,8)
            section("Gaya animasi")
            val strip=HorizontalScrollView(this@MainActivity).apply { isHorizontalScrollBarEnabled=false }
            val row=LinearLayout(this@MainActivity)
            strip.addView(row)
            put(strip,121,10)
            styles.forEachIndexed { i,name ->
                val tile=stack()
                val icon=BloomView(this@MainActivity,true).apply { motif=i;percent=58 }
                tile.put(icon,86)
                tile.put(label(name,13,true),25)
                tile.setOnClickListener { choose("style",i) }
                tile.contentDescription=name
                row.addView(tile,LinearLayout.LayoutParams(dp(98),dp(121)).apply { marginEnd=dp(9) })
                refreshers.add {
                    tile.isSelected=i==art.motif
                    tile.background=panel(card,if(tile.isSelected)accent else 0)
                    icon.colors(option("color"));icon.speed=art.speed
                }
            }
            strip.post { strip.scrollTo(dp(107)*art.motif,0) }
            section("Palet warna")
            val colors=LinearLayout(this@MainActivity)
            put(colors,48,10)
            palettes.forEachIndexed { i,pair ->
                val swatch=label("",20,true)
                colors.addView(swatch,LinearLayout.LayoutParams(0,-1,1f).apply { if(i>0)marginStart=dp(7) })
                swatch.contentDescription=listOf("Mint","Anggrek","Surya","Es","Persik","Limau")[i]
                swatch.setOnClickListener { choose("color",i) }
                refreshers.add {
                    swatch.isSelected=i==option("color")
                    swatch.text=if(swatch.isSelected)"✓" else ""
                    swatch.setTextColor(dark)
                    swatch.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,pair.toIntArray()).apply {
                        cornerRadius=dp(17).toFloat()
                        if(swatch.isSelected)setStroke(dp(2),-1)
                    }
                }
            }
            section("Kecepatan")
            options("speed",listOf("0,5×","1×","1,5×","2×"))
            section("Durasi")
            options("time",durations.map { "$it dtk" })
            put(label("Pilihan tersimpan otomatis. Jika animasi tidak muncul, coba tombol uji. Beberapa HP membatasi tampilan layar kunci dan aktivitas latar belakang.",13).apply {
                gravity=Gravity.START;setTextColor(muted)
            },gap=20)
            put(label("Ikon Wikipe-tan  ·  Kredit ilustrasi",13).apply {
                setTextColor(muted)
                setOnClickListener {
                    val credit=label("",15).apply {
                        setPadding(dp(22),dp(16),dp(22),dp(12))
                        text=android.text.Html.fromHtml(
                            "<a href='https://commons.wikimedia.org/wiki/File:Wikipe-tan_Avatar.png'>Wikipe-tan Avatar</a><br>SunRuikang dan Kasuga~enwiki<br><br>Ilustrasi asli dengan latar gradasi VoltBloom. Ikon ini menggunakan lisensi <a href='https://creativecommons.org/licenses/by-sa/4.0/'>CC BY-SA 4.0</a>.",
                            android.text.Html.FROM_HTML_MODE_COMPACT)
                        setLinkTextColor(accent)
                        movementMethod=android.text.method.LinkMovementMethod.getInstance()
                    }
                    AlertDialog.Builder(this@MainActivity).setTitle("Kredit ikon").setView(credit)
                        .setPositiveButton("Tutup",null).show()
                }
            },48,8)
        }
        refresh()
    }
    private fun demo() {
        val dialog=Dialog(this,android.R.style.Theme_Material_NoActionBar_Fullscreen)
        val view=Show(this,level,true)
        dialog.setContentView(view)
        view.setOnClickListener { dialog.dismiss() }
        dialog.show()
        view.postDelayed({ if(dialog.isShowing)dialog.dismiss() },durations[option("time")]*1000L)
    }
    private fun startMonitor() {
        if(!Settings.canDrawOverlays(this)) return
        startForegroundService(Intent(this,PowerService::class.java))
        power.postDelayed({ refresh() },300)
    }
    private fun enable() {
        if(Build.VERSION.SDK_INT>=33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED &&
            !prefs.getBoolean("notificationsAsked",false)) {
            prefs.edit().putBoolean("notificationsAsked",true).apply()
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),7)
        } else startMonitor()
    }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,results:IntArray) {
        super.onRequestPermissionsResult(code,permissions,results)
        if(code==7) startMonitor()
    }
    override fun onSaveInstanceState(outState:Bundle) {
        outState.putBoolean("waiting",waiting)
        super.onSaveInstanceState(outState)
    }
    override fun onResume() {
        super.onResume()
        if(waiting) {
            waiting=false
            if(Settings.canDrawOverlays(this)) enable()
        } else if(!Settings.canDrawOverlays(this)) {
            prefs.edit().putBoolean("enabled",false).apply()
            if(PowerService.running) stopService(Intent(this,PowerService::class.java))
        } else if(prefs.getBoolean("enabled",false) && !PowerService.running) {
            startMonitor()
        }
        refresh()
    }
    override fun onStart() {
        super.onStart()
        prefs.registerOnSharedPreferenceChangeListener(statusListener)
        registerReceiver(batteryListener,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }
    override fun onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(statusListener)
        unregisterReceiver(batteryListener)
        super.onStop()
    }
}
