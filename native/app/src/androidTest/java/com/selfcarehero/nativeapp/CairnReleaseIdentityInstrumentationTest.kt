package com.selfcarehero.nativeapp

import android.content.pm.PackageManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Release-preparation identity checks that genuinely run on an emulator:
 * the installed package must be Cairn, its version must match BuildConfig,
 * and versionCode must stay above the previously shipped 37 so an in-place
 * upgrade is never blocked as a downgrade. Signed-release verification
 * (signer, debuggable flag) happens in the Native workflow, not here,
 * because instrumentation runs against the debug build.
 */
@RunWith(AndroidJUnit4::class)
class CairnReleaseIdentityInstrumentationTest {

    @Test
    fun installedPackageIdentityAndVersionAreUpgradeSafe() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("io.github.mobinis.cairn", context.packageName)

        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        assertEquals(BuildConfig.VERSION_NAME, info.versionName)
        assertEquals(BuildConfig.VERSION_CODE.toLong(), info.longVersionCode)
        assertTrue(
            "versionCode must exceed previously shipped 37 for in-place upgrade",
            info.longVersionCode > 37L
        )
    }

    @Test
    fun roomV5SchemaAssetShipsInsideApk() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val schema = context.assets
            .open("com.selfcarehero.nativeapp.data.AppDatabase/5.json")
            .bufferedReader()
            .use { it.readText() }
        assertTrue(schema.contains("\"version\": 5"))
    }
}
