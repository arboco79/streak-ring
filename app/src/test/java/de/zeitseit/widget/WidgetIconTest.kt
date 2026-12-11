package de.zeitseit.widget

import de.zeitseit.widget.XmlTimeWords.Companion.DE
import de.zeitseit.widget.XmlTimeWords.Companion.EN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetIconTest {

    @Test fun `known id maps to its icon`() {
        assertEquals(WidgetIcon.SMOKE_FREE, WidgetIcon.fromId("smoke_free"))
        assertEquals(WidgetIcon.FLAG, WidgetIcon.fromId("flag"))
    }

    @Test fun `unknown or missing id means no icon`() {
        assertNull(WidgetIcon.fromId("unknown"))
        assertNull(WidgetIcon.fromId(null))
        assertNull(WidgetIcon.fromId(""))
    }

    @Test fun `twenty icons with unique ids`() {
        assertEquals(20, WidgetIcon.entries.size)
        assertEquals(20, WidgetIcon.entries.map { it.id }.toSet().size)
    }

    @Test fun `every icon has a label in both languages`() {
        for (words in listOf(DE, EN)) {
            WidgetIcon.entries.forEach {
                assertTrue("${words.locale}: icon_${it.id}", "icon_${it.id}" in words.strings)
            }
            assertTrue("icon_none" in words.strings)
        }
    }
}
