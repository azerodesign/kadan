package com.azerostudio.kadan.ecosystem

import java.time.Instant
import java.util.UUID

/** Only the private identity client may be enabled in this snapshot. */
internal object Features {
    val accounts = com.azerostudio.kadan.BuildConfig.IDENTITY_ENABLED
    val sync = com.azerostudio.kadan.BuildConfig.ECOSYSTEM_ENABLED && accounts
    const val publicProfiles = false
    const val league = false
    const val rewards = false
    const val wireVersion = 1
}
internal data class Identity(val account: UUID, val device: UUID)
internal data class Profile(val account: UUID, val alias: String, val revision: Long)
internal sealed interface Session {
    data object Guest: Session
    data class SignedIn(val principal: Identity,val expires: Instant): Session
    data object Expired: Session
}
internal interface AccountGateway {
    suspend fun session(): Session
    suspend fun authenticate(oneTimeCode:String): Session
    suspend fun refresh(): Session
    suspend fun profile(): Profile
    suspend fun signOut(allDevices:Boolean)
    suspend fun exportArchive(destination:java.io.OutputStream)
    suspend fun delete(reauthentication:String,requestId:UUID)
}
internal data class Change(val id:UUID,val baseRevision:Long,val tombstone:Boolean,val encryptedPayload:ByteArray)
internal data class SyncPage(val cursor:String,val accepted:Set<UUID>,val conflicts:Set<UUID>,val changes:List<Change>)
internal interface OptionalSync {
    suspend fun exchange(request:UUID, priorCursor:String?, pending:List<Change>): SyncPage
}
internal fun maySync(session:Session,consent:Boolean,now:Instant) =
    Features.accounts && Features.sync && consent && session is Session.SignedIn && now < session.expires
