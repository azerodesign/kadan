package com.azerostudio.kadan.ecosystem

import java.time.Instant
import java.util.UUID

/** Dormant. IDs reference versioned assets, never downloaded code. */
internal data class SeasonalArtV1(
    val palette:String,val expressions:Set<String>,val costume:String?,
    val widget:String?,val island:String?,val banner:String?,val medalFrame:String?,
    val effects:Set<String>,val cards:Set<String>
)
internal data class SeasonPlanV1(
    val id:String,val direction:Direction,val opens:Instant,val closes:Instant,
    val challenges:List<ChallengeV1>,val tracks:Map<Track,List<Reward>>,
    val art:SeasonalArtV1
){
    init {
        require(id.isNotBlank() && closes>opens && challenges.all{it.season==id})
        require(tracks.all{(key,rewards)->rewards.all{it.track==key}})
    }
}
internal data class ThemeOwnershipV1(val owner:UUID,val seasonId:String,val assetVersion:Int,val earned:Instant)
internal data class SeasonResultV1(val owner:UUID,val seasonId:String,val seasonXp:Long,val archivedAt:Instant)
