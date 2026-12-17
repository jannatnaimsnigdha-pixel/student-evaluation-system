package com.campus.evaluation.controller;

import com.campus.evaluation.service.ExportService;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/exports")
public class ExportController {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @GetMapping("/classes/{classId}")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public ResponseEntity<byte[]> classRanking(@PathVariable Long classId) {
        return xlsx(exportService.exportClassRanking(classId));
    }

    @GetMapping("/students/{studentId}")
    public ResponseEntity<byte[]> studentReport(@PathVariable Long studentId) {
        return xlsx(exportService.exportStudentReport(studentId));
    }

    private ResponseEntity<byte[]> xlsx(ExportService.ExportFile file) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(XLSX);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(file.filename(), StandardCharsets.UTF_8).build());
        headers.setCacheControl(CacheControl.noStore());
        return ResponseEntity.ok().headers(headers).body(file.content());
    }
}
