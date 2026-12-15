package com.kingzcheung.kithub.domain.model

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PrDiffPatchTest {

    @Test
    fun `empty patch yields no lines`() {
        assertEquals(emptyList(), parseDiffPatch(""))
    }

    @Test
    fun `lines are classified by prefix`() {
        val patch = """
            @@ -1,3 +1,4 @@
             context line
            -removed line
            +added line
            +another added line
        """.trimIndent()
        val lines = parseDiffPatch(patch)
        assertEquals(DiffLineKind.Hunk, lines[0].first)
        assertEquals(DiffLineKind.Context, lines[1].first)
        assertEquals(DiffLineKind.Removed, lines[2].first)
        assertEquals(DiffLineKind.Added, lines[3].first)
        assertEquals(DiffLineKind.Added, lines[4].first)
    }

    @Test
    fun `raw text is preserved`() {
        val patch = "@@ hunk\n+foo bar baz"
        val lines = parseDiffPatch(patch)
        assertEquals("@@ hunk", lines[0].second)
        assertEquals("+foo bar baz", lines[1].second)
    }

    @Test
    fun `no-newline marker is context`() {
        val lines = parseDiffPatch("@@ -1 +1 @@\n-old\n+new\n\\ No newline at end of file")
        assertEquals(4, lines.size)
        assertEquals(DiffLineKind.Context, lines[3].first)
    }

    @Test
    fun `every line of a real patch is classified`() {
        val patch = (1..50).joinToString("\n") { i ->
            when (i % 3) {
                0 -> "@@ -$i,2 +$i,3 @@"
                1 -> "+added $i"
                else -> "-removed $i"
            }
        }
        val lines = parseDiffPatch(patch)
        assertEquals(50, lines.size)
        assertTrue(lines.all { it.second.isNotEmpty() || it.first == DiffLineKind.Context })
    }
}