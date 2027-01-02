package com.azerostudio.kadan.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.widget.Toast
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Package Manager owns the verified install copy even after our process exits. */
internal object InstallSession {
    private const val ACTION="com.azerostudio.kadan.UPDATE_STATUS"
    suspend fun stage(context:Context,uri:Uri,size:Long,digest:String) {
        val manager=context.packageManager.packageInstaller
        val params=PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(size)
            if(Build.VERSION.SDK_INT>=31)setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
        }
        val id=manager.createSession(params)
        try {
            manager.openSession(id).use { session ->
                session.openWrite("base.apk",0,size).use { output ->
                    requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                        val buffer=ByteArray(65536)
                        var count=0L
                        while(true){
                            currentCoroutineContext().ensureActive()
                            val n=input.read(buffer)
                            if(n<0)break
                            count+=n
                            require(count<=size)
                            output.write(buffer,0,n)
                        }
                        require(count==size)
                    }
                    session.fsync(output)
                }
                session.openRead("base.apk").use { UpdateFiles.verifyStream(it,size,digest) }
                val callback=PendingIntent.getBroadcast(context,id,
                    Intent(context,InstallResult::class.java).setAction(ACTION),
                    PendingIntent.FLAG_UPDATE_CURRENT or if(Build.VERSION.SDK_INT>=31)PendingIntent.FLAG_MUTABLE else 0)
                currentCoroutineContext().ensureActive()
                session.commit(callback.intentSender)
            }
        } catch(e:Exception){
            runCatching{manager.abandonSession(id)}
            throw e
        }
    }
}

class InstallResult: BroadcastReceiver(){
    @Suppress("DEPRECATION")
    override fun onReceive(context:Context,intent:Intent){
        val status=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE)
        if(status==PackageInstaller.STATUS_SUCCESS)return
        if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
            val prompt=intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
            if(prompt!=null && runCatching{context.startActivity(prompt.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}.isSuccess)return
        }
        val reason=when(status){
            PackageInstaller.STATUS_FAILURE_STORAGE->"Ruang penyimpanan tidak cukup."
            PackageInstaller.STATUS_FAILURE_ABORTED->"Pemasangan dibatalkan."
            PackageInstaller.STATUS_FAILURE_BLOCKED->"Periksa izin pemasangan Kadan."
            PackageInstaller.STATUS_FAILURE_INVALID->"Android menolak paket. Unduh ulang dari rilis resmi."
            else->"Buka installer lagi dari Pembaruan Kadan."
        }
        Toast.makeText(context,"$reason ($status)",Toast.LENGTH_LONG).show()
    }
}
