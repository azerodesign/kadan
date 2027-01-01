package com.azerostudio.kadan.ecosystem

import com.azerostudio.kadan.data.*
import org.json.JSONObject

internal fun Task.row()=LocalRow("task:$id",JSONObject().put("title",title).put("category",category)
    .put("notes",notes).put("dueDate",dueDate).put("dueTimeMinutes",dueTimeMinutes?:JSONObject.NULL)
    .put("isDone",isDone).put("isRecurring",isRecurring).put("createdAt",createdAt)
    .put("priority",priority).put("recurrence",recurrence).put("completedAt",completedAt)
    .put("reminderMode",reminderMode).put("reminderOffsetMinutes",reminderOffsetMinutes))

internal fun Note.row():LocalRow{
    // Never send paths or silently drop a photo from a cloud copy.
    if(imagePath.isNotBlank() || attachments.isNotBlank())throw AttachmentRequired()
    return LocalRow("note:$id",JSONObject().put("title",title).put("body",body).put("pinned",pinned)
        .put("createdAt",createdAt).put("updatedAt",updatedAt).put("colorIndex",colorIndex)
        .put("label",label).put("icon",icon).put("archived",archived).put("trashedAt",trashedAt)
        .put("reminderAt",reminderAt))
}
internal class AttachmentRequired:Exception()
internal fun CustomCategory.row()=LocalRow("category:$id",JSONObject().put("label",label)
    .put("icon",icon).put("createdAt",createdAt))

private fun JSONObject.time(name:String)=getLong(name).also{require(it in 0..253402300799999L)}
internal fun JSONObject.task(id:Long)=Task(id,getString("title"),getString("category"),getString("notes"),
    getLong("dueDate"),if(isNull("dueTimeMinutes"))null else getInt("dueTimeMinutes"),
    getBoolean("isDone"),getBoolean("isRecurring"),time("createdAt"),getInt("priority"),
    getString("recurrence"),time("completedAt"),getInt("reminderMode"),getInt("reminderOffsetMinutes")).also{
    require(it.title.isNotBlank() && it.dueDate in -25567L..2932896L &&
        (it.dueTimeMinutes==null || it.dueTimeMinutes in 0..1439) && it.priority in 0..2 &&
        it.reminderMode in 0..2 && it.reminderOffsetMinutes in 0..525600 &&
        Task.RECURRENCE_OPTIONS.any { option->option.first==it.recurrence })
    require(canonical(it.row().body)==canonical(this))
}
internal fun JSONObject.note(id:Long)=Note(id,getString("title"),getString("body"),getBoolean("pinned"),
    time("createdAt"),time("updatedAt"),getInt("colorIndex"),getString("label"),getString("icon"),
    getBoolean("archived"),time("trashedAt"),time("reminderAt")).also{
    require(it.title.isNotBlank() && canonical(it.row().body)==canonical(this))
}
internal fun JSONObject.category(id:Long)=CustomCategory(id,getString("label"),getString("icon"),time("createdAt")).also{
    require(it.label.isNotBlank() && canonical(it.row().body)==canonical(this))
}
