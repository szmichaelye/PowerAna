package com.hellolab.Powerana

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.*
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.telephony.TelephonyManager
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import android.widget.Toast
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
// 或适用于普通Future的情况
import kotlinx.coroutines.future.await
import java.io.File
import java.io.RandomAccessFile

class DeviceInfoCollector(private val context: Context) {
    private val infoList = mutableListOf<DeviceInfo>()

    fun collectAllInfo(): List<DeviceInfo> {
        infoList.clear()
        collectBasicInfo()
        collectStorageInfo()
        collectCpuInfo()
        collectDisplayInfo()
//        collectCameraInfo()
        collectBatteryInfo()
        collectOsInfo()
        collectNetworkInfo()
        collectSensorsInfo()
        collectTransmissionInfo()
        return infoList
    }

    // 收集基本信息
    private fun collectBasicInfo() {
        val brand = Build.BRAND
        val model = Build.MODEL
        val device = Build.DEVICE
        val board = Build.BOARD
        val hardware = Build.HARDWARE
        val androidVersion = "${Build.VERSION.RELEASE} (${if (Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()) "64位" else "32位"})"
        val basebandVersion = Build.getRadioVersion() ?: "未知"
        val cpuModel = getCpuModel()

        infoList.add(DeviceInfo("基本信息", "品牌", brand))
        infoList.add(DeviceInfo("基本信息", "型号", model))
        infoList.add(DeviceInfo("基本信息", "设备", device))
        infoList.add(DeviceInfo("基本信息", "主板", board))
        infoList.add(DeviceInfo("基本信息", "硬件", hardware))
        infoList.add(DeviceInfo("基本信息", "Android版本", androidVersion))
        infoList.add(DeviceInfo("基本信息", "基带版本", basebandVersion))
        infoList.add(DeviceInfo("基本信息", "CPU型号", cpuModel))
    }

    // 收集存储信息
    private fun collectStorageInfo() {
        // 运行内存信息
        val memoryInfo = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager)
            .getMemoryInfo(memoryInfo)
        val totalRam = memoryInfo.totalMem.toGB()
        val availableRam = memoryInfo.availMem.toGB()

        // 存储信息
        val statFs = StatFs(Environment.getDataDirectory().path)
        val blockSize = statFs.blockSizeLong
        val totalBlocks = statFs.blockCountLong
        val availableBlocks = statFs.availableBlocksLong
        val totalStorage = (totalBlocks * blockSize).toGB()
        val availableStorage = (availableBlocks * blockSize).toGB()

        infoList.add(DeviceInfo("存储", "运行内存", "$availableRam / $totalRam GB"))
        infoList.add(DeviceInfo("存储", "内置存储", "$availableStorage / $totalStorage GB"))
        infoList.add(DeviceInfo("存储", "文件系统", getFileSystemType()))
    }

    // 收集CPU信息
    private fun collectCpuInfo() {
        val cpuModel = getCpuModel()
        val coreCount = Runtime.getRuntime().availableProcessors()
        val abi = Build.SUPPORTED_ABIS.joinToString(", ")
        val cpuFreq = getCpuFrequency()
        val cpuArchitecture = getCpuArchitecture()
        val cpuTemperature = getCpuTemperature()

        infoList.add(DeviceInfo("CPU", "CPU型号", cpuModel))
        infoList.add(DeviceInfo("CPU", "类型", if (Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()) "64位" else "32位"))
        infoList.add(DeviceInfo("CPU", "支持的ABIs", abi))
        infoList.add(DeviceInfo("CPU", "核心", coreCount.toString()))
        infoList.add(DeviceInfo("CPU", "架构", cpuArchitecture))
        infoList.add(DeviceInfo("CPU", "频率", cpuFreq))
        infoList.add(DeviceInfo("CPU", "CPU温度(估算)", cpuTemperature))
    }

    // 收集显示信息
    private fun collectDisplayInfo() {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val defaultDisplay = windowManager.defaultDisplay
        val displayMetrics = context.resources.displayMetrics

        val width = displayMetrics.widthPixels
        val height = displayMetrics.heightPixels
        val densityDpi = displayMetrics.densityDpi
        val xdpi = displayMetrics.xdpi
        val ydpi = displayMetrics.ydpi
        val refreshRate = defaultDisplay.refreshRate
        val screenSize = calculateScreenSize(displayMetrics)

        infoList.add(DeviceInfo("显示", "分辨率", "$width x $height"))
        infoList.add(DeviceInfo("显示", "屏幕尺寸", "${String.format("%.2f", screenSize)}英寸"))
        infoList.add(DeviceInfo("显示", "屏幕密度", "$densityDpi dpi"))
        infoList.add(DeviceInfo("显示", "屏幕像素密度", "${(displayMetrics.density * 160).toInt()} ppi"))
        infoList.add(DeviceInfo("显示", "xdpi/ydpi", "$xdpi / $ydpi dpi"))
        infoList.add(DeviceInfo("显示", "刷新率", "${refreshRate.toInt()} Hz"))
    }

