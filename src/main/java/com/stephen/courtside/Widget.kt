package com.stephen.courtside

import android.content.Context
import android.graphics.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

// Same order as TEAMS
val CODES = ("ATL BOS BKN CHA CHI CLE DAL DEN DET GSW HOU IND LAC LAL MEM " +
    "MIA MIL MIN NOP NYK OKC ORL PHI PHX POR SAC SAS TOR UTA WAS").split(" ")
val COLORS = ("E03A3E 007A33 444444 00788C CE1141 860038 00538C 0E2240 C8102E 1D428A " +
    "CE1141 002D62 C8102E 552583 5D76A9 98002E 00471B 0C2340 0C2340 006BB6 " +
    "007AC1 0077C0 006BB6 1D1160 E03A3E 5A2D81 555555 CE1141 002B5C 002B5C").split(" ")

data class Side(val code: String, val score: Int, val quarters: List<Int>,
                val record: String, val rank: String)
data class Game(val left: Side, val right: Side, val status: String,
                val leader: String, val next: String)

// Sample numbers from your screenshot. Real data comes next.
// To preview a live game, change "FINAL" to "Q3 4:12".
fun sampleGame(team: String): Game {
    val mine = CODES.getOrElse(TEAMS.indexOf(team)) { "MIA" }
    val other = if (mine == "BOS") "MIA" else "BOS"
    return Game(
        Side(mine, 85, listOf(24, 17, 18, 26), "20 - 11", "3rd (East)"),
        Side(other, 131, listOf(31, 27, 33, 38), "23 - 8", "2nd (East)"),
        "FINAL",
        "J. TATUM - 30 pts 4 Rebs 9 ast",
        "NEXT  VS CHA: Mon, Dec 28 - 7:00 am PHT"
    )
}

fun logo(context: Context, code: String): Bitmap? = runCatching {
    val espn = mapOf("GSW" to "gs", "NYK" to "ny", "NOP" to "no",
        "SAS" to "sa", "UTA" to "utah", "WAS" to "wsh")[code] ?: code.lowercase()
    val file = File(context.cacheDir, "$espn.png")
    if (!file.exists()) {
        val conn = URL("https://a.espncdn.com/i/teamlogos/nba/500/$espn.png").openConnection()
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        val bytes = conn.getInputStream().use { it.readBytes() }
        file.writeBytes(bytes)
    }
    BitmapFactory.decodeFile(file.path)
}.getOrNull()

fun draw(context: Context, g: Game): Bitmap {
    val bmp = Bitmap.createBitmap(861, 378, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.scale(1.5f, 1.5f)
    c.translate(-6f, -8f)
    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val bebas = Typeface.createFromAsset(context.assets, "bebas.ttf")
    val white = Color.WHITE
    val gold = Color.parseColor("#FFB300")

    fun text(s: String, x: Float, y: Float, size: Float,
             color: Int = white, font: Typeface = Typeface.DEFAULT) {
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = color
        p.textSize = size
        p.typeface = font
        p.textAlign = Paint.Align.CENTER
        c.drawText(s, x, y, p)
    }
    fun teamColor(code: String): Int {
        val i = CODES.indexOf(code)
        return Color.parseColor("#" + COLORS[i])
    }

    p.shader = LinearGradient(6f, 8f, 580f, 260f,
        intArrayOf(teamColor(g.left.code), Color.BLACK, teamColor(g.right.code)),
        floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
    c.drawRoundRect(6f, 8f, 580f, 260f, 32f, 32f, p)

    p.shader = LinearGradient(141f, 54f, 444f, 222f,
        Color.parseColor("#363636"), Color.parseColor("#0C0C0C"), Shader.TileMode.CLAMP)
    c.drawRoundRect(141f, 54f, 444f, 222f, 12f, 12f, p)
    p.shader = null
    p.style = Paint.Style.STROKE
    p.color = Color.parseColor("#777777")
    c.drawRoundRect(141f, 54f, 444f, 222f, 12f, 12f, p)
    p.style = Paint.Style.FILL

    val live = g.status != "FINAL"
    if (!live) {
        val won = g.left.score > g.right.score
        p.color = if (won) Color.parseColor("#168A35") else Color.RED
        c.drawRoundRect(53f, 22f, 104f, 41f, 5f, 5f, p)
        text(if (won) "WIN" else "LOSS", 78.5f, 37f, 17f, font = bebas)
    }
    p.color = Color.parseColor("#33FFFFFF")
    c.drawCircle(531f, 35f, 18f, p)
    text("↻", 531f, 43f, 24f)

    fun scoreColor(a: Int, b: Int) = if (a > b) gold else white
    text(g.left.code, 211f, 83f, 22f, font = bebas)
    text(g.right.code, 374f, 85f, 22f, font = bebas)
    text(g.left.score.toString(), 211f, 137f, 56f,
        scoreColor(g.left.score, g.right.score), bebas)
    text(g.right.score.toString(), 376f, 137f, 56f,
        scoreColor(g.right.score, g.left.score), bebas)
    text(g.status, 293f, 129f, if (live) 24f else 30f, font = bebas)

    listOf(g.left to 171f, g.right to 187f).forEach { (side, y) ->
        text(side.code, 249f, y, 12f)
        side.quarters.forEachIndexed { i, q -> text("$q", 274f + i * 22f, y, 12f) }
    }
    text(g.leader, 293f, 211f, 12f)
    text(g.next, 293f, 244f, 13f)

    listOf(Triple(g.left, 71f, 113f), Triple(g.right, 524f, 122f)).forEach { (side, x, y) ->
        val image = logo(context, side.code)
        if (image != null) {
            c.drawBitmap(image, null, RectF(x - 44f, y - 44f, x + 44f, y + 44f), p)
        } else {
            text(side.code, x, y, 30f, font = bebas)
        }
        text(side.record, x, y + 60f, 13f)
        text(side.rank, x, y + 77f, 13f)
    }
    return bmp
}

class CourtsideWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        selectedTeam.value = prefs(context).getString("team", "") ?: ""
        provideContent {
            val team by selectedTeam.collectAsState()
            val bitmap by produceState<Bitmap?>(null, team) {
                value = withContext(Dispatchers.IO) { draw(context, sampleGame(team)) }
            }
            bitmap?.let {
                Image(
                    provider = ImageProvider(it),
                    contentDescription = "Courtside score",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize()
                        .clickable(actionStartActivity<MainActivity>())
                )
            }
        }
    }
}

class CourtsideReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CourtsideWidget()
}
