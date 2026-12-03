package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.DocumentTargetFormat
import com.example.data.PickedFile
import com.example.engine.DocumentConverterEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Aksata Tools", appName)
    }

    @Test
    fun `parse docx xml extracts headings and paragraphs`() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p>
                  <w:pPr><w:pStyle w:val="Heading1"/></w:pPr>
                  <w:r><w:t>Laporan Aksata</w:t></w:r>
                </w:p>
                <w:p>
                  <w:r><w:rPr><w:b/></w:rPr><w:t>Isi ringkas</w:t></w:r>
                </w:p>
              </w:body>
            </w:document>
        """.trimIndent()

        val parsed = DocumentConverterEngine.parseDocumentXml(xml)
        assertEquals(2, parsed.size)
        assertEquals("Laporan Aksata", parsed[0].text)
        assertTrue(parsed[0].isHeading)
        assertEquals("Isi ringkas", parsed[1].text)
        assertTrue(parsed[1].isBold)
    }

    @Test
    fun `document available targets match file type`() {
        val docx = PickedFile(Uri.EMPTY, "kontrak.docx", 1024L, "application/octet-stream", "docx")
        val pdf = PickedFile(Uri.EMPTY, "arsip.pdf", 2048L, "application/pdf", "pdf")

        assertEquals(
            listOf(DocumentTargetFormat.PDF, DocumentTargetFormat.TXT),
            DocumentConverterEngine.availableTargetsFor(listOf(docx))
        )
        assertEquals(
            listOf(DocumentTargetFormat.PNG, DocumentTargetFormat.JPG, DocumentTargetFormat.DOCX),
            DocumentConverterEngine.availableTargetsFor(listOf(pdf))
        )
    }
}
