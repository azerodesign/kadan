package com.azerostudio.kadan.ember

import com.azerostudio.kadan.data.KadanDatabase
import com.azerostudio.kadan.data.TaskRepository
import com.azerostudio.kadan.ui.theme.ThemeMode
import com.azerostudio.kadan.ui.theme.ThemePreferences
import com.facebook.react.BaseReactPackage
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.model.ReactModuleInfo
import com.facebook.react.module.model.ReactModuleInfoProvider
import java.time.LocalDate
import java.time.LocalTime
import com.azerostudio.kadan.ui.KadanViewModel
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class KadanTasksModule(context: ReactApplicationContext) : NativeKadanTasksSpec(context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repository by lazy { TaskRepository(KadanDatabase.get(context).taskDao()) }

    override fun getSnapshot(promise: Promise) {
        scope.launch {
            try {
                val tasks = repository.getAll()
                val rows = Arguments.createArray()
                for (task in tasks) {
                    rows.pushMap(Arguments.createMap().apply {
                        putString("id", task.id.toString())
                        putString("title", task.title)
                        putString("category", task.category)
                        val date = LocalDate.ofEpochDay(task.dueDate)
                        putString("date", date.format(DATE))
                        putString("dateKey", date.toString())
                        val minutes = task.dueTimeMinutes
                        putString("time", minutes?.let {
                            LocalTime.of(it / 60, it % 60).format(TIME) + " WIB"
                        })
                        putBoolean("completed", task.isDone)
                    })
                }
                promise.resolve(Arguments.createMap().apply {
                    putArray("rows", rows)
                    putInt("completed", tasks.count { it.isDone })
                    putInt("total", tasks.size)
                    putString("todayKey", LocalDate.now(KadanViewModel.ZONE).toString())
                })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                promise.reject("E_TASK_SNAPSHOT", "Daftar tugas belum bisa dibuka.", failure)
            }
        }
    }

    override fun openNativeRoute(route: String, taskId: String?, promise: Promise) {
        val activity = reactApplicationContext.currentActivity as? EmberTasksActivity
        if (activity == null) {
            promise.reject("E_EMBER_ROUTE", "Layar Kadan belum siap.")
            return
        }
        activity.returnRoute(route, taskId) { opened ->
            if (opened) promise.resolve(null)
            else promise.reject("E_EMBER_ROUTE", "Tujuan Kadan tidak tersedia.")
        }
    }

    override fun setThemeMode(mode: String, promise: Promise) {
        val selected = ThemeMode.entries.firstOrNull { it.name == mode }
        if (selected == null) {
            promise.reject("E_EMBER_APPEARANCE", "Tema tidak tersedia.")
            return
        }
        saveAppearance(promise) {
            ThemePreferences.setThemeMode(reactApplicationContext, selected)
            withContext(Dispatchers.Main) {
                (reactApplicationContext.currentActivity as? EmberTasksActivity)?.updateThemeMode(selected)
            }
        }
    }

    override fun setReduceMotion(enabled: Boolean, promise: Promise) {
        saveAppearance(promise) {
            ThemePreferences.setReduceMotion(reactApplicationContext, enabled)
            withContext(Dispatchers.Main) {
                (reactApplicationContext.currentActivity as? EmberTasksActivity)?.updateReduceMotion(enabled)
            }
        }
    }

    private fun saveAppearance(promise: Promise, save: suspend () -> Unit) {
        scope.launch {
            try {
                save()
                promise.resolve(null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                promise.reject("E_EMBER_APPEARANCE", "Pengaturan belum bisa disimpan.", failure)
            }
        }
    }

    override fun invalidate() {
        scope.cancel()
        super.invalidate()
    }

    private companion object {
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.forLanguageTag("id-ID"))
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH.mm", Locale.ROOT)
    }
}

internal class KadanTasksPackage : BaseReactPackage() {
    override fun getModule(name: String, reactContext: ReactApplicationContext): NativeModule? =
        if (name == NativeKadanTasksSpec.NAME) KadanTasksModule(reactContext) else null

    override fun getReactModuleInfoProvider() = ReactModuleInfoProvider {
        val name = NativeKadanTasksSpec.NAME
        mapOf(name to ReactModuleInfo(name, KadanTasksModule::class.java.name, false, false, false, true))
    }
}
