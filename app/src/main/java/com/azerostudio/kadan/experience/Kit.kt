package com.azerostudio.kadan.experience

import android.view.animation.Interpolator
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.azerostudio.kadan.R
import com.azerostudio.kadan.ui.theme.*
import kotlin.math.*

internal enum class AssetKind {
    RANK, EXPRESSION, POSE, ACCESSORY, COSTUME, CARD, FRAME, REWARD, ACHIEVEMENT, LOADING, SOUND, WIDGET
}
internal data class Art(val id:String,val version:Int,val kind:AssetKind,val resource:Int,
    val variant:String,val themes:Set<ThemeMode>,val license:String,val fallback:String?=null) {
    init { require(id.isNotBlank() && version>0 && resource!=0 && license.isNotBlank()) }
}
internal class Registry(entries:List<Art>) {
    private val assets=entries.groupBy { it.id }
    fun resolve(id:String,variant:String,theme:ThemeMode):Art? {
        val seen=mutableSetOf<String>()
        var key=id
        while(seen.add(key)) {
            val candidates=assets[key].orEmpty().sortedByDescending { it.version }
            for (v in listOf(variant,"default")) candidates.firstOrNull { it.variant==v && theme in it.themes }?.let { return it }
            key=candidates.firstOrNull()?.fallback ?: return null
        }
        return null
    }
}
internal val kit by lazy {
    Registry(companionArt()+listOf(Art("kadan.loading",1,AssetKind.LOADING,R.drawable.kadan_logo_mark,"default",
        ThemeMode.entries.toSet(),"Kadan brand artwork · app use only")))
}
internal enum class Cue { IDLE, BLINK, BREATHE, REACT, FOCUS, COMPLETE, RANK_UP, SEASONAL, ACCESSORY }
internal data class Pose(val scale:Float=1f,val eye:Float=1f,val offset:Float=0f)
internal fun pose(cue:Cue,phase:Float,reduced:Boolean):Pose {
    if(reduced) return Pose()
    val wave=sin(phase.coerceIn(0f,1f)*PI).toFloat()
    return when(cue) {
        Cue.BLINK -> Pose(eye=1f-wave)
        Cue.FOCUS,Cue.BREATHE -> Pose(scale=1f+.025f*wave)
        Cue.REACT,Cue.COMPLETE,Cue.RANK_UP -> Pose(1f+.08f*wave,offset=-6f*wave)
        Cue.IDLE,Cue.SEASONAL,Cue.ACCESSORY -> Pose(offset=-2f*wave)
    }
}
internal val pillSpring=Interpolator { t ->
    if(t>=1f) 1f else (1f-exp(-6f*t)*(cos(7f*t)+6f/7f*sin(7f*t))).coerceAtLeast(0f)
}

@Composable
internal fun LoadingRows(label:String,rows:Int=2) {
    val context=LocalContext.current
    val palette=LocalAppearance.current
    val reduced=context.appearancePrefs().getBoolean("reduce",false) || !android.animation.ValueAnimator.areAnimatorsEnabled()
    val progress=remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if(!reduced) progress.animateTo(1f,infiniteRepeatable(tween(920),RepeatMode.Reverse))
    }
    val mark=kit.resolve("kadan.loading","default",if(palette.mono)ThemeMode.MONOCHROME else if(palette.light) ThemeMode.LIGHT else ThemeMode.DARK)
    Column(Modifier.fillMaxWidth().semantics { contentDescription=label; liveRegion=LiveRegionMode.Polite },
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        if(mark!=null) Icon(androidx.compose.ui.res.painterResource(mark.resource),null,Modifier.size(24.dp).graphicsLayer {
            val frame=pose(Cue.BREATHE,progress.value,reduced)
            scaleX=frame.scale;scaleY=frame.scale
        },tint=palette.Accent)
        repeat(rows) { i ->
            Box(Modifier.fillMaxWidth(if(i%2==0) .68f else .92f).height(if(i==0)26.dp else 16.dp)
                .graphicsLayer { alpha=if(reduced)1f else .55f+.45f*progress.value }
                .clip(RoundedCornerShape(10.dp)).background(palette.Elevated).drawBehind {
                    if (!reduced) {
                        val x = (progress.value * 1.6f - .3f) * size.width
                        drawRect(Brush.horizontalGradient(listOf(Color.Transparent,Color.White.copy(alpha=.09f),Color.Transparent),x-size.width*.3f,x+size.width*.3f))
                    }
                })
        }
    }
}
