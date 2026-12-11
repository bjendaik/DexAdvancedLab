package com.dexadvanced.lab

import android.app.Application
import com.chargingdisplay.test.BypassRecoveryProvider
import com.dexadvanced.shizuku.PhoneScreenRecovery

class DexLabApplication : Application() {
    override fun onCreate() {
        CrashReport.install(this)
        super.onCreate()
        BypassRecoveryProvider.register()
        PhoneScreenRecovery.register()
    }
}
