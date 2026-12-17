package com.campus.evaluation.controller;

import com.campus.evaluation.dto.BaseScoreRequest;
import com.campus.evaluation.dto.CreateDeductionRequest;
import com.campus.evaluation.dto.RankingRowDto;
import com.campus.evaluation.dto.SchoolClassDto;
import com.campus.evaluation.dto.StudentScoreDetailDto;
import com.campus.evaluation.dto.StudentScoreRowDto;
import com.campus.evaluation.dto.UpdateDeductionRequest;
import com.campus.evaluation.service.ScoreService;
import jakarta.validation.Valid;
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
@RequestMapping("/api")
public class ScoreController {

    private final ScoreService scoreService;

    public ScoreController(ScoreService scoreService) {
        this.scoreService = scoreService;
    }

    @GetMapping("/scores/classes")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public List<SchoolClassDto> manageableClasses() {
        return scoreService.manageableClasses();
    }

    @GetMapping("/scores/students")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public List<StudentScoreRowDto> studentsForClass(@RequestParam Long classId) {
        return scoreService.listStudentsForClass(classId);
    }

    @GetMapping("/scores/my")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentScoreDetailDto myScore() {
        return scoreService.getMyScore();
    }

    @GetMapping("/scores/student/{studentId}")
    public StudentScoreDetailDto studentScore(@PathVariable Long studentId) {
        return scoreService.getStudentScore(studentId);
    }

    @PutMapping("/scores/base/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public StudentScoreDetailDto setBaseScore(@PathVariable Long studentId,
                                              @Valid @RequestBody BaseScoreRequest request) {
        return scoreService.setBaseScore(studentId, request);
    }

    @PostMapping("/deductions")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public StudentScoreDetailDto addDeduction(@Valid @RequestBody CreateDeductionRequest request) {
        return scoreService.addDeduction(request);
    }

    @PutMapping("/deductions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public StudentScoreDetailDto updateDeduction(@PathVariable Long id,
                                                 @Valid @RequestBody UpdateDeductionRequest request) {
        return scoreService.updateDeduction(id, request);
    }

    @DeleteMapping("/deductions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public StudentScoreDetailDto deleteDeduction(@PathVariable Long id) {
        return scoreService.deleteDeduction(id);
    }

    @GetMapping("/rankings/class/{classId}")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public List<RankingRowDto> classRanking(@PathVariable Long classId) {
        return scoreService.classRanking(classId);
    }

    @GetMapping("/rankings/major/{majorId}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<RankingRowDto> majorRanking(@PathVariable Long majorId) {
        return scoreService.majorRanking(majorId);
    }
}
