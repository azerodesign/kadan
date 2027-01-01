package com.azerostudio.kadan.ecosystem

import java.time.LocalDate
import java.util.UUID

// Pure server reference model. No economy values or live seasons in the app.
internal enum class Direction { IGNITION, FROST, BLOOM, ECLIPSE }
internal enum class Track { FREE, ELITE }
internal enum class Effort { TASK_COMPLETED, FOCUS_FINISHED, CONSISTENCY }
internal enum class ItemKind { COSMETIC, SEASON_CARD, ACHIEVEMENT }
internal data class Item(val id:String, val kind:ItemKind, val assetId:String)
internal data class Reward(val id:String,val track:Track,val requiredXp:Long,val item:Item)
internal data class Rate(val xp:Long,val sparks:Long,val maxDaily:Int,val minimumSeconds:Long) {
    init { require(xp>=0 && sparks>=0 && maxDaily>0 && minimumSeconds>=0) }
}
internal data class Season(val id:String,val theme:Direction,val start:LocalDate,val endExclusive:LocalDate,
    val levels:List<Long>,val ranks:List<Long>,val rates:Map<Effort,Rate>,val rewards:List<Reward>,
    val restDays:Int,val version:Int=1) {
    init {
        require(version==1 && id.isNotBlank() && start<endExclusive && restDays>=0)
        for (curve in listOf(levels,ranks)) require(curve.firstOrNull()==0L && curve.zipWithNext().all { (a,b)->a<b })
        require(rewards.all{it.requiredXp>=0} && rewards.map{it.id}.distinct().size==rewards.size)
    }
    fun contains(day:LocalDate) = day>=start && day<endExclusive
}
internal data class Archive(val season:String,val xp:Long,val rank:Int,val days:Int)
internal data class Contributor(val subject:UUID,val verifiedUntil:LocalDate,val evidence:UUID)
internal data class BoardEntry(val alias:String,val seasonalXp:Long,val rank:Int)
internal data class Ledger(
    val subject:UUID,val season:String,val optedIn:Boolean=false,val elite:Boolean=false,
    val lifetimeXp:Long=0,val seasonalXp:Long=0,val sparks:Long=0,
    val days:Set<LocalDate> = emptySet(),val inventory:Set<Item> = emptySet(),
    val receipts:Set<UUID> = emptySet(),val sources:Set<UUID> = emptySet(),
    val claims:Set<Pair<String,String>> = emptySet(),val archive:List<Archive> = emptyList(),
    val counts:Map<Pair<LocalDate,Effort>,Int> = emptyMap(),val version:Int=1
) {
    fun level(config:Season)=config.levels.count { it<=lifetimeXp }
    fun rank(config:Season)=config.ranks.count { it<=seasonalXp }
    fun cards()=inventory.filter { it.kind==ItemKind.SEASON_CARD }
    fun streak(config:Season,today:LocalDate):Int {
        var cursor=today
        var remaining=config.restDays
        var count=0
        for(day in days.filter { it<=today }.sortedDescending()) {
            val gap=(cursor.toEpochDay()-day.toEpochDay()).coerceAtLeast(0)
            if(gap>remaining) break
            remaining-=gap.toInt()
            count++
            cursor=day.minusDays(1)
        }
        return count
    }
    fun rollover(current:Season,next:Season):Ledger {
        require(season==current.id && next.start>=current.endExclusive && next.id!=season && archive.none{it.season==next.id})
        return copy(season=next.id,seasonalXp=0,elite=false,days=emptySet(),counts=emptyMap(),
            archive=archive+Archive(season,seasonalXp,rank(current),days.size))
    }
}
internal data class VerifiedActivity(val owner:UUID,val event:UUID,val source:UUID,val day:LocalDate,
    val type:Effort,val seconds:Long)
internal interface Authority {
    // Lookup by authenticated principal and opaque event id. No client amounts.
    fun resolve(owner:UUID,event:UUID):VerifiedActivity?
    fun contributor(owner:UUID):Contributor?
}
internal interface LeagueService {
    suspend fun participate(enabled:Boolean)
    suspend fun award(receipt:UUID):Ledger
    suspend fun claim(season:String,reward:String):Ledger
    suspend fun board(season:String,cursor:String?):List<BoardEntry>
    suspend fun collection():Set<Item>
}
internal class Settlement(private val authority:Authority,private val config:Season) {
    fun award(account:Ledger,event:UUID,today:LocalDate):Ledger {
        if (!account.optedIn || account.version!=1 || event in account.receipts || !config.contains(today) ||
            account.season!=config.id) return account
        val proof=authority.resolve(account.subject,event) ?: return account
        if(proof.owner!=account.subject || proof.event!=event || proof.source in account.sources ||
            proof.day!=today) return account
        val rate=config.rates[proof.type] ?: return account
        val key=today to proof.type
        val n=account.counts[key] ?: 0
        if(n>=rate.maxDaily || proof.seconds<rate.minimumSeconds) return account
        if(proof.type==Effort.CONSISTENCY && (today !in account.days || n>0)) return account
        return account.copy(lifetimeXp=Math.addExact(account.lifetimeXp,rate.xp),
            seasonalXp=Math.addExact(account.seasonalXp,rate.xp),sparks=Math.addExact(account.sparks,rate.sparks),
            days=account.days+today,receipts=account.receipts+event,sources=account.sources+proof.source,
            counts=account.counts+(key to n+1))
    }
    fun claim(account:Ledger,id:String,day:LocalDate):Ledger {
        val reward=config.rewards.singleOrNull{it.id==id} ?: return account
        val key=config.id to id
        if (!account.optedIn || account.season!=config.id || !config.contains(day) || key in account.claims ||
            account.seasonalXp<reward.requiredXp || (reward.track==Track.ELITE && !account.elite)) return account
        return account.copy(claims=account.claims+key,inventory=account.inventory+reward.item)
    }
    fun verified(owner:UUID,day:LocalDate)=authority.contributor(owner)?.let {
        it.subject==owner && day<=it.verifiedUntil
    } ?: false
    fun board(entries:Map<Ledger,String>)=entries.filter { (a,alias) ->
        a.optedIn && a.season==config.id && alias.isNotBlank()
    }.map { (a,alias) -> BoardEntry(alias,a.seasonalXp,a.rank(config)) }
        .sortedWith(compareByDescending<BoardEntry>{ it.seasonalXp }.thenBy { it.alias })
}

// Planning contracts only. No rank is derived from the filename of an asset.
internal enum class RankIdentity { SPARK, EMBER, BLAZE, INFERNO, NOVA, ETERNAL }
internal data class ChallengeV1(val id:UUID,val season:String,val effort:Effort,
    val requiredCount:Int,val rewardId:String,val version:Int=1) {
    init {require(version==1 && season.isNotBlank() && requiredCount>0 && rewardId.isNotBlank())}
}
// Use an authoritative occurrence ID, never the delivery ID or revision of a sync message.
internal data class OccurrenceV1(val owner:UUID,val source:UUID,val occurrence:UUID,val effort:Effort){
    val ledgerKey get()="v1/$owner/$source/$occurrence/${effort.name}"
}
