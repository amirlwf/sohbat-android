package ir.sohbat.app

import android.app.Application

class SohBatApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SohBatLog.init(this)
        SohBatLog.log("app_start", "version=0.1")
    }
}
