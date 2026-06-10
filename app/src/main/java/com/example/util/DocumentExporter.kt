package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

object DocumentExporter {

    /**
     * Generates a beautifully styled, formatted multi-page PDF file from Markdown text.
     */
    fun exportToPdf(title: String, markdownText: String, outputStream: OutputStream) {
        val pdfDocument = PdfDocument()
        
        // A4 Dimensions: 595 x 842 points
        val pageWidth = 595
        val pageHeight = 842
        val margin = 54f // 0.75 in margin (54 pt)
        val contentWidth = pageWidth - (margin * 2)
        
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas
        
        // Setup paints
        val titlePaint = Paint().apply {
            color = Color.parseColor("#1A237E") // Indigo 900
            textSize = 22f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        
        val h1Paint = Paint().apply {
            color = Color.parseColor("#0D47A1") // Blue 900
            textSize = 16f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        
        val h2Paint = Paint().apply {
            color = Color.parseColor("#1565C0") // Blue 800
            textSize = 13f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#263238") // Blue Grey 900 (soft black)
            textSize = 10f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val bodyBoldPaint = Paint().apply {
            color = Color.parseColor("#263238")
            textSize = 10f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val listBulletPaint = Paint().apply {
            color = Color.parseColor("#0D47A1")
            textSize = 10f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        
        val footerPaint = Paint().apply {
            color = Color.parseColor("#78909C") // Light Blue Grey
            textSize = 8f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        
        var currentY = margin + 30f // Start below margin

        // Draw Doc Cover Header
        canvas.drawText(title.uppercase(), margin, currentY, titlePaint)
        currentY += 15f
        
        // Thin accent line under title
        val linePaint = Paint().apply {
            color = Color.parseColor("#E0E0E0")
            strokeWidth = 1f
        }
        canvas.drawLine(margin, currentY, margin + contentWidth, currentY, linePaint)
        currentY += 28f

        // Split document into lines to parse markdown elements
        val rawLines = markdownText.split("\n")
        
        for (rawLine in rawLines) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                currentY += 10f // Spacer
                continue
            }
            
            // Handle pagination safety
            fun checkoutYProgress(neededHeight: Float) {
                if (currentY + neededHeight > pageHeight - margin - 20f) {
                    // Draw Footer on previous page
                    canvas.drawText("Page $pageNumber", margin, pageHeight - margin + 10f, footerPaint)
                    
                    pdfDocument.finishPage(page)
                    
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    currentY = margin + 20f
                }
            }

            // Simple Markdown parser
            val (paintToUse, textToDraw, bulletSymbol, indent) = when {
                line.startsWith("# ") -> {
                    checkoutYProgress(35f)
                    currentY += 15f
                    val headerText = line.substring(2)
                    Quadruple(titlePaint, headerText, null, 0f)
                }
                line.startsWith("## ") -> {
                    checkoutYProgress(30f)
                    currentY += 10f
                    val headerText = line.substring(3)
                    Quadruple(h1Paint, headerText, null, 0f)
                }
                line.startsWith("### ") -> {
                    checkoutYProgress(25f)
                    currentY += 8f
                    val headerText = line.substring(4)
                    Quadruple(h2Paint, headerText, null, 0f)
                }
                line.startsWith("* ") || line.startsWith("- ") -> {
                    val listText = line.substring(2)
                    Quadruple(bodyPaint, listText, "•", 15f)
                }
                line.startsWith("1. ") || line.startsWith("2. ") || line.startsWith("3. ") ||
                line.startsWith("4. ") || line.startsWith("5. ") || line.startsWith("6. ") -> {
                    val numIndex = line.indexOf(". ")
                    val listText = line.substring(numIndex + 2)
                    val numPrefix = line.substring(0, numIndex + 1)
                    Quadruple(bodyPaint, listText, numPrefix, 15f)
                }
                else -> {
                    // Normal text
                    Quadruple(bodyPaint, line, null, 0f)
                }
            }

            // Wrap lines according to paint size
            val availWidth = contentWidth - indent
            val wrappedLines = wrapText(textToDraw, paintToUse, availWidth)
            
            for (index in wrappedLines.indices) {
                val wrappedLine = wrappedLines[index]
                val lineHeightHeight = paintToUse.textSize + 5f
                checkoutYProgress(lineHeightHeight)

                val xPos = margin + indent
                if (index == 0 && bulletSymbol != null) {
                    // Draw list bullet
                    canvas.drawText(bulletSymbol, margin, currentY, listBulletPaint)
                }

                // Check bold text parts simply in line (e.g. **bold item**)
                drawRichTextLine(canvas, wrappedLine, xPos, currentY, paintToUse, bodyBoldPaint)
                
                currentY += lineHeightHeight
            }
        }

        // Draw Page footer on last page
        canvas.drawText("Page $pageNumber", margin, pageHeight - margin + 10f, footerPaint)
        pdfDocument.finishPage(page)
        
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }

    /**
     * Draws a line on the canvas supporting basic markdown inline format: **Text**
     */
    private fun drawRichTextLine(
        canvas: Canvas,
        text: String,
        xPos: Float,
        yPos: Float,
        normalPaint: Paint,
        boldPaint: Paint
    ) {
        if (!text.contains("**")) {
            canvas.drawText(text, xPos, yPos, normalPaint)
            return
        }

        var currentX = xPos
        val parts = text.split("**")
        var isBold = false
        
        for (part in parts) {
            if (part.isEmpty()) {
                isBold = !isBold
                continue
            }
            val paint = if (isBold) boldPaint else normalPaint
            canvas.drawText(part, currentX, yPos, paint)
            currentX += paint.measureText(part)
            isBold = !isBold
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    /**
     * Wrapping lines helper
     */
    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""
        
        for (word in words) {
            val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
            val width = paint.measureText(testLine)
            if (width <= maxWidth) {
                currentLine = testLine
            } else {
                if (currentLine.isNotEmpty()) {
                    lines.add(currentLine)
                }
                currentLine = word
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }
        return lines
    }

    /**
     * Generates a web-compatible, CSS-designed word document (using HTML structure).
     * Since MS Word, WPS Office and Google Docs parse HTML, this file with a `.doc`
     * extension opens perfectly with robust layout, dynamic table styling, margins, colors, and styling!
     */
    fun exportToWordDoc(title: String, markdownText: String, outputStream: OutputStream) {
        // Convert Markdown to clean styled HTML with header tags, blockquotes, lists, and tables
        val bodyContentHtml = convertMarkdownToHtml(markdownText)
        
        val htmlContent = """
            <!DOCTYPE html>
            <html xmlns:o='urn:schemas-microsoft-com:office:office' xmlns:w='urn:schemas-microsoft-com:office:word' xmlns='http://www.w3.org/TR/REC-html40'>
            <head>
                <meta charset="utf-8">
                <title>${title}</title>
                <style>
                    @import url('https://fonts.googleapis.com/css2?family=Segoe+UI:wght@400;600;700&display=swap');
                    body {
                        font-family: 'Segoe UI', Tahoma, Arial, sans-serif;
                        color: #263238;
                        line-height: 1.6;
                        margin: 20px;
                        padding: 0;
                    }
                    .document-header {
                        border-bottom: 2px solid #0D47A1;
                        padding-bottom: 12px;
                        margin-bottom: 30px;
                    }
                    h1 {
                        color: #1A237E;
                        font-size: 26px;
                        margin: 0 0 8px 0;
                        font-weight: 700;
                    }
                    h2 {
                        color: #0D47A1;
                        font-size: 18px;
                        margin-top: 24px;
                        border-bottom: 1px solid #E0E0E0;
                        padding-bottom: 5px;
                        font-weight: 600;
                    }
                    h3 {
                        color: #1565C0;
                        font-size: 15px;
                        margin-top: 18px;
                        font-weight: 600;
                    }
                    p {
                        margin: 0 0 12px 0;
                        font-size: 13px;
                    }
                    ul, ol {
                        margin: 0 0 15px 15px;
                        padding-left: 10px;
                    }
                    li {
                        margin-bottom: 6px;
                        font-size: 13px;
                    }
                    table {
                        border-collapse: collapse;
                        width: 100%;
                        margin-bottom: 25px;
                        font-size: 12px;
                    }
                    th, td {
                        border: 1px solid #CFD8DC;
                        padding: 8px 12px;
                        text-align: left;
                    }
                    th {
                        background-color: #ECEFF1;
                        color: #37474F;
                        font-weight: 600;
                    }
                    tr:nth-child(even) {
                        background-color: #F8F9FA;
                    }
                    blockquote {
                        margin: 0 0 15px 0;
                        border-left: 4px solid #90A4AE;
                        padding-left: 15px;
                        font-style: italic;
                        color: #546E7A;
                    }
                    .footer-note {
                        margin-top: 50px;
                        font-size: 11px;
                        color: #78909C;
                        border-top: 1px solid #ECEFF1;
                        padding-top: 10px;
                    }
                </style>
            </head>
            <body>
                <div class="document-header">
                    <h1>${title.uppercase()}</h1>
                    <p style="color: #546E7A; font-size: 12px;">Generated via ScribeScanner AI Document Engine</p>
                </div>
                
                <div class="document-body">
                    ${bodyContentHtml}
                </div>
                
                <div class="footer-note">
                    <p>ScribeScanner • Document Transcription & Formatting Engine powered by Google Gemini AI.</p>
                </div>
            </body>
            </html>
        """.trimIndent()

        outputStream.write(htmlContent.toByteArray(Charsets.UTF_8))
        outputStream.flush()
    }

    /**
     * Naive markdown parser converting Markdown tags to clean HTML string.
     */
    private fun convertMarkdownToHtml(markdownText: String): String {
        val lines = markdownText.split("\n")
        val htmlBuilder = StringBuilder()
        
        var inList = false
        var inTable = false
        var tableHeaders: List<String>? = null
        
        for (rawLine in lines) {
            val line = rawLine.trim()
            
            // Handle lists ending
            if (inList && !line.startsWith("* ") && !line.startsWith("- ") && !line.contains("^\\d+\\.\\s".toRegex())) {
                htmlBuilder.append("</ul>\n")
                inList = false
            }

            // Handle tables ending
            if (inTable && !line.contains("|")) {
                htmlBuilder.append("</tbody>\n</table>\n")
                inTable = false
                tableHeaders = null
            }

            if (line.isEmpty()) {
                continue
            }

            // Parse Markdown headings
            when {
                line.startsWith("# ") -> {
                    htmlBuilder.append("<h1>").append(parseInlineMarkdown(line.substring(2))).append("</h1>\n")
                }
                line.startsWith("## ") -> {
                    htmlBuilder.append("<h2>").append(parseInlineMarkdown(line.substring(3))).append("</h2>\n")
                }
                line.startsWith("### ") -> {
                    htmlBuilder.append("<h3>").append(parseInlineMarkdown(line.substring(4))).append("</h3>\n")
                }
                line.startsWith("* ") || line.startsWith("- ") -> {
                    if (!inList) {
                        htmlBuilder.append("<ul>\n")
                        inList = true
                    }
                    val content = line.substring(2)
                    htmlBuilder.append("  <li>").append(parseInlineMarkdown(content)).append("</li>\n")
                }
                // Check if Table Row
                line.startsWith("|") && line.contains("|") -> {
                    val cells = line.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                    
                    // Skip markdown separators like |---|---|
                    if (cells.firstOrNull()?.startsWith("---") == true) {
                        continue
                    }

                    if (!inTable) {
                        htmlBuilder.append("<table>\n<thead>\n  <tr>\n")
                        cells.forEach { cell ->
                            htmlBuilder.append("    <th>").append(parseInlineMarkdown(cell)).append("</th>\n")
                        }
                        htmlBuilder.append("  </tr>\n</thead>\n<tbody>\n")
                        inTable = true
                    } else {
                        htmlBuilder.append("  <tr>\n")
                        cells.forEach { cell ->
                            htmlBuilder.append("    <td>").append(parseInlineMarkdown(cell)).append("</td>\n")
                        }
                        htmlBuilder.append("  </tr>\n")
                    }
                }
                else -> {
                    // Regular paragraph text
                    htmlBuilder.append("<p>").append(parseInlineMarkdown(line)).append("</p>\n")
                }
            }
        }

        // Close tags just in case
        if (inList) {
            htmlBuilder.append("</ul>\n")
        }
        if (inTable) {
            htmlBuilder.append("</tbody>\n</table>\n")
        }

        return htmlBuilder.toString()
    }

    private fun parseInlineMarkdown(text: String): String {
        // Convert **bold** to <strong>bold</strong>
        var res = text
        if (res.contains("**")) {
            val parts = res.split("**")
            val sb = StringBuilder()
            var isBold = false
            for (part in parts) {
                if (part.isEmpty() && sb.isNotEmpty()) {
                    isBold = !isBold
                    continue
                }
                if (isBold) {
                    sb.append("<strong>").append(part).append("</strong>")
                } else {
                    sb.append(part)
                }
                isBold = !isBold
            }
            res = sb.toString()
        }
        return res
    }
}
