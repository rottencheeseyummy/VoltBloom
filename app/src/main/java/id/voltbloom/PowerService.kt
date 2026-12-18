package id.voltbloom

import android.app.*
import android.content.*
import android.graphics.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*

fun Intent.level():Int = (100*getIntExtra(BatteryManager.EXTRA_LEVEL,0) /
    getIntExtra(BatteryManager.EXTRA_SCALE,100).coerceAtLeast(1)).coerceIn(0,100)

fun Context.battery() = registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
fun Context.dp(n:Int) = (n*resources.displayMetrics.density).toInt()

class Show(ctx:Context, level:Int, preview:Boolean):FrameLayout(ctx) {
    val art=BloomView(ctx)
    init {
        setBackgroundColor(0xff050710.toInt())
        art.percent=level
        addView(art,LayoutParams(-1,-1).apply { setMargins(0,ctx.dp(56),0,ctx.dp(76)) })
        fun label(title:String,where:Int,color:Int) {
            addView(TextView(ctx).apply {
                text=title;gravity=Gravity.CENTER;textSize=13f;letterSpacing=.12f
                setTextColor(color)
            },LayoutParams(-1,ctx.dp(76),where))
        }
        label(if(preview)"PRATINJAU" else "DAYA TERSAMBUNG",Gravity.TOP,palettes[ctx.option("color")][0])
        label("Ketuk untuk menutup",Gravity.BOTTOM,0xffbbc0d4.toInt())
    }
}

class PowerService : Service() {
    companion object {
        var active: PowerService? = null
            private set
        val running get() = active != null
        const val TEST = "id.voltbloom.TEST"
    }

    private val handler = Handler(Looper.getMainLooper())
    private val session = ChargeSession()
    private var overlay: Show? = null
    private var activity: ChargingActivity? = null
    private var registered = false
    private var testing = false
    private var level = 0
    private val timeout = Runnable { hide() }
    private val expiry = Runnable { if (session.pending) hide() }
    private val unlocked get() = getSystemService(PowerManager::class.java).isInteractive &&
        !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private val overlayContext by lazy {
        if (Build.VERSION.SDK_INT >= 30) {
            val display = getSystemService(android.hardware.display.DisplayManager::class.java)
                .getDisplay(Display.DEFAULT_DISPLAY)
            createDisplayContext(display).createWindowContext(
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        } else this
    }

    private fun hide() {
        handler.removeCallbacks(timeout)
        handler.removeCallbacks(expiry)
        session.dismiss()
        val old = overlay
        overlay = null
        if (old != null && old.parent != null) {
            old.context.getSystemService(WindowManager::class.java).removeViewImmediate(old)
        }
        val screen = activity
        activity = null
        screen?.finish()
        testing = false
    }

    private fun visible() {
        session.visible()
        handler.removeCallbacks(expiry)
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, durations[option("time")] * 1000L)
    }

    fun attach(screen: ChargingActivity): Boolean {
        if (!session.pending || overlay != null || !Settings.canDrawOverlays(this)) return false
        activity = screen
        screen.render(level, testing) { hide() }
        visible()
        return true
    }

    fun detach(screen: ChargingActivity) {
        if (activity === screen) {
            activity = null
            hide()
        }
    }

    private fun present() {
        if (!session.pending || activity != null || overlay != null) return
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        if (unlocked) {
            try {
                val ctx = overlayContext
                val view = Show(ctx, level, testing)
                view.setOnClickListener { hide() }
                val params = WindowManager.LayoutParams(-1, -1,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                    PixelFormat.OPAQUE)
                ctx.getSystemService(WindowManager::class.java).addView(view, params)
                overlay = view
                visible()
                return
            } catch (e: RuntimeException) {
                android.util.Log.w("VoltBloom", "Overlay unavailable, using charging activity", e)
            }
        }
        // A normal overlay can be hidden by the keyguard. Never dismiss the keyguard.
        try {
            startActivity(Intent(this, ChargingActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS))
        } catch (e: RuntimeException) {
            android.util.Log.w("VoltBloom", "Charging activity unavailable", e)
        }
        // Some devices silently block background activity launches. Keep the event
        // until USER_PRESENT, with a limit so a stale animation won't show much later.
        handler.removeCallbacks(expiry)
        handler.postDelayed(expiry, 120_000L)
    }

    private fun power(plugged: Boolean, snapshot: Intent?) {
        if (snapshot != null) level = snapshot.level()
        when (session.power(plugged)) {
            ChargeSession.Action.SHOW -> {
                if (testing) {
                    hide()
                    session.test()
                }
                present()
            }
            ChargeSession.Action.HIDE -> hide()
            ChargeSession.Action.NONE -> Unit
        }
        overlay?.art?.percent = level
        activity?.update(level)
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (active !== this@PowerService) return
            if (!Settings.canDrawOverlays(context)) {
                stopSelf()
                return
            }
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> power(true, battery())
                Intent.ACTION_POWER_DISCONNECTED -> power(false, null)
                Intent.ACTION_BATTERY_CHANGED -> power(intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0, intent)
                Intent.ACTION_USER_PRESENT, Intent.ACTION_SCREEN_ON -> if (session.pending && unlocked) present()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("power","Animasi pengisian",NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this,1,Intent(this,PowerService::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)
        startForeground(7,Notification.Builder(this,"power").setSmallIcon(R.drawable.volt)
            .setContentTitle("VoltBloom aktif").setContentText("Pemantauan pengisian daya aktif")
            .setContentIntent(open).setOngoing(true)
            .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?,"Matikan",stop).build()).build())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop" || !Settings.canDrawOverlays(this)) {
            prefs.edit().putBoolean("enabled", false).apply()
            stopSelf()
            return START_NOT_STICKY
        }
        if (!registered) {
            active = this
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            val snapshot = registerReceiver(receiver, filter)
            registered = true
            prefs.edit().putBoolean("enabled", true).apply()
            if (snapshot != null) power(snapshot.getIntExtra(BatteryManager.EXTRA_PLUGGED,0) != 0, snapshot)
        }
        if (intent?.action == TEST) {
            hide()
            testing = true
            session.test()
            present()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        active = null
        if (registered) unregisterReceiver(receiver)
        hide()
        super.onDestroy()
    }
    override fun onBind(intent: Intent?) = null
}

class ChargingActivity : Activity() {
    private var content: Show? = null
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    override fun onResume() {
        super.onResume()
        if (content == null && PowerService.active?.attach(this) != true) finish()
    }
    fun render(level: Int, test: Boolean, close: () -> Unit) {
        val view = Show(this, level, test)
        content = view
        view.setOnClickListener { close() }
        setContentView(view)
    }
    fun update(level: Int) { content?.art?.percent = level }
    override fun onDestroy() {
        PowerService.active?.detach(this)
        super.onDestroy()
    }
}
