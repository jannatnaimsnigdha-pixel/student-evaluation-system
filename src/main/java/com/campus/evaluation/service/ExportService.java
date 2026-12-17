package com.campus.evaluation.service;

import com.campus.evaluation.dto.BonusItemDto;
import com.campus.evaluation.dto.DeductionDto;
import com.campus.evaluation.dto.RankingRowDto;
import com.campus.evaluation.dto.StudentScoreDetailDto;
import com.campus.evaluation.entity.SchoolClass;
import com.campus.evaluation.entity.User;
import com.campus.evaluation.exception.BusinessException;
import com.campus.evaluation.repository.SchoolClassRepository;
import com.campus.evaluation.repository.UserRepository;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExportService {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SchoolClassRepository schoolClassRepository;
    private final UserRepository userRepository;
    private final ScoreService scoreService;
    private final CurrentUserService currentUserService;
    private final AccessScopeService accessScopeService;

    public ExportService(SchoolClassRepository schoolClassRepository, UserRepository userRepository,
                         ScoreService scoreService, CurrentUserService currentUserService,
                         AccessScopeService accessScopeService) {
        this.schoolClassRepository = schoolClassRepository;
        this.userRepository = userRepository;
        this.scoreService = scoreService;
        this.currentUserService = currentUserService;
        this.accessScopeService = accessScopeService;
    }

    public record ExportFile(byte[] content, String filename) {
    }

    @Transactional(readOnly = true)
    public ExportFile exportClassRanking(Long classId) {
        User actor = currentUserService.requireCurrentUser();
        SchoolClass schoolClass = schoolClassRepository.findById(classId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Class not found."));
        accessScopeService.assertCanViewClassRanking(actor, classId);
        List<RankingRowDto> rows = scoreService.classRanking(classId);
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Class Ranking");
            Styles styles = new Styles(workbook);
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(schoolClass.getName() + " - Comprehensive Evaluation Ranking");
            titleCell.setCellStyle(styles.title);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));
            Row metaRow = sheet.createRow(1);
            metaRow.createCell(0).setCellValue("Major: " + schoolClass.getMajor().getName() + "    Exported: " + LocalDate.now());

            String[] headers = {"Rank", "Student No", "Name", "Class", "Major", "Base Score", "Approved Bonus",
                    "Deductions", "Total Score"};
            Row headerRow = sheet.createRow(3);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(styles.header);
            }
            int rowIndex = 4;
            for (RankingRowDto row : rows) {
                Row sheetRow = sheet.createRow(rowIndex++);
                writeNumber(sheetRow, 0, row.rank(), styles.integer);
                writeText(sheetRow, 1, row.studentNo(), styles.text);
                writeText(sheetRow, 2, row.fullName(), styles.text);
                writeText(sheetRow, 3, row.className(), styles.text);
                writeText(sheetRow, 4, row.majorName(), styles.text);
                writeOptionalNumber(sheetRow, 5, row.baseScore(), styles.number);
                writeOptionalNumber(sheetRow, 6, row.bonusTotal(), styles.number);
                writeOptionalNumber(sheetRow, 7, row.deductionTotal(), styles.number);
                writeOptionalNumber(sheetRow, 8, row.totalScore(), styles.number);
            }
            sheet.setAutoFilter(new CellRangeAddress(3, Math.max(3, rowIndex - 1), 0, 8));
            sheet.createFreezePane(0, 4);
            int[] widths = {8, 15, 22, 20, 24, 13, 16, 13, 14};
            for (int i = 0; i < widths.length; i++) {
                sheet.setColumnWidth(i, widths[i] * 256);
            }
            workbook.write(output);
            return new ExportFile(output.toByteArray(), "class-ranking-" + safeFilename(schoolClass.getCode()) + ".xlsx");
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not generate the class ranking workbook.");
        }
    }

    @Transactional(readOnly = true)
    public ExportFile exportStudentReport(Long studentId) {
        User actor = currentUserService.requireCurrentUser();
        StudentScoreDetailDto detail = scoreService.getStudentScore(studentId);
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Student not found."));
        accessScopeService.assertCanViewScore(actor, student);
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Styles styles = new Styles(workbook);
            Sheet summary = workbook.createSheet("Evaluation Summary");
            summary.createRow(0).createCell(0).setCellValue("Student Comprehensive Evaluation Report");
            summary.getRow(0).getCell(0).setCellStyle(styles.title);
            summary.addMergedRegion(new CellRangeAddress(0, 0, 0, 3));
            summary.createRow(1).createCell(0).setCellValue("Generated: " + LocalDate.now());
            writeLabel(summary, 3, 0, "Student Name", detail.fullName(), styles);
            writeLabel(summary, 4, 0, "Student No", detail.studentNo(), styles);
            writeLabel(summary, 5, 0, "Class", detail.className(), styles);
            writeLabel(summary, 6, 0, "Major", detail.majorName(), styles);
            Row totalHeader = summary.createRow(8);
            String[] labels = {"Base Score", "Approved Bonus", "Deductions", "Total Score"};
            for (int i = 0; i < labels.length; i++) {
                Cell cell = totalHeader.createCell(i);
                cell.setCellValue(labels[i]);
                cell.setCellStyle(styles.header);
            }
            Row totalRow = summary.createRow(9);
            writeOptionalNumber(totalRow, 0, detail.baseScore(), styles.number);
            writeOptionalNumber(totalRow, 1, detail.approvedBonusTotal(), styles.number);
            writeOptionalNumber(totalRow, 2, detail.deductionTotal(), styles.number);
            writeOptionalNumber(totalRow, 3, detail.totalScore(), styles.number);
            summary.createRow(11).createCell(0).setCellValue("Class Rank");
            summary.getRow(11).getCell(0).setCellStyle(styles.header);
            summary.getRow(11).createCell(1).setCellValue("Major Rank");
            summary.getRow(11).getCell(1).setCellStyle(styles.header);
            Row rankRow = summary.createRow(12);
            rankRow.createCell(0).setCellValue(detail.classRank() == null ? "N/A" : detail.classRank() + " / " + detail.classSize());
            rankRow.createCell(1).setCellValue(detail.majorRank() == null ? "N/A" : detail.majorRank() + " / " + detail.majorSize());
            summary.setColumnWidth(0, 24 * 256);
            summary.setColumnWidth(1, 24 * 256);
            summary.setColumnWidth(2, 18 * 256);
            summary.setColumnWidth(3, 18 * 256);

            Sheet bonusSheet = workbook.createSheet("Approved Bonus Items");
            bonusSheet.createRow(0).createCell(0).setCellValue("Approved Bonus Items");
            bonusSheet.getRow(0).getCell(0).setCellStyle(styles.title);
            bonusSheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 5));
            String[] bonusHeaders = {"Category", "Title", "Requested", "Approved", "Approved At", "Application ID"};
            Row bonusHeader = bonusSheet.createRow(2);
            for (int i = 0; i < bonusHeaders.length; i++) {
                Cell cell = bonusHeader.createCell(i);
                cell.setCellValue(bonusHeaders[i]);
                cell.setCellStyle(styles.header);
            }
            int bonusRowIndex = 3;
            for (BonusItemDto item : detail.bonusItems()) {
                Row row = bonusSheet.createRow(bonusRowIndex++);
                writeText(row, 0, item.categoryName(), styles.text);
                writeText(row, 1, item.title(), styles.text);
                writeOptionalNumber(row, 2, item.requestedPoints(), styles.number);
                writeOptionalNumber(row, 3, item.finalPoints(), styles.number);
                writeText(row, 4, item.approvedAt() == null ? "" : DATE_TIME.format(item.approvedAt()), styles.text);
                writeNumber(row, 5, item.applicationId(), styles.integer);
            }
            if (detail.bonusItems().isEmpty()) {
                bonusSheet.createRow(3).createCell(0).setCellValue("No approved bonus items.");
            }
            for (int i = 0; i < bonusHeaders.length; i++) {
                bonusSheet.setColumnWidth(i, (i == 1 ? 28 : i == 0 ? 28 : 16) * 256);
            }

            Sheet deductionSheet = workbook.createSheet("Deductions");
            deductionSheet.createRow(0).createCell(0).setCellValue("Deduction Records");
            deductionSheet.getRow(0).getCell(0).setCellStyle(styles.title);
            deductionSheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 4));
            String[] deductionHeaders = {"Category", "Points", "Reason", "Recorded By", "Recorded At"};
            Row deductionHeader = deductionSheet.createRow(2);
            for (int i = 0; i < deductionHeaders.length; i++) {
                Cell cell = deductionHeader.createCell(i);
                cell.setCellValue(deductionHeaders[i]);
                cell.setCellStyle(styles.header);
            }
            int deductionRowIndex = 3;
            for (DeductionDto item : detail.deductionItems()) {
                Row row = deductionSheet.createRow(deductionRowIndex++);
                writeText(row, 0, item.categoryName(), styles.text);
                writeOptionalNumber(row, 1, item.points(), styles.number);
                writeText(row, 2, item.reason(), styles.text);
                writeText(row, 3, item.recordedByName() == null ? "" : item.recordedByName(), styles.text);
                writeText(row, 4, item.recordedAt() == null ? "" : DATE_TIME.format(item.recordedAt()), styles.text);
            }
            if (detail.deductionItems().isEmpty()) {
                deductionSheet.createRow(3).createCell(0).setCellValue("No deduction records.");
            }
            deductionSheet.setColumnWidth(0, 26 * 256);
            deductionSheet.setColumnWidth(1, 12 * 256);
            deductionSheet.setColumnWidth(2, 40 * 256);
            deductionSheet.setColumnWidth(3, 22 * 256);
            deductionSheet.setColumnWidth(4, 20 * 256);

            workbook.write(output);
            return new ExportFile(output.toByteArray(),
                    "student-report-" + safeFilename(detail.studentNo()) + ".xlsx");
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not generate the student report workbook.");
        }
    }

    private void writeLabel(Sheet sheet, int rowIndex, int column, String label, String value, Styles styles) {
        Row row = sheet.createRow(rowIndex);
        Cell labelCell = row.createCell(column);
        labelCell.setCellValue(label);
        labelCell.setCellStyle(styles.label);
        Cell valueCell = row.createCell(column + 1);
        valueCell.setCellValue(value == null ? "" : value);
        valueCell.setCellStyle(styles.text);
    }

    private void writeText(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    private void writeNumber(Row row, int column, Number value, CellStyle style) {
        Cell cell = row.createCell(column);
        if (value != null) {
            cell.setCellValue(value.doubleValue());
        }
        cell.setCellStyle(style);
    }

    private void writeOptionalNumber(Row row, int column, BigDecimal value, CellStyle style) {
        writeNumber(row, column, value, style);
    }

    private String safeFilename(String value) {
        if (value == null) {
            return "export";
        }
        return value.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static final class Styles {
        private final CellStyle title;
        private final CellStyle header;
        private final CellStyle text;
        private final CellStyle label;
        private final CellStyle number;
        private final CellStyle integer;

        private Styles(Workbook workbook) {
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            Font labelFont = workbook.createFont();
            labelFont.setBold(true);

            this.title = workbook.createCellStyle();
            this.title.setFont(titleFont);
            this.header = workbook.createCellStyle();
            this.header.setFont(headerFont);
            this.header.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            this.header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            this.header.setBorderBottom(BorderStyle.THIN);
            this.header.setBorderTop(BorderStyle.THIN);
            this.header.setBorderLeft(BorderStyle.THIN);
            this.header.setBorderRight(BorderStyle.THIN);
            this.text = workbook.createCellStyle();
            this.text.setBorderBottom(BorderStyle.HAIR);
            this.text.setBorderTop(BorderStyle.HAIR);
            this.text.setBorderLeft(BorderStyle.HAIR);
            this.text.setBorderRight(BorderStyle.HAIR);
            this.label = workbook.createCellStyle();
            this.label.setFont(labelFont);
            this.number = workbook.createCellStyle();
            this.number.setDataFormat(workbook.createDataFormat().getFormat("0.00"));
            this.number.setBorderBottom(BorderStyle.HAIR);
            this.number.setBorderTop(BorderStyle.HAIR);
            this.number.setBorderLeft(BorderStyle.HAIR);
            this.number.setBorderRight(BorderStyle.HAIR);
            this.integer = workbook.createCellStyle();
            this.integer.setDataFormat(workbook.createDataFormat().getFormat("0"));
            this.integer.setBorderBottom(BorderStyle.HAIR);
            this.integer.setBorderTop(BorderStyle.HAIR);
            this.integer.setBorderLeft(BorderStyle.HAIR);
            this.integer.setBorderRight(BorderStyle.HAIR);
        }
    }
}
