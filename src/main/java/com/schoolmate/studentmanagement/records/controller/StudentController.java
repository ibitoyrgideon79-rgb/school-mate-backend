package com.schoolmate.studentmanagement.records.controller;

import com.schoolmate.systemservices.shared.ApiResponse;
import com.schoolmate.systemservices.shared.PagedResponse;
import com.schoolmate.studentmanagement.records.dto.BulkImportResult;
import com.schoolmate.studentmanagement.records.dto.StudentRequest;
import com.schoolmate.studentmanagement.records.dto.StudentResponse;
import com.schoolmate.studentmanagement.records.service.StudentBulkImportService;
import com.schoolmate.studentmanagement.records.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;
    private final StudentBulkImportService bulkImportService;

    public StudentController(StudentService studentService, StudentBulkImportService bulkImportService) {
        this.studentService = studentService;
        this.bulkImportService = bulkImportService;
    }

    /** Unpaginated — only ever used for a single class arm's roster (bounded to ~40 students). */
    @GetMapping
    public ApiResponse<List<StudentResponse>> list(@RequestParam(required = false) UUID classArmId) {
        return ApiResponse.ok(studentService.list(classArmId));
    }

    /** Paginated whole-school directory, for the Students page. */
    @GetMapping("/search")
    public ApiResponse<PagedResponse<StudentResponse>> search(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(studentService.search(page, size));
    }

    @PostMapping("/bulk-import")
    public ApiResponse<BulkImportResult> bulkImport(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(bulkImportService.importFile(file));
    }

    @GetMapping("/bulk-import/template")
    public ResponseEntity<byte[]> template() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"schoolmate-student-template.xlsx\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bulkImportService.template());
    }

    @GetMapping("/{id}")
    public ApiResponse<StudentResponse> get(@PathVariable UUID id) {
        return ApiResponse.ok(studentService.get(id));
    }

    @PostMapping
    public ApiResponse<StudentResponse> create(@Valid @RequestBody StudentRequest request) {
        return ApiResponse.ok(studentService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<StudentResponse> update(@PathVariable UUID id, @Valid @RequestBody StudentRequest request) {
        return ApiResponse.ok(studentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable UUID id) {
        studentService.delete(id);
        return ApiResponse.ok(null);
    }
}
