// 文件路径: core/util/NetworkUtils.kt
package com.android.purebilibili.core.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.android.purebilibili.data.model.VideoQuality

/**
 * 网络工具类
 * 
 * 用于检测网络类型，实现网络感知的清晰度默认值
 */
object NetworkUtils {

    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
    
    /**
     * 检查当前是否使用 WiFi 网络
     */
    fun isWifi(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
    
    /**
     * 检查当前是否使用移动数据
     */
    fun isMobileData(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }
    
    
    /**
     * 获取网络类型描述
     */
    fun getNetworkTypeLabel(context: Context): String {
        return when {
            isWifi(context) -> "WiFi"
            isMobileData(context) -> "移动数据"
            else -> "未连接"
        }
    }
}

internal fun resolvePlaybackDefaultQualityId(
    storedQuality: Int,
    autoHighestEnabled: Boolean,
    isLoggedIn: Boolean,
    isVip: Boolean
): Int {
    if (autoHighestEnabled) {
        return VideoQuality.SUPER_8K.code
    }

    return resolvePlayableDefaultQualityId(
        storedQuality = storedQuality,
        isLoggedIn = isLoggedIn,
        isVip = isVip
    )
}

internal fun shouldRefreshVipStatusBeforeResolvingDefaultQuality(
    storedQuality: Int,
    autoHighestEnabled: Boolean,
    isLoggedIn: Boolean,
    cachedIsVip: Boolean
): Boolean {
    if (!isLoggedIn || cachedIsVip) return false
    return autoHighestEnabled || storedQuality > 80
}

internal fun resolvePlayableDefaultQualityId(
    storedQuality: Int,
    isLoggedIn: Boolean,
    isVip: Boolean
): Int {
    if (isVip) return storedQuality

    return when {
        isLoggedIn && storedQuality > 80 -> 80
        !isLoggedIn && storedQuality > 64 -> 64
        else -> storedQuality
    }
}
