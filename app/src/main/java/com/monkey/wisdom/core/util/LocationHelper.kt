package com.monkey.wisdom.core.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * 定位辅助类：权限检查 → 取经纬度 → 反地理编码为简短地址。
 *
 * 只依赖系统 LocationManager，不依赖 Google Play Services，
 * 保证在没有 GMS 的机型（国内大部分手机）上也能拿到位置。
 */
object LocationHelper {

    private const val TAG = "LocationHelper"
    private const val LOCATION_TIMEOUT_MS = 12_000L
    private const val GEOCODE_TIMEOUT_MS = 5_000L
    private const val MAX_CACHE_AGE_MS = 5 * 60 * 1000L

    private val LOCATION_PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )

    /** 定位结果：成功带地址与省/市，失败带可直接展示给用户的失败原因 */
    sealed interface Result {
        /**
         * @param address  展示用短地址（拿不到地址名时为经纬度）
         * @param province 省份，例如「江苏省」
         * @param city     城市，例如「南京市」
         */
        data class Success(
            val address: String,
            val province: String? = null,
            val city: String? = null,
        ) : Result

        data class Failure(val reason: String) : Result
    }

    /** 是否已授予定位权限（精 / 粗均可） */
    fun hasLocationPermission(context: Context): Boolean =
        LOCATION_PERMISSIONS.any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    suspend fun fetchCurrentLocation(context: Context): Result = withContext(Dispatchers.IO) {
        if (!hasLocationPermission(context)) {
            return@withContext Result.Failure("未授予定位权限")
        }

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext Result.Failure("设备不支持定位")

        if (!isLocationEnabled(manager)) {
            return@withContext Result.Failure("请开启系统定位服务（下拉快捷设置中的「位置信息」）")
        }

        val location = cachedLocation(manager)
            ?: withTimeoutOrNull(LOCATION_TIMEOUT_MS) { requestFreshLocation(context, manager) }
            ?: return@withContext Result.Failure("暂时获取不到位置，请到开阔地带或连接网络后重试")

        Log.d(TAG, "已获取位置: provider=${location.provider} lat=${location.latitude} lng=${location.longitude}")

        val address = withTimeoutOrNull(GEOCODE_TIMEOUT_MS) { resolveAddress(context, location) }
        val province = address?.adminArea?.takeIf { it.isNotBlank() }
        val city = address?.locality?.takeIf { it.isNotBlank() }
            ?: address?.subAdminArea?.takeIf { it.isNotBlank() }
        Log.d(TAG, "地址反编码结果: province=$province city=$city")
        Result.Success(
            address = address?.toShortAddress() ?: formatCoordinate(location),
            province = province,
            city = city,
        )
    }

    private fun isLocationEnabled(manager: LocationManager): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }

    /** 系统缓存位置（5 分钟内有效），避免每次都等 GPS 冷启动 */
    @SuppressLint("MissingPermission")
    private fun cachedLocation(manager: LocationManager): Location? =
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }
                    .onFailure { Log.w(TAG, "读取缓存位置失败: $provider", it) }
                    .getOrNull()
            }
            .filter { System.currentTimeMillis() - it.time <= MAX_CACHE_AGE_MS }
            .maxByOrNull { it.time }

    /** 注册一次监听，拿到首个位置后立即注销；超时由 withTimeoutOrNull 取消 */
    @SuppressLint("MissingPermission")
    private suspend fun requestFreshLocation(context: Context, manager: LocationManager): Location? =
        suspendCancellableCoroutine { cont ->
            val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
            if (providers.isEmpty()) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }

            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (cont.isActive) {
                        runCatching { manager.removeUpdates(this) }
                        cont.resume(location)
                    }
                }

                @Deprecated("兼容旧版本接口")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                override fun onProviderEnabled(provider: String) = Unit

                override fun onProviderDisabled(provider: String) = Unit
            }

            cont.invokeOnCancellation { runCatching { manager.removeUpdates(listener) } }

            providers.forEach { provider ->
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        manager.requestLocationUpdates(provider, 0L, 0f, context.mainExecutor, listener)
                    } else {
                        @Suppress("DEPRECATION")
                        manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
                    }
                }.onFailure { Log.w(TAG, "注册定位监听失败: $provider", it) }
            }
        }

    /** 反地理编码；国内部分 ROM 没有 Geocoder 后端，返回 null 时上层回退为经纬度 */
    private suspend fun resolveAddress(context: Context, location: Location): Address? {
        if (!Geocoder.isPresent()) {
            Log.w(TAG, "Geocoder 不可用，回退为经纬度展示")
            return null
        }
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(location.latitude, location.longitude, 1) { addresses ->
                        cont.resume(addresses.firstOrNull())
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
            }
            address
        } catch (e: Exception) {
            Log.w(TAG, "地址反编码失败", e)
            null
        }
    }

    /** 取最能表达「我在哪」的短文本，例如「南京市天润城第 10 街区」 */
    private fun Address.toShortAddress(): String {
        val district = subLocality?.takeIf { it.isNotBlank() }
            ?: locality?.takeIf { it.isNotBlank() }
            ?: adminArea?.takeIf { it.isNotBlank() }
            ?: ""
        val street = thoroughfare?.takeIf { it.isNotBlank() }
            ?: featureName?.takeIf { it.isNotBlank() }
            ?: ""
        return when {
            district.isNotEmpty() && street.isNotEmpty() && street != district -> "$district$street"
            district.isNotEmpty() -> district
            street.isNotEmpty() -> street
            else -> "当前位置"
        }
    }

    private fun formatCoordinate(location: Location): String =
        String.format(Locale.US, "%.5f, %.5f", location.latitude, location.longitude)
}
