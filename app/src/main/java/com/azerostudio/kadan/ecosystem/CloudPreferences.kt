package com.azerostudio.kadan.ecosystem

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.azerostudio.kadan.ui.theme.ThemeMode
import com.azerostudio.kadan.ui.theme.kadanDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONObject

/** Only explicit display mode and earned days travel. Never copy OS grants, alarms or freeze stock. */
internal class CloudPreferences(private val context:Context) {
    private val theme=stringPreferencesKey("theme_mode")
    private val days=stringPreferencesKey("streak_ledger_days")
    private val store get()=context.kadanDataStore
    private fun ledger(csv:String?)=csv.orEmpty().split(',').mapNotNull { it.toLongOrNull() }.toSortedSet()

    suspend fun rows():List<LocalRow>{
        val prefs=store.data.first()
        return buildList {
            for(day in ledger(prefs[days]))add(LocalRow("streak:$day",JSONObject().put("day",day)))
            prefs[theme]?.let{add(LocalRow("preference:theme",JSONObject().put("theme",ThemeMode.valueOf(it).name)))}
        }
    }

    suspend fun stage(state:JSONObject,kind:String,body:JSONObject?):String{
        if(body==null || body.length()!=1)throw InvalidSnapshot()
        val queue=state.optJSONObject("projection")?:JSONObject().also{state.put("projection",it)}
        return when(kind){
            "streak"->{
                val day=body.getLong("day")
                require(day in -25567L..2932896L && body.get("day").toString()==day.toString())
                "streak:$day".also{queue.put(it,day)}
            }
            "preference"->{
                val value=ThemeMode.valueOf(body.getString("theme")).name
                queue.put("before",store.data.first()[theme].orEmpty()).put("after",value)
                "preference:theme"
            }
            else->throw InvalidSnapshot()
        }
    }

    // Room commits the work intent with the cursor. Replaying after a crash is safe.
    suspend fun project(queue:JSONObject){
        store.edit { prefs->
            val merged=ledger(prefs[days])
            for(key in queue.fields())if(key.startsWith("streak:"))merged.add(queue.getLong(key))
            if(merged.isNotEmpty())prefs[days]=merged.joinToString(",")
            if(queue.has("after") && prefs[theme].orEmpty()==queue.getString("before"))
                prefs[theme]=queue.getString("after")
        }
    }
}
