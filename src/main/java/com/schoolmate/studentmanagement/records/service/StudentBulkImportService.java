package com.schoolmate.studentmanagement.records.service;

import com.schoolmate.academicmanagement.setup.entity.ClassArm;
import com.schoolmate.academicmanagement.setup.repository.ClassArmRepository;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.studentmanagement.records.dto.BulkImportError;
import com.schoolmate.studentmanagement.records.dto.BulkImportResult;
import com.schoolmate.studentmanagement.records.entity.Student;
import com.schoolmate.studentmanagement.records.repository.StudentRepository;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Parses a spreadsheet of students (.xlsx/.xls/.csv-as-xlsx) and creates them in bulk.
 * Expected columns: AdmissionNumber, FullName, DateOfBirth, Gender, ClassName, ArmName,
 * GuardianName, GuardianPhone, GuardianEmail.
 */
@Service
public class StudentBulkImportService {

    private static final String[] HEADERS = {
            "AdmissionNumber", "FullName", "DateOfBirth", "Gender", "ClassName", "ArmName",
            "GuardianName", "GuardianPhone", "GuardianEmail"
    };

    private final StudentRepository studentRepository;
    private final ClassArmRepository classArmRepository;
    private final DataFormatter dataFormatter = new DataFormatter();

    public StudentBulkImportService(StudentRepository studentRepository, ClassArmRepository classArmRepository) {
        this.studentRepository = studentRepository;
        this.classArmRepository = classArmRepository;
    }

    public BulkImportResult importFile(MultipartFile file) {
        List<BulkImportError> errors = new ArrayList<>();
        int created = 0;

        try (InputStream in = file.getInputStream(); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);

            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isBlankRow(row)) {
                    continue;
                }

                int displayRow = rowIndex + 1;
                try {
                    createFromRow(row);
                    created++;
                } catch (ApiException e) {
                    errors.add(new BulkImportError(displayRow, e.getMessage()));
                } catch (Exception e) {
                    errors.add(new BulkImportError(displayRow, "Could not read this row: " + e.getMessage()));
                }
            }
        } catch (IOException e) {
            throw ApiException.badRequest("Could not read the uploaded file: " + e.getMessage());
        }

        return new BulkImportResult(created, errors);
    }

    public byte[] template() {
        try (Workbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Students");
            Row header = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                header.createCell(i).setCellValue(HEADERS[i]);
            }

            Row example = sheet.createRow(1);
            String[] sample = {"STU001", "Ada Okafor", "2012-05-14", "Female", "JSS 1", "Blue",
                    "Mrs Okafor", "08012345678", "guardian@example.com"};
            for (int i = 0; i < sample.length; i++) {
                example.createCell(i).setCellValue(sample[i]);
            }

            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw ApiException.badRequest("Could not build template: " + e.getMessage());
        }
    }

    private void createFromRow(Row row) {
        String admissionNumber = cell(row, 0);
        String fullName = cell(row, 1);

        if (admissionNumber.isBlank() || fullName.isBlank()) {
            throw ApiException.badRequest("AdmissionNumber and FullName are required");
        }
        UUID schoolId = TenantContext.require();
        if (studentRepository.existsBySchoolIdAndAdmissionNumber(schoolId, admissionNumber)) {
            throw ApiException.conflict("Admission number already in use");
        }

        Student student = new Student();
        student.setSchoolId(schoolId);
        student.setAdmissionNumber(admissionNumber);
        student.setFullName(fullName);
        student.setDateOfBirth(readDate(row, 2));
        student.setGender(blankToNull(cell(row, 3)));
        student.setGuardianName(blankToNull(cell(row, 6)));
        student.setGuardianPhone(blankToNull(cell(row, 7)));
        student.setGuardianEmail(blankToNull(cell(row, 8)));

        String className = cell(row, 4);
        String armName = cell(row, 5);
        if (!className.isBlank() && !armName.isBlank()) {
            ClassArm arm = classArmRepository.findBySchoolIdAndSchoolClassNameAndName(schoolId, className, armName)
                    .orElseThrow(() -> ApiException.badRequest("No class arm found for \"" + className + " " + armName + "\""));
            student.setClassArm(arm);
        }

        studentRepository.save(student);
    }

    private String cell(Row row, int index) {
        Cell c = row.getCell(index);
        return c == null ? "" : dataFormatter.formatCellValue(c).trim();
    }

    private String blankToNull(String value) {
        return value.isBlank() ? null : value;
    }

    private LocalDate readDate(Row row, int index) {
        Cell c = row.getCell(index);
        if (c == null) {
            return null;
        }
        if (c.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(c)) {
            return c.getLocalDateTimeCellValue().toLocalDate();
        }
        String value = dataFormatter.formatCellValue(c).trim();
        if (value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private boolean isBlankRow(Row row) {
        for (int i = 0; i < HEADERS.length; i++) {
            if (!cell(row, i).isBlank()) {
                return false;
            }
        }
        return true;
    }
}
