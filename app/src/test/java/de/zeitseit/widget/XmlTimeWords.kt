package de.zeitseit.widget

import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * TimeWords read straight from the app's real string resources, so the unit tests check the
 * actual translations without an Android runtime. Plurals: "one" for 1, otherwise "other"
 * (enough for English and German).
 */
class XmlTimeWords(dir: String, override val locale: Locale) : TimeWords {

    val strings = mutableMapOf<String, String>()
    val plurals = mutableMapOf<String, Map<String, String>>()

    init {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/$dir/strings.xml"))
        val root = doc.documentElement
        val s = root.getElementsByTagName("string")
        for (i in 0 until s.length) {
            val e = s.item(i) as Element
            strings[e.getAttribute("name")] = unescape(e.textContent)
        }
        val p = root.getElementsByTagName("plurals")
        for (i in 0 until p.length) {
            val e = p.item(i) as Element
            val items = e.getElementsByTagName("item")
            plurals[e.getAttribute("name")] = (0 until items.length).associate {
                val item = items.item(it) as Element
                item.getAttribute("quantity") to unescape(item.textContent)
            }
        }
    }

    private fun unescape(text: String) = text.trim().replace("\\'", "'").replace("\\\"", "\"")

    override fun text(key: W, vararg args: Any): String =
        String.format(locale, strings.getValue(key.name.lowercase()), *args)

    override fun plural(key: P, count: Int): String {
        val forms = plurals.getValue(key.name.lowercase())
        val form = if (count == 1) forms["one"] ?: forms.getValue("other") else forms.getValue("other")
        return String.format(locale, form, count)
    }

    companion object {
        val DE = XmlTimeWords("values-de", Locale.GERMANY)
        val EN = XmlTimeWords("values", Locale.US)
    }
}
