package com.budget.util;

import com.budget.dto.BudgetVsActualVO;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.util.List;

public final class PdfUtil {

    private static Font titleFont;
    private static Font headFont;
    private static Font bodyFont;

    static {
        try {
            BaseFont bf = BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", BaseFont.NOT_EMBEDDED);
            titleFont = new Font(bf, 18, Font.BOLD);
            headFont = new Font(bf, 10, Font.BOLD);
            bodyFont = new Font(bf, 9, Font.NORMAL);
        } catch (DocumentException | IOException e) {
            titleFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD);
            headFont = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);
            bodyFont = new Font(Font.FontFamily.HELVETICA, 9, Font.NORMAL);
        }
    }

    public static void writeBudgetVsActualPdf(OutputStream out, List<BudgetVsActualVO> list, Integer year, Integer month) throws IOException {
        try {
            Document doc = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();
            int y = (year != null ? year : java.time.Year.now().getValue());
            doc.add(new Paragraph("预算 vs 实际对比表 " + y + (month != null ? "年" + month + "月" : "年"), titleFont));
            doc.add(Chunk.NEWLINE);
            PdfPTable table = new PdfPTable(8);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1.2f, 1.5f, 1.2f, 1.5f, 1.5f, 1.5f, 1.2f, 1.2f});
            table.addCell(cell("部门", headFont, true));
            table.addCell(cell("科目", headFont, true));
            table.addCell(cell("预算金额", headFont, true));
            table.addCell(cell("实际金额", headFont, true));
            table.addCell(cell("执行率(%)", headFont, true));
            table.addCell(cell("差异额", headFont, true));
            table.addCell(cell("差异率(%)", headFont, true));
            table.addCell(cell("年月", headFont, true));
            for (BudgetVsActualVO v : list) {
                table.addCell(cell(str(v.getDepartmentName()), bodyFont, false));
                table.addCell(cell(str(v.getSubjectName()), bodyFont, false));
                table.addCell(cell(v.getBudgetAmount(), bodyFont, false));
                table.addCell(cell(v.getActualAmount(), bodyFont, false));
                table.addCell(cell(v.getExecutionRate(), bodyFont, false));
                table.addCell(cell(v.getVarianceAmount(), bodyFont, false));
                table.addCell(cell(v.getVarianceRate(), bodyFont, false));
                table.addCell(cell((v.getMonth() != null ? v.getYear() + "-" + v.getMonth() : ""), bodyFont, false));
            }
            doc.add(table);
            doc.close();
        } catch (DocumentException e) {
            throw new IOException(e);
        }
    }

    private static PdfPCell cell(String text, Font font, boolean header) {
        PdfPCell c = new PdfPCell(new Phrase(text != null ? text : "", font));
        if (header) c.setBackgroundColor(BaseColor.LIGHT_GRAY);
        c.setPadding(4);
        return c;
    }

    private static PdfPCell cell(BigDecimal value, Font font, boolean header) {
        return cell(value != null ? value.stripTrailingZeros().toPlainString() : "", font, header);
    }

    private static String str(Object o) {
        return o != null ? o.toString() : "";
    }
}
