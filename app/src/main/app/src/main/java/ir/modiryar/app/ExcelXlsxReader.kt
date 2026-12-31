
package ir.modiryar.app

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

object ExcelXlsxReader {

    fun read(bytes: ByteArray): List<List<String>> {
        val entries = mutableMapOf<String, ByteArray>()

        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry

            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zip.readBytes()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val sharedStrings = parseSharedStrings(
            entries["xl/sharedStrings.xml"]
        )

        val sheet = entries["xl/worksheets/sheet1.xml"]
            ?: throw IllegalArgumentException(
                "صفحه اول فایل Excel پیدا نشد."
            )

        return parseSheet(sheet, sharedStrings)
    }

    private fun parseSharedStrings(
        data: ByteArray?
    ): List<String> {
        if (data == null) return emptyList()

        val result = mutableListOf<String>()
        val parser = Xml.newPullParser()

        parser.setInput(
            ByteArrayInputStream(data),
            "UTF-8"
        )

        var event = parser.eventType
        var current = StringBuilder()
        var insideString = false

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            current = StringBuilder()
                            insideString = true
                        }

                        "t" -> {
                            if (insideString) {
                                current.append(parser.nextText())
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    if (parser.name == "si") {
                        result.add(current.toString())
                        insideString = false
                    }
                }
            }

            event = parser.next()
        }

        return result
    }

    private fun parseSheet(
        data: ByteArray,
        sharedStrings: List<String>
    ): List<List<String>> {

        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()

        parser.setInput(
            ByteArrayInputStream(data),
            "UTF-8"
        )

        var event = parser.eventType
        var currentRow = mutableMapOf<Int, String>()
        var insideCell = false
        var cellType = ""
        var columnIndex = 0
        var cellValue = ""

        while (event != XmlPullParser.END_DOCUMENT) {

            when (event) {

                XmlPullParser.START_TAG -> {

                    when (parser.name) {

                        "row" -> {
                            currentRow = mutableMapOf()
                        }

                        "c" -> {
                            insideCell = true
                            cellType = parser.getAttributeValue(
                                null,
                                "t"
                            ) ?: ""

                            val reference = parser.getAttributeValue(
                                null,
                                "r"
                            ) ?: ""

                            columnIndex = columnNumber(reference)
                            cellValue = ""
                        }

                        "v" -> {
                            if (insideCell) {
                                cellValue = parser.nextText()
                            }
                        }

                        "t" -> {
                            if (insideCell && cellType == "inlineStr") {
                                cellValue += parser.nextText()
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {

                    when (parser.name) {

                        "c" -> {
                            if (insideCell) {
                                val value = if (cellType == "s") {
                                    val index = cellValue.toIntOrNull()
                                    if (index != null) {
                                        sharedStrings.getOrElse(index) { "" }
                                    } else {
                                        ""
                                    }
                                } else {
                                    cellValue
                                }

                                currentRow[columnIndex] = value
                            }

                            insideCell = false
                        }

                        "row" -> {
                            if (currentRow.isNotEmpty()) {
                                val maxColumn = currentRow.keys.maxOrNull() ?: 0

                                val row = (0..maxColumn).map { index ->
                                    currentRow[index] ?: ""
                                }

                                rows.add(row)
                            }
                        }
                    }
                }
            }

            event = parser.next()
        }

        return rows
    }

    private fun columnNumber(reference: String): Int {
        val letters = reference.takeWhile { it.isLetter() }

        var number =
