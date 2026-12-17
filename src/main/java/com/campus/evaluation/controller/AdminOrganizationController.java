package com.campus.evaluation.controller;

import com.campus.evaluation.dto.MajorDto;
import com.campus.evaluation.dto.MajorRequest;
import com.campus.evaluation.dto.SchoolClassDto;
import com.campus.evaluation.dto.SchoolClassRequest;
import com.campus.evaluation.service.OrganizationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrganizationController {

    private final OrganizationService organizationService;

    public AdminOrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping("/majors")
    public List<MajorDto> majors() {
        return organizationService.listMajors();
    }

    @PostMapping("/majors")
    public ResponseEntity<MajorDto> createMajor(@Valid @RequestBody MajorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organizationService.createMajor(request));
    }

    @PutMapping("/majors/{id}")
    public MajorDto updateMajor(@PathVariable Long id, @Valid @RequestBody MajorRequest request) {
        return organizationService.updateMajor(id, request);
    }

    @DeleteMapping("/majors/{id}")
    public ResponseEntity<Void> deleteMajor(@PathVariable Long id) {
        organizationService.deleteMajor(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/classes")
    public List<SchoolClassDto> classes(@RequestParam(required = false) Long majorId) {
        return organizationService.listClasses(majorId);
    }

    @PostMapping("/classes")
    public ResponseEntity<SchoolClassDto> createClass(@Valid @RequestBody SchoolClassRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organizationService.createClass(request));
    }

    @PutMapping("/classes/{id}")
    public SchoolClassDto updateClass(@PathVariable Long id, @Valid @RequestBody SchoolClassRequest request) {
        return organizationService.updateClass(id, request);
    }

    @DeleteMapping("/classes/{id}")
    public ResponseEntity<Void> deleteClass(@PathVariable Long id) {
        organizationService.deleteClass(id);
        return ResponseEntity.noContent().build();
    }
}