//    // 收集相机信息
//    private fun collectCameraInfo() {
//        try {
//            // 检查相机权限
//            if (context.checkSelfPermission(Manifest.permission.CAMERA)
//                != PackageManager.PERMISSION_GRANTED) {
//                infoList.add(DeviceInfo("相机", "权限", "未授予相机权限，无法获取相机信息"))
//                return
//            }
//
//            CoroutineScope(Dispatchers.Main).launch {
//                val cameraProvider = ProcessCameraProvider.getInstance(context).await()
//
//                // 后置摄像头
//                val rearCamera = cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
//                if (rearCamera) {
//                    val cameraInfo = cameraProvider.getCameraInfo(CameraSelector.DEFAULT_BACK_CAMERA)
//                    infoList.add(DeviceInfo("后置相机", "存在", "是"))
//                    // 这里可以添加更多相机参数获取逻辑
//                } else {
//                    infoList.add(DeviceInfo("后置相机", "存在", "否"))
//                }
//
//                // 前置摄像头
//                val frontCamera = cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
//                if (frontCamera) {
//                    infoList.add(DeviceInfo("前置相机", "存在", "是"))
//                } else {
//                    infoList.add(DeviceInfo("前置相机", "存在", "否"))
//                }
//            }
//        } catch (e: Exception) {
//            infoList.add(DeviceInfo("相机", "错误", "无法获取相机信息: ${e.message}"))
//        }
//    }

    // 收集电池信息
    private fun collectBatteryInfo() {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        intent?.let {
            val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val batteryPct = (level * 100.0 / scale).toInt()

            val status = when (it.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "充电"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "放电"
                BatteryManager.BATTERY_STATUS_FULL -> "满电"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "未充电"
                else -> "未知"
            }

            val temperature = it.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) / 10.0
            val voltage = it.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) / 1000.0

            infoList.add(DeviceInfo("电池", "电量", "$batteryPct%"))
            infoList.add(DeviceInfo("电池", "状态", status))
            infoList.add(DeviceInfo("电池", "温度", "${temperature}℃"))
            infoList.add(DeviceInfo("电池", "电压", "${voltage}V"))
        }
    }

    // 收集操作系统信息
    private fun collectOsInfo() {
        val sdkVersion = Build.VERSION.SDK_INT
        val securityPatch = Build.VERSION.SECURITY_PATCH ?: "未知"
        val buildId = Build.ID
        val kernelVersion = getKernelVersion()
        val buildFingerprint = Build.FINGERPRINT

        infoList.add(DeviceInfo("OS", "Android版本", Build.VERSION.RELEASE))
        infoList.add(DeviceInfo("OS", "Android SDK版本", sdkVersion.toString()))
        infoList.add(DeviceInfo("OS", "Android安全补丁", securityPatch))
        infoList.add(DeviceInfo("OS", "Build ID", buildId))
        infoList.add(DeviceInfo("OS", "内核", kernelVersion))
        infoList.add(DeviceInfo("OS", "是否Root", if (isDeviceRooted()) "是" else "否"))
    }

    // 收集网络信息
    private fun collectNetworkInfo() {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkInfo = connectivityManager.activeNetworkInfo
        val networkType = if (networkInfo != null && networkInfo.isConnected) {
            when (networkInfo.type) {
                ConnectivityManager.TYPE_WIFI -> "WiFi"
                ConnectivityManager.TYPE_MOBILE -> "移动网络"
                else -> networkInfo.typeName
            }
        } else {
            "未连接"
        }

        // WiFi信息
        val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wifiInfo = wifiManager.connectionInfo
        val signalStrength = if (wifiInfo != null) {
            val level = WifiManager.calculateSignalLevel(wifiInfo.rssi, 5)
            when (level) {
                0 -> "极弱"
                1 -> "弱"
                2 -> "中"
                3 -> "强"
                4 -> "极强"
                else -> "未知"
            }
        } else {
            "未知"
        }

        infoList.add(DeviceInfo("网络", "网络接口", networkType))
        infoList.add(DeviceInfo("网络", "信号强度", signalStrength))
    }

    // 收集传感器信息
    private fun collectSensorsInfo() {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensors = sensorManager.getSensorList(Sensor.TYPE_ALL)

        sensors.forEach { sensor ->
            infoList.add(DeviceInfo("传感器", sensor.name, "类型: ${getSensorTypeName(sensor.type)}"))
        }
    }

    // 收集传输相关信息
    private fun collectTransmissionInfo() {
        // 检查GPS
        val hasGps = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)

        // 检查蓝牙
        val hasBluetooth = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)

        // 检查NFC
        val hasNfc = context.packageManager.hasSystemFeature(PackageManager.FEATURE_NFC)

        // 检查指纹
        val hasFingerprint = context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)

        infoList.add(DeviceInfo("传输", "GPS", if (hasGps) "支持" else "不支持"))
        infoList.add(DeviceInfo("传输", "蓝牙", if (hasBluetooth) "支持" else "不支持"))
        infoList.add(DeviceInfo("传输", "NFC", if (hasNfc) "支持" else "不支持"))
        infoList.add(DeviceInfo("传输", "指纹", if (hasFingerprint) "支持" else "不支持"))
    }

    // 辅助方法：字节转GB
    private fun Long.toGB(): String {
        return String.format("%.2f", this.toDouble() / (1024 * 1024 * 1024))
    }

    // 读取CPU型号
    private fun getCpuModel(): String {
        return try {
            File("/proc/cpuinfo").readLines().find { it.contains("model name") }
                ?.split(":")?.get(1)?.trim() ?: "未知"
        } catch (e: Exception) {
            "未知"
        }
    }

    // 获取CPU频率
    private fun getCpuFrequency(): String {
        return try {
            val minFreq = File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_min_freq").readText().trim().toInt() / 1000000.0
            val maxFreq = File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq").readText().trim().toInt() / 1000000.0
            String.format("%.2f ~ %.2f GHz", minFreq, maxFreq)
        } catch (e: Exception) {
            "未知"
        }
    }

    // 获取文件系统类型
    private fun getFileSystemType(): String {
        return try {
            File("/proc/mounts").readLines().find { it.contains("/data") }
                ?.split(" " )?.get(2) ?: "未知"
        } catch (e: Exception) {
            "未知"
        }
    }

    // 获取CPU架构
    private fun getCpuArchitecture(): String {
        return when {
            Build.SUPPORTED_ABIS.contains("arm64-v8a") -> "ARM64"
            Build.SUPPORTED_ABIS.contains("armeabi-v7a") -> "ARMv7"
            Build.SUPPORTED_ABIS.contains("x86_64") -> "x86_64"
            Build.SUPPORTED_ABIS.contains("x86") -> "x86"
            else -> Build.SUPPORTED_ABIS.joinToString(", ")
        }
    }

    // 获取CPU温度
    private fun getCpuTemperature(): String {
        return try {
            val temp = File("/sys/class/thermal/thermal_zone0/temp").readText().trim().toFloat() / 1000
            val fahrenheit = temp * 9 / 5 + 32
            String.format("%.1f℃/%.1f℉", temp, fahrenheit)
        } catch (e: Exception) {
            "未知"
        }
    }

    // 计算屏幕尺寸（英寸）
    private fun calculateScreenSize(displayMetrics: DisplayMetrics): Double {
        val widthInches = displayMetrics.widthPixels / displayMetrics.xdpi
        val heightInches = displayMetrics.heightPixels / displayMetrics.ydpi
        return Math.sqrt((widthInches * widthInches + heightInches * heightInches).toDouble())
    }

    // 获取内核版本
    private fun getKernelVersion(): String {
        return try {
            File("/proc/version").readText().split(" ")[2]
        } catch (e: Exception) {
            "未知"
        }
    }

    // 检查设备是否Root
    private fun isDeviceRooted(): Boolean {
        return try {
            File("/system/bin/su").exists() ||
                    File("/system/xbin/su").exists() ||
                    File("/su/bin/su").exists()
        } catch (e: Exception) {
            false
        }
    }

    // 获取传感器类型名称
    private fun getSensorTypeName(type: Int): String {
        return when (type) {
            Sensor.TYPE_ACCELEROMETER -> "加速度传感器"
            Sensor.TYPE_AMBIENT_TEMPERATURE -> "环境温度传感器"
            Sensor.TYPE_GYROSCOPE -> "陀螺仪传感器"
            Sensor.TYPE_LIGHT -> "光线传感器"
            Sensor.TYPE_MAGNETIC_FIELD -> "磁场传感器"
            Sensor.TYPE_PRESSURE -> "压力传感器"
            Sensor.TYPE_PROXIMITY -> "近距离传感器"
            Sensor.TYPE_RELATIVE_HUMIDITY -> "相对湿度传感器"
            Sensor.TYPE_ROTATION_VECTOR -> "旋转矢量传感器"
            Sensor.TYPE_STEP_COUNTER -> "计步传感器"
            else -> "未知传感器 (类型: $type)"
        }
    }
}