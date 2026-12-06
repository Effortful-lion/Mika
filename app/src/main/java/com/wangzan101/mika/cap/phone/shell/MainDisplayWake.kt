package com.wangzan101.mika.cap.phone.shell

import android.util.Log
import android.view.Display
import java.lang.reflect.Method

/**
 * 按屏号只唤醒主屏(DEFAULT_DISPLAY)所在的显示组。
 *
 * 不带屏号的唤醒(WakeLock + ACQUIRE_CAUSES_WAKEUP、KEYCODE_WAKEUP)在多屏设备上唤醒哪一组由系统定,
 * 主屏不一定亮。AOSP 从安卓 16 起在 IPowerManager 上有
 * `wakeUpWithDisplayId(long time, int reason, String details, String opPackageName, int displayId)`
 * (安卓 13–15 只有不带屏号的 4 参 `wakeUp`),要 DEVICE_POWER,shell 有。
 * 不按系统版本判断,只按方法签名找:厂商移植了就用,找不到、调用失败就返回 false,由调用方走原来的唤醒。
 */
internal object MainDisplayWake {
    /** PowerManager.WAKE_REASON_APPLICATION(隐藏常量) */
    const val WAKE_REASON_APPLICATION = 2
    private const val TAG = "MikaShell"

    private val SIGNATURE = arrayOf<Class<*>>(Long::class.javaPrimitiveType!!, Int::class.javaPrimitiveType!!,
        String::class.java, String::class.java, Int::class.javaPrimitiveType!!)

    /** IPowerManager 上带屏号的唤醒方法;没有(旧版本、厂商改过签名)为 null。 */
    fun method(cls: Class<*>): Method? = cls.methods.firstOrNull {
        it.name == "wakeUpWithDisplayId" && it.parameterTypes.contentEquals(SIGNATURE)
    }

    /** 用 [method] 唤醒主屏;成功 true,没有这个方法或调用失败 false。 */
    fun wake(power: Any?, method: Method?, opPackageName: String, now: Long): Boolean {
        if (power == null || method == null) return false
        return try {
            method.invoke(power, now, WAKE_REASON_APPLICATION, "mika:wake", opPackageName, Display.DEFAULT_DISPLAY)
            true
        } catch (t: Throwable) {
            Log.w(TAG, "wakeUpWithDisplayId failed, falling back", t)
            false
        }
    }
}
