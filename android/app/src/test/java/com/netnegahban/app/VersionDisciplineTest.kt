package com.netnegahban.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Stage 31: versionName semver + versionCode = MAJOR*10000+MINOR*100+PATCH. */
class VersionDisciplineTest {
    @Test
    fun versionNameAndCodeFollowDocumentedSemverScheme() {
        val gradle = listOf(
            File("build.gradle.kts"),
            File("app/build.gradle.kts"),
            File("../app/build.gradle.kts"),
        ).firstOrNull { it.exists() }
        assertTrue("app build.gradle.kts not found from ${File(".").absolutePath}", gradle != null)
        val text = gradle!!.readText()
        val name = Regex("""versionName\s*=\s*"([^"]+)"""").find(text)?.groupValues?.get(1)
        val code = Regex("""versionCode\s*=\s*(\d+)""").find(text)?.groupValues?.get(1)?.toInt()
        assertTrue("versionName missing", name != null)
        assertTrue("versionCode missing", code != null)
        val m = Regex("""^(\d+)\.(\d+)\.(\d+)(-[0-9A-Za-z.-]+)?$""").matchEntire(name!!)
        assertTrue("versionName $name is not SemVer", m != null)
        val expected = m!!.groupValues[1].toInt() * 10000 +
            m.groupValues[2].toInt() * 100 +
            m.groupValues[3].toInt()
        assertEquals(expected, code)
        assertTrue("versionCode must be positive", code!! > 0)
    }
}
