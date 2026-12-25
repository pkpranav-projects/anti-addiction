package dev.momentum.daily.core.platform

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import dev.momentum.domain.time.BootIdentityProvider
import dev.momentum.domain.time.MonotonicClock

class AndroidMonotonicClock : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
}

class AndroidBootIdentityProvider(private val context: Context) : BootIdentityProvider {
    override fun bootId(): String = runCatching {
        val count = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
        if (count >= 0) "boot-$count" else "boot-elapsed-${System.currentTimeMillis() - SystemClock.elapsedRealtime()}"
    }.getOrElse {
        "boot-fallback"
    }
}
