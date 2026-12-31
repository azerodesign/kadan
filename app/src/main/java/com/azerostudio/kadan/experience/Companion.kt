package com.azerostudio.kadan.experience

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.azerostudio.kadan.R
import com.azerostudio.kadan.ui.theme.*
import kotlinx.coroutines.delay

internal enum class Mood(val label:String,val asset:String,val res:Int) {
    CALM("Santai","expression.calm",R.drawable.kit_mascot_expression_calm),
    HAPPY("Senang","expression.happy",R.drawable.kit_mascot_expression_happy),
    EXCITED("Antusias","expression.excited",R.drawable.kit_mascot_expression_excited),
    SLEEPY("Mengantuk","expression.sleepy",R.drawable.kit_mascot_expression_sleepy),
    WORK("Bekerja","pose.working",R.drawable.kit_mascot_pose_working),
    STUDY("Belajar","pose.studying",R.drawable.kit_mascot_pose_studying),
    FOCUS("Fokus","pose.focused",R.drawable.kit_mascot_pose_focused),
    TARGET("Merayakan","pose.celebrating",R.drawable.kit_mascot_pose_celebrating),
    REST("Istirahat","pose.resting",R.drawable.kit_mascot_pose_resting),
    SIT("Duduk","pose.sitting",R.drawable.kit_mascot_pose_sitting)
}

internal data class Mount(val x:Float,val y:Float,val scale:Float)
internal val capAnchors=mapOf(Mood.CALM to Mount(.50f,.32f,.59f),Mood.HAPPY to Mount(.50f,.32f,.59f))
private const val capId="mascot.accessory.cap"
private const val credit="Kadan · owner Experience Kit v1"
internal fun companionArt()=Mood.entries.map {
    Art("mascot."+it.asset,1,if(it.asset.startsWith("pose"))AssetKind.POSE else AssetKind.EXPRESSION,
        it.res,"default",ThemeMode.entries.toSet(),credit,if(it==Mood.CALM)null else "mascot.expression.calm")
} + Art(capId,1,AssetKind.ACCESSORY,R.drawable.kit_mascot_accessory_cap,"default",ThemeMode.entries.toSet(),credit)

internal fun shouldAnimate(visible:Boolean,started:Boolean,reduced:Boolean)=visible && started && !reduced

@Composable
internal fun CompanionView(mood:Mood,modifier:Modifier=Modifier,reduce:Boolean=false,cap:Boolean=false) {
    val context=LocalContext.current
    val owner=LocalLifecycleOwner.current
    val palette=LocalAppearance.current
    val mode=if(palette.mono)ThemeMode.MONOCHROME else if(palette.light)ThemeMode.LIGHT else ThemeMode.DARK
    var visible by remember { mutableStateOf(false) }
    var started by remember(owner){mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))}
    DisposableEffect(owner) {
        val observer=LifecycleEventObserver { _,_ -> started=owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val active=shouldAnimate(visible,started,reduce || !android.animation.ValueAnimator.areAnimatorsEnabled() ||
        context.appearancePrefs().getBoolean("reduce",false))
    val phase=remember { Animatable(0f) }
    var blink by remember(mood){mutableStateOf(false)}
    LaunchedEffect(active,mood) {
        if(!active) { blink=false;phase.snapTo(0f);return@LaunchedEffect }
        phase.snapTo(if(mood in listOf(Mood.TARGET,Mood.HAPPY)) -2f else -.7f)
        phase.animateTo(0f,spring(dampingRatio=.48f,stiffness=260f))
        // Occasional short gestures, with no animation work during idle gaps.
        while(true) {
            delay((3200L..6700L).random())
            phase.animateTo(1f,tween(780))
            if(mood==Mood.CALM) { blink=true;delay(125);blink=false }
            phase.animateTo(0f,tween(970))
        }
    }
    val expression=if(blink)Mood.HAPPY else mood
    val picture=remember(expression,mode){kit.resolve("mascot."+expression.asset,"default",mode)} ?: return
    Box(modifier.onGloballyPositioned { visible=it.isAttached && !it.boundsInWindow().isEmpty }
        .graphicsLayer {
            val p=if(active)phase.value else 0f
            scaleX=1f+.024f*p;scaleY=scaleX
            translationY=-size.height*.022f*p
            rotationZ=1.45f*p
        },contentAlignment=Alignment.Center) {
        Image(painterResource(picture.resource),"Ember · "+mood.label,Modifier.fillMaxSize(),colorFilter=palette.artFilter)
        val anchor=capAnchors[mood]
        val accessory=if(cap && anchor!=null)kit.resolve(capId,"default",mode) else null
        if(anchor!=null && accessory!=null) Image(painterResource(accessory.resource),null,Modifier.fillMaxSize()
            .graphicsLayer {
                scaleX=anchor.scale;scaleY=anchor.scale
                translationX=(anchor.x-.5f)*size.width
                translationY=(anchor.y-.5f-(.74f-.5f)*anchor.scale)*size.height
            },colorFilter=palette.artFilter)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompanionPreview(reduce:Boolean) {
    var mood by remember { mutableStateOf(Mood.CALM) }
    var cap by remember { mutableStateOf(false) }
    Surface(shape=MaterialTheme.shapes.large,color=MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Ekspresi Ember",style=MaterialTheme.typography.titleLarge)
            CompanionView(mood,Modifier.align(Alignment.CenterHorizontally).padding(top=20.dp).size(148.dp),reduce,cap)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Mood.entries.forEach { option ->
                    FilterChip(mood==option,{mood=option},{Text(option.label)})
                }
            }
            if(mood in capAnchors) FilterChip(cap,{cap=!cap},{Text("Topi")})
        }
    }
}
