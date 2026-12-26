package com.stephen.courtside

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

val TEAMS = listOf(
    "Atlanta Hawks", "Boston Celtics", "Brooklyn Nets", "Charlotte Hornets",
    "Chicago Bulls", "Cleveland Cavaliers", "Dallas Mavericks", "Denver Nuggets",
    "Detroit Pistons", "Golden State Warriors", "Houston Rockets", "Indiana Pacers",
    "LA Clippers", "Los Angeles Lakers", "Memphis Grizzlies", "Miami Heat",
    "Milwaukee Bucks", "Minnesota Timberwolves", "New Orleans Pelicans",
    "New York Knicks", "Oklahoma City Thunder", "Orlando Magic",
    "Philadelphia 76ers", "Phoenix Suns", "Portland Trail Blazers",
    "Sacramento Kings", "San Antonio Spurs", "Toronto Raptors", "Utah Jazz",
    "Washington Wizards"
)

val selectedTeam = MutableStateFlow("")

fun prefs(context: Context) =
    context.getSharedPreferences("courtside", Context.MODE_PRIVATE)

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val list = ListView(this)
        list.fitsSystemWindows = true
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, TEAMS)
        list.setOnItemClickListener { _, _, position, _ ->
            val team = TEAMS[position]
            prefs(this).edit().putString("team", team).apply()
            selectedTeam.value = team
            MainScope().launch { CourtsideWidget().updateAll(applicationContext) }
            Toast.makeText(this, "$team selected", Toast.LENGTH_SHORT).show()
        }
        setContentView(list)
    }
}

class CourtsideWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        selectedTeam.value = prefs(context).getString("team", "") ?: ""
        provideContent {
            val team by selectedTeam.collectAsState()
            val white = ColorProvider(Color.White)
            Column(
                modifier = GlanceModifier.fillMaxSize()
                    .background(Color(0xFF17408B))
                    .padding(16.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    team.ifEmpty { "Tap to pick a team" },
                    style = TextStyle(color = white, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                )
                Text("Courtside", style = TextStyle(color = white, fontSize = 12.sp))
            }
        }
    }
}

class CourtsideReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CourtsideWidget()
}
