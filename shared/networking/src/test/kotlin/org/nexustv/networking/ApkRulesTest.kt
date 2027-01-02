package org.nexustv.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkRulesTest {
    @Test
    fun acceptsCompatibleApk() {
        assertTrue(ApkRules.problems(23, emptySet(), 30, setOf("armeabi-v7a")).isEmpty())
        assertTrue(ApkRules.problems(23, setOf("armeabi-v7a", "x86"), 30, setOf("armeabi-v7a")).isEmpty())
    }

    @Test
    fun reportsSdkAndAbiProblems() {
        assertEquals(2, ApkRules.problems(34, setOf("arm64-v8a"), 30, setOf("armeabi-v7a")).size)
    }

    @Test
    fun readsAbiAndCleansFileNames() {
        assertEquals("arm64-v8a", ApkRules.abiOf("lib/arm64-v8a/libfoo.so"))
        assertNull(ApkRules.abiOf("assets/lib/x.so"))
        assertEquals("com.a_1.0__beta_.apk", ApkRules.safeFileName("com.a", "1.0 (beta)"))
    }
}
