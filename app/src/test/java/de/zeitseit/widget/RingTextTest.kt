package de.zeitseit.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class RingTextTest {

    @Test fun `short text at normal font scale keeps the base size`() {
        assertEquals(26f, ringTextSp(100f, 0.26f, "90%", 1f), 0.01f)
    }

    @Test fun `large font scale is compensated so the text stays inside the ring`() {
        // Text in sp grows with the font scale, the ring (dp) does not.
        assertEquals(13f, ringTextSp(100f, 0.26f, "90%", 2f), 0.01f)
    }

    @Test fun `long text shrinks to fit`() {
        // "453 T" has 5 characters; up to 4 fit at the base size.
        assertEquals(26f * 4 / 5, ringTextSp(100f, 0.26f, "453 T", 1f), 0.01f)
        assertEquals(26f * 4 / 6, ringTextSp(100f, 0.26f, "1000 d", 1f), 0.01f)
    }

    @Test fun `small font scale does not enlarge the text`() {
        assertEquals(26f, ringTextSp(100f, 0.26f, "90%", 0.85f), 0.01f)
    }
}
