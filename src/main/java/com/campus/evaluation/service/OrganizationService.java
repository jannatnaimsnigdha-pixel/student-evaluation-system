package com.campus.evaluation.service;

import com.campus.evaluation.dto.MajorDto;
import com.campus.evaluation.dto.MajorRequest;
import com.campus.evaluation.dto.SchoolClassDto;
import com.campus.evaluation.dto.SchoolClassRequest;
import com.campus.evaluation.entity.Major;
import com.campus.evaluation.entity.Role;
import com.campus.evaluation.entity.SchoolClass;
import com.campus.evaluation.exception.BusinessException;
import com.campus.evaluation.repository.MajorRepository;
import com.campus.evaluation.repository.SchoolClassRepository;
import com.campus.evaluation.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrganizationService {

    private final MajorRepository majorRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final UserRepository userRepository;

    public OrganizationService(MajorRepository majorRepository, SchoolClassRepository schoolClassRepository,
                               UserRepository userRepository) {
        this.majorRepository = majorRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<MajorDto> listMajors() {
        return majorRepository.findAll(Sort.by("name")).stream()
                .map(major -> new MajorDto(major.getId(), major.getCode(), major.getName(),
                        schoolClassRepository.countByMajorId(major.getId())))
                .toList();
    }

    @Transactional
    public MajorDto createMajor(MajorRequest request) {
        String code = request.code().trim();
        String name = request.name().trim();
        if (majorRepository.existsByCode(code)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Major code is already in use.");
        }
        if (majorRepository.existsByName(name)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Major name is already in use.");
        }
        Major major = new Major(code, name);
        Major saved = majorRepository.saveAndFlush(major);
        return new MajorDto(saved.getId(), saved.getCode(), saved.getName(), 0);
    }

    @Transactional
    public MajorDto updateMajor(Long id, MajorRequest request) {
        Major major = requireMajor(id);
        String code = request.code().trim();
        String name = request.name().trim();
        if (majorRepository.existsByCodeAndIdNot(code, id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Major code is already in use.");
        }
        if (majorRepository.existsByNameAndIdNot(name, id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Major name is already in use.");
        }
        major.setCode(code);
        major.setName(name);
        Major saved = majorRepository.saveAndFlush(major);
        return new MajorDto(saved.getId(), saved.getCode(), saved.getName(),
                schoolClassRepository.countByMajorId(saved.getId()));
    }

    @Transactional
    public void deleteMajor(Long id) {
        Major major = requireMajor(id);
        if (schoolClassRepository.countByMajorId(id) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "This major still has classes; move or delete those classes first.");
        }
        majorRepository.delete(major);
    }

    @Transactional(readOnly = true)
    public List<SchoolClassDto> listClasses(Long majorId) {
        List<SchoolClass> classes = majorId == null
                ? schoolClassRepository.findAllByOrderByNameAsc()
                : schoolClassRepository.findByMajorIdOrderByNameAsc(majorId);
        return classes.stream().map(this::toDto).toList();
    }

    @Transactional
    public SchoolClassDto createClass(SchoolClassRequest request) {
        Major major = requireMajor(request.majorId());
        String code = request.code().trim();
        String name = request.name().trim();
        if (schoolClassRepository.existsByCode(code)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Class code is already in use.");
        }
        if (schoolClassRepository.existsByNameAndMajorId(name, major.getId())) {
            throw new BusinessException(HttpStatus.CONFLICT, "This class name already exists in the selected major.");
        }
        SchoolClass saved = schoolClassRepository.saveAndFlush(new SchoolClass(code, name, major));
        return toDto(saved);
    }

    @Transactional
    public SchoolClassDto updateClass(Long id, SchoolClassRequest request) {
        SchoolClass schoolClass = requireClass(id);
        Major major = requireMajor(request.majorId());
        String code = request.code().trim();
        String name = request.name().trim();
        if (schoolClassRepository.existsByCodeAndIdNot(code, id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Class code is already in use.");
        }
        if (schoolClassRepository.existsByNameAndMajorIdAndIdNot(name, major.getId(), id)) {
            throw new BusinessException(HttpStatus.CONFLICT, "This class name already exists in the selected major.");
        }
        schoolClass.setCode(code);
        schoolClass.setName(name);
        schoolClass.setMajor(major);
        return toDto(schoolClassRepository.saveAndFlush(schoolClass));
    }

    @Transactional
    public void deleteClass(Long id) {
        SchoolClass schoolClass = requireClass(id);
        if (userRepository.countByClassGroupId(id) > 0) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "This class still has student or representative accounts assigned to it.");
        }
        if (userRepository.existsByAdvisedClasses_Id(id)) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "This class is still assigned to an advisor; remove that assignment first.");
        }
        schoolClassRepository.delete(schoolClass);
    }

    private SchoolClassDto toDto(SchoolClass schoolClass) {
        long studentCount = userRepository.countByRoleAndClassGroupIdAndEnabledTrue(Role.STUDENT, schoolClass.getId());
        return new SchoolClassDto(
                schoolClass.getId(),
                schoolClass.getCode(),
                schoolClass.getName(),
                schoolClass.getMajor().getId(),
                schoolClass.getMajor().getName(),
                studentCount
        );
    }

    private Major requireMajor(Long id) {
        return majorRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Major not found."));
    }

    private SchoolClass requireClass(Long id) {
        return schoolClassRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Class not found."));
    }
}
