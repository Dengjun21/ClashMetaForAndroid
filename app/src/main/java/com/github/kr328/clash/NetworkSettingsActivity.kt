package com.github.kr328.clash

import com.github.kr328.clash.design.NetworkSettingsDesign
import com.github.kr328.clash.design.util.showExceptionToast
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.util.startClashService
import com.github.kr328.clash.util.stopClashService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext

class NetworkSettingsActivity : BaseActivity<NetworkSettingsDesign>() {
    override suspend fun main() {
        val service = ServiceStore(this)
        val design = NetworkSettingsDesign(
            this,
            uiStore,
            service,
            clashRunning,
        )

        setContentDesign(design)

        while (isActive) {
            select<Unit> {
                events.onReceive {
                    when (it) {
                        Event.ClashStart, Event.ClashStop, Event.ServiceRecreated ->
                            recreate()
                        else -> Unit
                    }
                }
                design.requests.onReceive {
                    when (it) {
                        NetworkSettingsDesign.Request.EditAccessControlPackages -> {
                            try {
                                val packages = design.requestAccessControlPackages(
                                    service.accessControlPackages
                                ) ?: return@onReceive

                                if (packages == service.accessControlPackages)
                                    return@onReceive

                                withContext(Dispatchers.IO) {
                                    service.accessControlPackages = packages

                                    if (clashRunning) {
                                        stopClashService()

                                        while (clashRunning) {
                                            delay(200)
                                        }

                                        startClashService()
                                    }
                                }
                            } catch (e: Exception) {
                                design.showExceptionToast(e)
                            }
                        }
                    }
                }
            }
        }
    }
}
