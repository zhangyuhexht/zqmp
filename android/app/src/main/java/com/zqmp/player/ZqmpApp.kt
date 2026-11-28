package com.zqmp.player

import android.app.Application
import com.zqmp.player.data.Repo

class ZqmpApp : Application() {
  lateinit var repo: Repo
    private set

  override fun onCreate() {
    super.onCreate()
    repo = Repo(this)
  }
}