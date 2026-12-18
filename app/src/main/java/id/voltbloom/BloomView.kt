package id.voltbloom

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import kotlin.math.*

val styles = listOf("Pulsar", "Saturnus", "Medusa", "Apollo", "Lotus", "Ombak", "Plasma", "Komet")
val palettes = listOf("#73FFCD:#518AFF", "#B99AFF:#FF65BB", "#FFCE73:#FF5548",
    "#71EDFF:#725BFF", "#FF95BC:#FF773D", "#DBFF76:#11D6B1").map {
    it.split(':').map(Color::parseColor)
}
val Context.prefs get() = getSharedPreferences("studio", Context.MODE_PRIVATE)
fun Context.option(k:String) = prefs.getInt(k, if(k=="speed" || k=="time") 1 else 0)
val durations = listOf(5, 10, 20, 30)

class BloomView(ctx:Context, private val mini:Boolean=false):View(ctx) {
    var motif = ctx.option("style")
    var speed = ctx.option("speed")
    var percent = 0
        set(v) { field=v; number="$v%" }
    private var number="0%"
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap=Paint.Cap.ROUND
        textAlign=Paint.Align.CENTER
        typeface=Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val path=Path()
    private var a=0
    private var b=0
    private lateinit var halo:Shader
    private lateinit var planet:Shader
    private lateinit var ring:Shader
    init { colors(ctx.option("color")) }
    fun colors(i:Int) {
        a=palettes[i][0]; b=palettes[i][1]
        halo=RadialGradient(0f,0f,159f, intArrayOf(alpha(b,85),alpha(a,30),alpha(a,0)),null,Shader.TileMode.CLAMP)
        planet=LinearGradient(-45f,-65f,38f,66f,a,b,Shader.TileMode.CLAMP)
        ring=SweepGradient(0f,0f,intArrayOf(a,b,a),null)
        invalidate()
    }
    private fun alpha(c:Int,n:Int)=(c and 0xffffff) or (n shl 24)
    private fun ink(c:Int,w:Float=0f,s:Shader?=null):Paint {
        p.shader=s; p.color=c; p.strokeWidth=w
        p.style=if(w==0f) Paint.Style.FILL else Paint.Style.STROKE
        return p
    }
    private val start=SystemClock.uptimeMillis()
    override fun onDraw(c:Canvas) {
        val t=(SystemClock.uptimeMillis()-start)*0.001f*(0.5f+speed*0.5f)
        val pulse=sin(t*3)
        val unit=min(width/295f,height/(if(mini) 274f else 338f))
        c.translate(width/2f,height/2f)
        c.scale(unit,unit)
        if(!mini) c.translate(0f,-26f)
        c.drawCircle(0f,0f,159f,ink(-1,0f,halo))
        for(i in 0 until if(mini) 12 else 55) {
            val y=((i*89+t*(15+i%6*5))%460)-230
            c.drawCircle((i*137%400-200).toFloat(),if(motif==3)y else -y,
                0.7f+i%3*0.32f,ink(alpha(a,90+(68*sin(t+i)).toInt())))
        }
        c.save()
        when(motif) {
            0 -> {
                c.rotate(t*30)
                for(i in 0..6) {
                    val r=68+i*6f+3*pulse
                    c.drawArc(-r,-r,r,r,i*47f-t*i*13,175f+80*sin(t+i),false,ink(-1,if(i%3==0)3f else 1f,ring))
                }
                c.rotate(-t*30)
                c.scale(1+pulse*.08f,1+pulse*.08f)
                path.rewind(); path.moveTo(12f,-45f);path.lineTo(-30f,5f);path.lineTo(-5f,5f)
                path.lineTo(-13f,45f);path.lineTo(31f,-9f);path.lineTo(5f,-9f);path.close()
                c.drawPath(path,ink(-1,0f,planet))
            }
            1 -> {
                c.rotate(-20f+6*pulse)
                c.drawOval(-122f,-28f,122f,28f,ink(b,5f))
                c.drawCircle(0f,0f,71f,ink(-1,0f,planet))
                c.save()
                path.rewind();path.addCircle(0f,0f,71f,Path.Direction.CW);c.clipPath(path)
                for(i in -4..4) {
                    val y=i*18f+5*sin(t+i)
                    c.drawArc(-90f,y-40,90f,y+8,0f,180f,false,ink(alpha(-1,47),9f))
                }
                c.restore()
                c.drawArc(-122f,-28f,122f,28f,0f,180f,false,ink(a,6f))
                c.drawCircle(122*cos(t),28*sin(t),7f,ink(-1))
            }
            2 -> {
                c.translate(0f,-18f+10*pulse)
                for(i in -4..4) {
                    path.rewind()
                    for(j in 0..44) {
                        val x=i*13f+sin(j*.22f-t*4+i)*j*.38f
                        val y=j*(2.7f-abs(i)*.27f)
                        if(j==0) path.moveTo(x,y) else path.lineTo(x,y)
                    }
                    c.drawPath(path,ink(if(i%2==0)a else b,3f))
                }
                val r=71+5*pulse
                c.drawArc(-r,-75f,r,74f,180f,180f,true,ink(-1,0f,planet))
                for(i in -3..3)c.drawCircle(i*r/3.5f,0f,r/7,ink(b))
                for(i in -1..1 step 2)c.drawCircle(i*21f,-23f,5f,ink(0xff141532.toInt()))
                c.drawArc(-9f,-24f,9f,-12f,10f,160f,false,ink(-1,2f))
            }
            3 -> {
                c.translate(8*sin(t),5*pulse);c.rotate(24+7*sin(t))
                for(i in 0..3)c.drawOval(-18f+i*4,22f,18f-i*4,104f-i*11+12*sin(t*14),ink(if(i<2)b else a))
                path.rewind();path.moveTo(-55f,53f);path.lineTo(0f,-34f);path.lineTo(55f,53f);path.lineTo(0f,28f);path.close()
                c.drawPath(path,ink(b))
                path.rewind();path.moveTo(0f,-99f);path.quadTo(50f,-52f,24f,33f);path.lineTo(-24f,33f);path.quadTo(-50f,-52f,0f,-99f)
                c.drawPath(path,ink(-1,0f,planet))
                c.drawCircle(0f,-27f,18f,ink(-1));c.drawCircle(0f,-27f,13f,ink(0xff23214c.toInt()))
                c.drawCircle(-4f,-31f,4f,ink(a))
            }
            4 -> {
                c.rotate(t*12)
                for(i in 0..17) {
                    val r=96+14*pulse
                    c.drawOval(-24f,-r,24f,0f,ink(alpha(if(i%2==0)a else b,40)))
                    c.drawOval(-24f,-r,24f,0f,ink(if(i%2==0)a else b,1.2f))
                    c.rotate(20f)
                }
                c.drawCircle(0f,0f,17+3*pulse,ink(-1))
            }
            5 -> {
                c.drawCircle(0f,0f,96f,ink(-1,3f,ring))
                path.rewind();path.addCircle(0f,0f,90f,Path.Direction.CW);c.clipPath(path)
                for(i in 0..2) {
                    path.rewind();path.moveTo(-95f,100f)
                    for(x in -95..95 step 2)path.lineTo(x.toFloat(),77-percent*1.54f+10*sin(t*(i+2)+x*.05f+i)+i*7)
                    path.lineTo(95f,100f);path.close()
                    c.drawPath(path,ink(alpha(if(i==0)a else b,155)))
                }
                for(i in 1..12)c.drawCircle(70*sin(i*7f),90-(t*35+i*31)%180,2f+i%5,ink(alpha(-1,150),1f))
            }
            6 -> {
                for(i in 0..11) {
                    path.rewind()
                    for(j in 0..180) {
                        val u=j*.034907f
                        val r=80+16*sin(u*5+t*3+i*.28f)+10*sin(u*3-t*2+i*.4f)
                        if(j==0)path.moveTo(r,0f) else path.lineTo(r*cos(u),r*sin(u))
                    }
                    c.drawPath(path,ink(alpha(if(i<6)a else b,171),1.4f))
                }
                c.drawCircle(0f,0f,25+6*pulse,ink(-1,0f,planet))
            }
            else -> {
                c.rotate(t*67)
                for(i in 0..4) {
                    c.rotate(72f)
                    for(j in 0..45) {
                        val u=j*.029f
                        val r=96-j*1.6f+9*pulse
                        c.drawCircle(r*cos(u),-r*sin(u),7f-j*.145f,ink(alpha(if(i%2==0)a else b,255-j*5)))
                    }
                    c.drawCircle(96+9*pulse,0f,4f,ink(-1))
                }
            }
        }
        c.restore()
        if(!mini) {
            p.textSize=40f
            c.drawText(number,0f,164f,ink(-1))
        }
        if(isShown && windowVisibility==VISIBLE) {
            if(mini)postInvalidateDelayed(85) else postInvalidateOnAnimation()
        }
    }
}
