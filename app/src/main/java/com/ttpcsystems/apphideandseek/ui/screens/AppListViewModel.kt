package com.ttpcsystems.apphideandseek.ui.screens

import android.app.Application
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.app.usage.UsageStatsManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ttpcsystems.apphideandseek.DeviceAdminReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppItem(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val isInitiallyHidden: Boolean,
    var isSelected: Boolean,
    val icon: Drawable? = null
)

data class AppListState(
    val apps: List<AppItem> = emptyList(),
    val hiddenApps: List<AppItem> = emptyList(),
    val searchQuery: String = "",
    val excludeSystemApps: Boolean = true,
    val showOnlyHidden: Boolean = false,
    val gracePeriodSeconds: Int = 20,
    val isLoading: Boolean = false,
    val isApplyEnabled: Boolean = false,
    val isDeviceAdmin: Boolean = false
)

class AppListViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(AppListState())
    val state: StateFlow<AppListState> = _state
    
    private val dpm = application.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent = ComponentName(application, DeviceAdminReceiver::class.java)
    private val pm = application.packageManager
    private val usageStatsManager = application.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private val currentPackageName = application.packageName
    private val prefs = application.getSharedPreferences("settings", Context.MODE_PRIVATE)

    init {
        val savedGracePeriod = prefs.getInt("grace_period", 20)
        _state.value = _state.value.copy(gracePeriodSeconds = savedGracePeriod)
        checkAdminStatus()
        loadApps()
    }

    private fun checkAdminStatus() {
        _state.value = _state.value.copy(isDeviceAdmin = dpm.isAdminActive(adminComponent))
    }

    fun loadApps() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val installedApps = pm.getInstalledApplications(PackageManager.MATCH_UNINSTALLED_PACKAGES or PackageManager.MATCH_DISABLED_COMPONENTS)
            
            val appItems = installedApps
                .filter { it.packageName != currentPackageName } // Exclude this app
                .map { info ->
                val isHidden = try {
                    dpm.isApplicationHidden(adminComponent, info.packageName)
                } catch (e: SecurityException) {
                    false
                }
                
                AppItem(
                    packageName = info.packageName,
                    label = info.loadLabel(pm).toString(),
                    isSystemApp = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    isInitiallyHidden = isHidden,
                    isSelected = isHidden,
                    icon = info.loadIcon(pm)
                )
            }.sortedBy { it.label }

            val hiddenApps = appItems.filter { it.isInitiallyHidden }

            _state.value = _state.value.copy(
                apps = appItems,
                hiddenApps = hiddenApps,
                isLoading = false
            )
            updateApplyButtonState()
        }
    }

    fun updateSearchQuery(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
    }

    fun toggleShowOnlyHidden(show: Boolean) {
        _state.value = _state.value.copy(showOnlyHidden = show)
    }

    fun setGracePeriod(seconds: Int) {
        _state.value = _state.value.copy(gracePeriodSeconds = seconds)
        prefs.edit().putInt("grace_period", seconds).apply()
    }

    fun unhideAllApps() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val currentHidden = _state.value.apps.filter { it.isInitiallyHidden }
            for (app in currentHidden) {
                try {
                    dpm.setApplicationHidden(adminComponent, app.packageName, false)
                } catch (e: SecurityException) {}
            }
            loadApps()
        }
    }

    fun launchApp(packageName: String) {
        viewModelScope.launch {
            val isHidden = dpm.isApplicationHidden(adminComponent, packageName)
            if (isHidden) {
                // Temporarily unhide to launch
                dpm.setApplicationHidden(adminComponent, packageName, false)
            }

            val launchIntent = pm.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                getApplication<Application>().startActivity(launchIntent.apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                
                if (isHidden) {
                    monitorAndRehide(packageName)
                }
            } else if (isHidden) {
                // If we couldn't get launch intent, rehide immediately
                dpm.setApplicationHidden(adminComponent, packageName, true)
            }
        }
    }

    private suspend fun monitorAndRehide(packageName: String) {
        withContext(Dispatchers.IO) {
            // Wait for app to become active
            var appStarted = false
            val startTime = System.currentTimeMillis()
            val detectTimeout = 10000L 

            while (System.currentTimeMillis() - startTime < detectTimeout && !appStarted && isActive) {
                if (isAppInForeground(packageName)) {
                    appStarted = true
                }
                kotlinx.coroutines.delay(500)
            }

            // Continuous monitoring loop
            while (isActive) {
                if (isAppInForeground(packageName)) {
                    // App is in foreground, keep loop going
                    kotlinx.coroutines.delay(1000)
                } else {
                    // App left foreground, start grace period
                    val gracePeriodMs = _state.value.gracePeriodSeconds * 1000L
                    val graceStart = System.currentTimeMillis()
                    var reentered = false
                    
                    while (System.currentTimeMillis() - graceStart < gracePeriodMs && isActive) {
                        if (isAppInForeground(packageName)) {
                            reentered = true
                            break
                        }
                        kotlinx.coroutines.delay(1000)
                    }
                    
                    if (!reentered) {
                        // Truly finished/left
                        break
                    }
                }
            }

            // Double check it's not currently in foreground before hiding
            if (!isAppInForeground(packageName)) {
                dpm.setApplicationHidden(adminComponent, packageName, true)
                loadApps()
            }
        }
    }

    private fun isAppInForeground(packageName: String): Boolean {
        val time = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            time - 3000,
            time
        )
        if (stats != null) {
            val sortedStats = stats.sortedByDescending { it.lastTimeUsed }
            if (sortedStats.isNotEmpty()) {
                return sortedStats[0].packageName == packageName
            }
        }
        return false
    }

    fun toggleExcludeSystemApps(exclude: Boolean) {
        _state.value = _state.value.copy(excludeSystemApps = exclude)
    }

    fun toggleAppSelection(packageName: String) {
        val currentApps = _state.value.apps.map {
            if (it.packageName == packageName) {
                it.copy(isSelected = !it.isSelected)
            } else {
                it
            }
        }
        _state.value = _state.value.copy(apps = currentApps)
        updateApplyButtonState()
    }

    private fun updateApplyButtonState() {
        val hasChanges = _state.value.apps.any { it.isSelected != it.isInitiallyHidden }
        _state.value = _state.value.copy(isApplyEnabled = hasChanges)
    }

    fun applyChanges(context: Context) {
        viewModelScope.launch {
            val appsWithChanges = _state.value.apps.filter { it.isSelected != it.isInitiallyHidden }
            
            for (app in appsWithChanges) {
                try {
                    dpm.setApplicationHidden(adminComponent, app.packageName, app.isSelected)
                } catch (e: SecurityException) {
                    // Handle case where app is not Device Owner
                }
            }
            
            // Reload to sync state
            loadApps()
        }
    }
}
