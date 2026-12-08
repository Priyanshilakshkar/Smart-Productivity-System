package com.example.productivity;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import com.example.productivity.Domain.Approval;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.BaseFont;
import java.awt.Color;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.io.ByteArrayOutputStream;
import com.example.productivity.repository.Scores;
import com.example.productivity.repository.Progresses;
import com.example.productivity.repository.Users;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PdfReportService {
    private final Scores scores;
    private final Progresses progresses;
    private final Users users;

    public PdfReportService(
            Scores scores,
            Progresses progresses,
            Users users
    ) {
        this.scores = scores;
        this.progresses = progresses;
        this.users = users;
    }
    public byte[] generateTestPdf() {

        ByteArrayOutputStream outputStream =
                new ByteArrayOutputStream();

        Document document = new Document();

        try {
            PdfWriter.getInstance(document, outputStream);

            document.open();

            document.add(new Paragraph(
                    "Smart Productivity Management System"
            ));

            document.add(new Paragraph(
                    "Employee Productivity Report"
            ));

            document.add(new Paragraph(
                    "PDF generation is working successfully."
            ));

            document.close();

        } catch (DocumentException e) {
            throw new RuntimeException(
                    "Failed to generate PDF", e
            );
        }

        return outputStream.toByteArray();
    }
    @Transactional(readOnly = true)
    public byte[] generateEmployeeReport(Long employeeId, String period) {

        var employee = users.findById(employeeId)
                .orElseThrow(() ->
                        new RuntimeException("Employee not found")
                );
        var score = scores
                .findTopByEmployeeIdAndPeriodOrderByCalculatedAtDesc(
                        employeeId, period
                )
                .orElseThrow(() ->
                        new RuntimeException("Productivity score not found")
                );

        var approvedProgress = progresses
                .findByEmployeeIdAndPeriodAndApproval(
                        employeeId, period, Approval.APPROVED
                );

        System.out.println("Employee: " + employee.fullName);
        System.out.println("Email: " + employee.email);
        System.out.println("Period: " + period);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        Document document = new Document();

        try {
            PdfWriter.getInstance(document, outputStream);
            document.open();

            document.add(new Paragraph("SMART PRODUCTIVITY MANAGEMENT SYSTEM"));
            document.add(new Paragraph("EMPLOYEE PRODUCTIVITY REPORT"));
            document.add(new Paragraph(" "));

            document.add(new Paragraph("EMPLOYEE DETAILS"));
            document.add(new Paragraph(" "));

            PdfPTable employeeTable = new PdfPTable(2);
            employeeTable.setWidthPercentage(100);
            employeeTable.setWidths(new float[]{1.0f, 2.5f});

            String[][] employeeDetails = {
                    {"Employee Name", employee.fullName},
                    {"Email Address", employee.email},
                    {"Employee Code", employee.employeeCode},
                    {"Reporting Period", period}
            };

            for (String[] detail : employeeDetails) {

                PdfPCell labelCell = new PdfPCell(
                        new Phrase(detail[0])
                );

                labelCell.setPadding(8);
                labelCell.setBackgroundColor(new Color(230, 235, 245));

                PdfPCell valueCell = new PdfPCell(
                        new Phrase(detail[1] != null ? detail[1] : "N/A")
                );

                valueCell.setPadding(8);

                employeeTable.addCell(labelCell);
                employeeTable.addCell(valueCell);
            }

            document.add(employeeTable);

            document.add(new Paragraph(" "));
            document.add(new Paragraph("PRODUCTIVITY SUMMARY"));
            document.add(new Paragraph(" "));

            PdfPTable scoreTable = new PdfPTable(2);
            scoreTable.setWidthPercentage(100);
            scoreTable.setWidths(new float[]{1.0f, 2.5f});

            String[][] scoreDetails = {
                    {"Productivity Score", String.valueOf(score.score)},
                    {"Performance Rating", score.rating},
                    {"Valid KPIs", String.valueOf(score.validKpiCount)},
                    {"Approved Submissions", String.valueOf(approvedProgress.size())}
            };

            for (String[] detail : scoreDetails) {

                PdfPCell labelCell = new PdfPCell(new Phrase(detail[0]));
                labelCell.setPadding(8);
                labelCell.setBackgroundColor(new Color(230, 235, 245));

                PdfPCell valueCell = new PdfPCell(new Phrase(
                        detail[1] != null ? detail[1] : "N/A"
                ));
                valueCell.setPadding(8);

                scoreTable.addCell(labelCell);
                scoreTable.addCell(valueCell);
            }

            document.add(scoreTable);
            document.add(new Paragraph(" "));
            document.add(new Paragraph("KPI-WISE PERFORMANCE"));
            document.add(new Paragraph(" "));

            PdfPTable kpiTable = new PdfPTable(4);
            kpiTable.setWidthPercentage(100);
            kpiTable.setWidths(new float[]{1.5f, 1.0f, 1.0f, 2.0f});

            String[] headers = {"KPI Name", "Actual", "Target", "Remarks"};

            for (String header : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(header));
                cell.setPadding(8);
                cell.setBackgroundColor(new Color(210, 220, 240));
                kpiTable.addCell(cell);
            }

            for (var progress : approvedProgress) {

                var kpi = progress.getKpi();

                kpiTable.addCell(new PdfPCell(
                        new Phrase(kpi.getName())
                ));

                kpiTable.addCell(new PdfPCell(
                        new Phrase(progress.getActualValue() + " " + kpi.getUnit())
                ));

                kpiTable.addCell(new PdfPCell(
                        new Phrase(kpi.getTargetValue() + " " + kpi.getUnit())
                ));

                kpiTable.addCell(new PdfPCell(
                        new Phrase(progress.getRemarks() != null
                                ? progress.getRemarks() : "N/A")
                ));
            }

            document.add(kpiTable);
            document.add(new Paragraph(" "));

            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

            String generatedDate = LocalDateTime.now().format(formatter);

            Paragraph footer = new Paragraph(
                    "Report Generated On: " + generatedDate
            );

            footer.setAlignment(Element.ALIGN_RIGHT);

            document.add(footer);
            document.close();
        } catch (DocumentException e) {
            throw new RuntimeException("Failed to generate employee PDF", e);
        }

        return outputStream.toByteArray();
    }
}
