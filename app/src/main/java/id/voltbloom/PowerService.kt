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

class PowerService:Service() {
    companion object { var running=false; private set }
    private val wm by lazy { getSystemService(WindowManager::class.java) }
    private val handler=Handler(Looper.getMainLooper())
    private var show:Show?=null
    private var connected=false
    private val dismiss=Runnable { hide() }
    private fun hide() {
        handler.removeCallbacks(dismiss)
        show?.let { if(it.isAttachedToWindow || it.parent!=null) wm.removeViewImmediate(it) }
        show=null
    }
    private val receiver=object:BroadcastReceiver() {
        override fun onReceive(context:Context, intent:Intent) {
            if(!Settings.canDrawOverlays(context)) { stopSelf();return }
            val plugged=intent.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0
            if(!plugged) hide()
            else if(!connected) display(intent.level())
            show?.art?.percent=intent.level()
            connected=plugged
        }
    }
    private fun display(level:Int) {
        val content=Show(this,level,false)
        content.setOnClickListener { hide() }
        val params=WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,PixelFormat.OPAQUE)
        try {
            wm.addView(content,params)
            show=content
            handler.postDelayed(dismiss,durations[option("time")]*1000L)
        } catch(e:WindowManager.BadTokenException) { stopSelf() }
          catch(e:SecurityException) { stopSelf() }
    }
    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("power","Animasi pengisian",NotificationManager.IMPORTANCE_LOW))
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        val stop=PendingIntent.getService(this,1,Intent(this,PowerService::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)
        startForeground(7,Notification.Builder(this,"power").setSmallIcon(R.drawable.volt)
            .setContentTitle("VoltBloom aktif").setContentText("Menunggu sambungan daya")
            .setContentIntent(open).setOngoing(true)
            .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?,"Matikan",stop).build()).build())
        running=true
        connected=(battery()?.getIntExtra(BatteryManager.EXTRA_PLUGGED,0) ?: 0)!=0
        registerReceiver(receiver,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(intent?.action=="stop" || !Settings.canDrawOverlays(this))stopSelf()
        return START_STICKY
    }
    override fun onDestroy() {
        running=false
        unregisterReceiver(receiver)
        hide()
        super.onDestroy()
    }
    override fun onBind(intent:Intent?)=null
}
