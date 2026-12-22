package com.example.autorefresh

object RefreshState {
    @Volatile var isEnabled: Boolean = false
    @Volatile var intervalSeconds: Int = 3
    @Volatile var reloadCount: Int = 0
    @Volatile var lastChromeUrl: String = ""
    @Volatile var serviceInstance: ChromeRefreshAccessibilityService? = null
}
