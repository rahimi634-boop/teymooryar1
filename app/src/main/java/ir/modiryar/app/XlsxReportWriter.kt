
package ir.modiryar.app

import ir.modiryar.app.data.Employee
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ReportColumn(
    val title: String,
    val value: (Employee) -> String
)

object XlsxReportWriter {

    val columns = listOf(
        ReportColumn("کد ملی") { it.nationalCode },
        ReportColumn("کد پرسنلی") { it.personnelCode },
        ReportColumn("نام") { it.firstName },
        ReportColumn("نام خانوادگی") { it.lastName },
        ReportColumn("نام پدر") { it.fatherName },
        ReportColumn("جنسیت") { it.gender },
        ReportColumn("شماره موبایل") { it.phone },
        ReportColumn("مدرک تحصیلی") { it.education },
        ReportColumn("رشته تحصیلی") { it.fieldOfStudy },
        ReportColumn("سمت") { it.jobTitle },
        ReportColumn("کد مدرسه") { it.schoolCode },
        ReportColumn("شهر محل تولد") { it.birthCity },
        ReportColumn("تاریخ تولد") { it.birthDateJalali },
        ReportColumn("تاریخ استخدام") { it.hireDateJalali },
        ReportColumn("محل کار") { it.workplace },
        ReportColumn("نوع تأهل") { it.maritalStatus },
        ReportColumn("تعداد فرزند") { it.childrenCount.toString() },
        ReportColumn("نوع بیمه") { it.insuranceType },
        ReportColumn("سابقه خدمت") { it.serviceRecord },
        ReportColumn("وضعیت ایثارگری") { it.isargariStatus },
        ReportColumn("وضعیت جاری") { it.currentStatus },
        ReportColumn("نام واحد سازمانی") { it.organizationalUnit },
        ReportColumn("شماره حساب") { it.accountNumber },
        ReportColumn("شماره شبا") { it.iban }
    )

    fun write(
        output: OutputStream,
        employees: List<Employee>,
        selectedColumns: List<Int>
    ) {
        require(selectedColumns.isNotEmpty()) {
            "حداقل یک ستون باید انتخاب شود."
        }

        val validColumns = selectedColumns.distinct().filter {
            it in columns.indices
        }

        require(validColumns.isNotEmpty()) {
            "ستون انتخاب‌شده معتبر نیست."
        }

        ZipOutputStream(output).use { zip ->
            addEntry(
                zip,
                "[Content_Types].xml",
                contentTypes
            )

            addEntry(
                zip,
                "_rels/.rels",
                rootRelationships
            )

            addEntry(
                zip,
                "xl/workbook.xml",
                workbook
            )

            addEntry(
                zip,
                "xl/_rels/workbook.xml.rels",
                workbookRelationships
            )

            addEntry(
                zip,
                "xl/worksheets/sheet1.xml",
                createSheet(employees, validColumns)
            )
        }
    }

    private fun createSheet(
        employees: List<Employee>,
        selectedColumns: List<Int>
    ): String {
        val xml = StringBuilder()

        xml.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
        )

        xml.append(
            """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">"""
        )

        xml.append("<sheetData>")

        xml.append("""<row r="1">""")

        selectedColumns.forEachIndexed { index, columnIndex ->
            xml.append(
                cell(
                    index + 1,
                    1,
                    columns[columnIndex].title
                )
            )
        }

        xml.append("</row>")

        employees.forEachIndexed { employeeIndex, employee ->
            val rowNumber = employeeIndex + 2

            xml.append("""<row r="$rowNumber">""")

            selectedColumns.forEachIndexed { columnPosition, columnIndex ->
                val value = columns[columnIndex].value(employee)

                xml.append(
                    cell(
                        columnPosition + 1,
                        rowNumber,
                        value
                    )
                )
            }

            xml.append("</row>")
        }

        xml.append("</sheetData>")
        xml.append("</worksheet>")

        return xml.toString()
    }

    private fun cell(
        column: Int,
        row: Int,
        value: String
    ): String {
        val reference = columnName(column) + row

        return """<c r="$reference" t="inlineStr"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>"""
    }

    private fun columnName(number: Int): String {
        var n = number
        val result = StringBuilder()

        while (n > 0) {
            val remainder = (n - 1) % 26
            result.insert(0, ('A'.code + remainder).toChar())
            n = (n - 1) / 26
        }

        return result.toString()
    }

    private fun escapeXml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun addEntry(
        zip: ZipOutputStream,
        name: String,
        content: String
    ) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private val contentTypes = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
        <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
        <Default Extension="xml" ContentType="application/xml"/>
        <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
        <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
        </Types>
    """.trimIndent()

    private val rootRelationships = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
        <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private val workbook = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
        xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
        <sheets>
        <sheet name="گزارش همکاران" sheetId="1" r:id="rId1"/>
        </sheets>
        </workbook>
    """.trimIndent()

    private val workbookRelationships = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
        <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
        </Relationships>
    """.trimIndent()
}

