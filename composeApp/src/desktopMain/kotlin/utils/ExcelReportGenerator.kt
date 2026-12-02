package utils

import java.io.ByteArrayOutputStream
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExcelColumn(
    val name: String,
    val width: Float = name.length * 1.2f
)

object ExcelReportGenerator {
    private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun <T> generateReport(
        header: String,
        columns: List<ExcelColumn>,
        rows: List<T>,
        rowTransform: (T, Int) -> List<String>
    ): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write(contentTypesXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("_rels/.rels"))
            zip.write(relsXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/_rels/workbook.xml.rels"))
            zip.write(workbookRelsXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/workbook.xml"))
            zip.write(workbookXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/styles.xml"))
            zip.write(stylesXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zip.write(buildWorksheetXml(header, columns, rows, rowTransform).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return out.toByteArray()
    }

    private fun escapeXml(str: String): String {
        return str
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun numberToColumnAlpha(number: Int): Char {
        return ('A' + number)
    }

    private fun approximateColumnWidth(text: String): Float {
        return text.length * 1.2f
    }

    private fun <T> buildWorksheetXml(
        header: String,
        columns: List<ExcelColumn>,
        rows: List<T>,
        rowTransform: (T, Int) -> List<String>
    ): String {
        return buildWorksheetXml(header, columns, rows.mapIndexed { index, t -> rowTransform(t, index) })
    }

    private fun buildWorksheetXml(header: String, columns: List<ExcelColumn>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<cols>""")
        columns.forEachIndexed { index, column ->
            sb.append("""<col min="${index + 1}" max="${index + 1}" width="${column.width}" customWidth="1"/>""")
        }
        sb.append("""</cols>""")
        sb.append("""<sheetData>""")

        sb.append("""<row r="1">""")
        sb.append("""<c r="A1" t="inlineStr" s="2"><is><t>$header</t></is></c>""")
        sb.append("""</row>""")

        sb.append("""<row r="2">""")
        columns.forEachIndexed { index, column ->
            sb.append("""<c r="${numberToColumnAlpha(index)}2" t="inlineStr" s="1"><is><t>${column.name}</t></is></c>""")
        }
        sb.append("""</row>""")

        rows.forEachIndexed { index, row ->
            val rowNum = index + 3
            sb.append("""<row r="$rowNum">""")
            row.forEachIndexed { index, string ->
                val styleId = if (string.startsWith('\n')) 4 else 3
                val trimmedStr = string.trim()
                val safeStr = escapeXml(trimmedStr)
                if (trimmedStr.all { it in '0'..'9' })
                    sb.append("""<c r="${numberToColumnAlpha(index)}$rowNum" s="$styleId"><v>$safeStr</v></c>""")
                else
                    sb.append("""<c r="${numberToColumnAlpha(index)}$rowNum" t="inlineStr" s="$styleId"><is><t>$safeStr</t></is></c>""")
            }
            sb.append("""</row>""")
        }

        sb.append("""</sheetData>""")
        sb.append("""<mergeCells count="1">""")
        sb.append("""<mergeCell ref="A1:${numberToColumnAlpha(columns.size - 1)}1"/>""")
        sb.append("""</mergeCells>""")
        sb.append("""</worksheet>""")
        return sb.toString()
    }

    private fun buildWorksheetXml(rows: List<ProjectReportRow>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<cols>""")
        sb.append("""<col min="1" max="1" width="36" customWidth="1"/>""")
        sb.append("""<col min="2" max="2" width="20" customWidth="1"/>""")
        sb.append("""<col min="3" max="3" width="16" customWidth="1"/>""")
        sb.append("""<col min="4" max="4" width="16" customWidth="1"/>""")
        sb.append("""<col min="5" max="5" width="20" customWidth="1"/>""")
        sb.append("""</cols>""")
        sb.append("""<sheetData>""")

        sb.append("""<row r="1">""")
        sb.append("""<c r="A1" t="inlineStr" s="2"><is><t>Отчёт по проектам</t></is></c>""")
        sb.append("""</row>""")

        sb.append("""<row r="2">""")
        sb.append("""<c r="A2" t="inlineStr" s="1"><is><t>Название проекта</t></is></c>""")
        sb.append("""<c r="B2" t="inlineStr" s="1"><is><t>Статус</t></is></c>""")
        sb.append("""<c r="C2" t="inlineStr" s="1"><is><t>Дата создания</t></is></c>""")
        sb.append("""<c r="D2" t="inlineStr" s="1"><is><t>Дата завершения</t></is></c>""")
        sb.append("""<c r="E2" t="inlineStr" s="1"><is><t>Количество этапов</t></is></c>""")
        sb.append("""</row>""")

        rows.forEachIndexed { index, row ->
            val rowNum = index + 3
            val createdDateStr = row.createdDate.format(dateFormatter)
            val finishedDateStr = row.finishedDate?.format(dateFormatter) ?: "-"
            val safeName = escapeXml(row.name)
            val safeStatus = escapeXml(row.status.displayName)

            sb.append("""<row r="$rowNum">""")
            sb.append("""<c r="A$rowNum" t="inlineStr" s="3"><is><t>$safeName</t></is></c>""")
            sb.append("""<c r="B$rowNum" t="inlineStr" s="3"><is><t>$safeStatus</t></is></c>""")
            sb.append("""<c r="C$rowNum" t="inlineStr" s="3"><is><t>$createdDateStr</t></is></c>""")
            sb.append("""<c r="D$rowNum" t="inlineStr" s="3"><is><t>$finishedDateStr</t></is></c>""")
            sb.append("""<c r="E$rowNum" s="3"><v>${row.totalStageCount}</v></c>""")
            sb.append("""</row>""")
        }

        sb.append("""</sheetData>""")
        sb.append("""<mergeCells count="1">""")
        sb.append("""<mergeCell ref="A1:E1"/>""")
        sb.append("""</mergeCells>""")
        sb.append("""</worksheet>""")
        return sb.toString()
    }

    private val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private val relsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Отчёт" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><name val="Calibri"/><sz val="11"/></font>
    <font><b/><name val="Calibri"/><sz val="11"/></font>
    <font><name val="Calibri"/><color rgb="FFFF0000"/><sz val="11"/></font>
  </fonts>
  <fills count="2">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin">
        <color indexed="64"/>
      </left>
      <right style="thin">
        <color indexed="64"/>
      </right>
      <top style="thin">
        <color indexed="64"/>
      </top>
      <bottom style="thin">
        <color indexed="64"/>
      </bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="5">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1">
      <alignment horizontal="center"/>
    </xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="1" xfId="0" applyBorder="1"/>
  </cellXfs>
</styleSheet>"""
}
