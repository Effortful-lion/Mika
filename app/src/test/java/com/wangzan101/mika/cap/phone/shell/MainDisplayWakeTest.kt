package com.wangzan101.mika.cap.phone.shell

import android.view.Display
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 有带屏号的唤醒就只点亮主屏;没有这个方法、调用失败时返回 false,让调用方走原来的唤醒。 */
class MainDisplayWakeTest {
    /** 安卓 16 起的 IPowerManager:带屏号的唤醒。 */
    class Power16 {
        val calls = mutableListOf<List<Any?>>()
        fun wakeUp(time: Long, reason: Int, details: String?, opPackageName: String?) {}
        fun wakeUpWithDisplayId(time: Long, reason: Int, details: String?, opPackageName: String?, displayId: Int) {
            calls += listOf(time, reason, details, opPackageName, displayId)
        }
    }

    /** 安卓 13–15:只有不带屏号的唤醒。 */
    class Power15 {
        fun wakeUp(time: Long, reason: Int, details: String?, opPackageName: String?) {}
    }

    /** 厂商改了签名(屏号放前面):不认。 */
    class PowerVendor {
        fun wakeUpWithDisplayId(displayId: Int, time: Long, reason: Int, details: String?, opPackageName: String?) {}
    }

    class Broken {
        fun wakeUpWithDisplayId(time: Long, reason: Int, details: String?, opPackageName: String?, displayId: Int) {
            throw SecurityException("no DEVICE_POWER")
        }
    }

    @Test fun wakesOnlyTheMainDisplayWhenTheMethodExists() {
        val power = Power16()
        val method = MainDisplayWake.method(Power16::class.java)
        assertNotNull(method)
        assertTrue(MainDisplayWake.wake(power, method, "com.android.shell", 42L))
        assertEquals(listOf(listOf<Any?>(42L, MainDisplayWake.WAKE_REASON_APPLICATION, "mika:wake", "com.android.shell", Display.DEFAULT_DISPLAY)), power.calls)
    }

    @Test fun missingOrChangedMethodFallsBackToLegacyWake() {
        assertNull(MainDisplayWake.method(Power15::class.java))
        assertNull(MainDisplayWake.method(PowerVendor::class.java))
        assertFalse(MainDisplayWake.wake(Power15(), null, "com.android.shell", 1L))
        assertFalse(MainDisplayWake.wake(null, MainDisplayWake.method(Power16::class.java), "com.android.shell", 1L))
    }

    @Test fun failedCallFallsBackToLegacyWake() {
        assertFalse(MainDisplayWake.wake(Broken(), MainDisplayWake.method(Broken::class.java), "com.android.shell", 1L))
    }
}
