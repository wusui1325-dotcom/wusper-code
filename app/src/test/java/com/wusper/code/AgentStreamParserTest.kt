package com.wusper.code

import com.wusper.code.core.parser.AgentStreamParser
import com.wusper.code.data.model.BlockType
import org.junit.Assert.*
import org.junit.Test

class AgentStreamParserTest {

    @Test
    fun parsesAllProtocolTagsAcrossChunkedStreams() {
        val parser = AgentStreamParser()
        val payload = """
            <thinking>Analyze workspace files</thinking>
            <working>Step 1: list directory</working>
            <run>ls -la</run>
            <subagent>Audit build.gradle.kts</sunagent>
            <ask><button onclick="WusperBridge.submit('ok')">Confirm</button></ask>
            <reply>Live progress update.</reply>
            <done>Formal final report with summary.</done>
        """.trimIndent()

        var i = 0
        while (i < payload.length) {
            val end = (i + 5).coerceAtMost(payload.length)
            parser.feedContentDelta(payload.substring(i, end))
            i = end
        }
        parser.finishStream()

        val blocks = parser.currentBlocks()
        assertTrue(parser.hasDone)
        assertEquals(7, blocks.size)
        assertEquals(BlockType.THINKING, blocks[0].type)
        assertEquals("Analyze workspace files", blocks[0].content)
        assertEquals(BlockType.WORKING, blocks[1].type)
        assertEquals(BlockType.RUN, blocks[2].type)
        assertEquals("ls -la", blocks[2].content)
        assertEquals(BlockType.SUBAGENT, blocks[3].type)
        assertEquals("Audit build.gradle.kts", blocks[3].content)
        assertEquals(BlockType.ASK, blocks[4].type)
        assertTrue(blocks[4].content.contains("<button"))
        assertEquals(BlockType.REPLY, blocks[5].type)
        assertEquals("Live progress update.", blocks[5].content)
        assertEquals(BlockType.DONE, blocks[6].type)
        assertEquals("Formal final report with summary.", blocks[6].content)
    }

    @Test
    fun supportsApiReasoningDelta() {
        val parser = AgentStreamParser()
        parser.feedReasoningDelta("Deep reasoning ")
        parser.feedReasoningDelta("step 2")
        parser.feedContentDelta("<done>Final Answer!</done>")
        parser.finishStream()

        val blocks = parser.currentBlocks()
        assertEquals(2, blocks.size)
        assertEquals(BlockType.THINKING, blocks[0].type)
        assertEquals("Deep reasoning step 2", blocks[0].content)
        assertEquals(BlockType.DONE, blocks[1].type)
        assertEquals("Final Answer!", blocks[1].content)
    }
}
