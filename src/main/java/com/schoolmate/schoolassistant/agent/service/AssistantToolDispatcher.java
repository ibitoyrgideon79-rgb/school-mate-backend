package com.schoolmate.schoolassistant.agent.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.schoolmate.academicmanagement.setup.dto.*;
import com.schoolmate.academicmanagement.setup.service.AcademicService;
import com.schoolmate.attendancesystem.student.dto.MarkAttendanceRequest;
import com.schoolmate.attendancesystem.student.service.AttendanceService;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.paymentsystem.schoolfees.dto.FeeStructureRequest;
import com.schoolmate.paymentsystem.schoolfees.service.FeeService;
import com.schoolmate.resultsmanagement.results.dto.RecordScoresRequest;
import com.schoolmate.resultsmanagement.results.dto.SubjectRequest;
import com.schoolmate.resultsmanagement.results.service.GradingService;
import com.schoolmate.studentmanagement.records.dto.StudentRequest;
import com.schoolmate.studentmanagement.records.service.StudentService;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

/**
 * Executes one AI tool call against the exact same services the REST controllers use.
 * Every call runs under the caller's own {@link com.schoolmate.systemservices.security.tenant.TenantContext},
 * so the assistant can only ever see or change data belonging to the authenticated user's school.
 */
@Service
public class AssistantToolDispatcher {

    private final AcademicService academicService;
    private final StudentService studentService;
    private final AttendanceService attendanceService;
    private final GradingService gradingService;
    private final FeeService feeService;
    private final ObjectMapper objectMapper;

    public AssistantToolDispatcher(AcademicService academicService, StudentService studentService,
                                    AttendanceService attendanceService, GradingService gradingService,
                                    FeeService feeService, ObjectMapper objectMapper) {
        this.academicService = academicService;
        this.studentService = studentService;
        this.attendanceService = attendanceService;
        this.gradingService = gradingService;
        this.feeService = feeService;
        this.objectMapper = objectMapper;
    }

    public ToolResult dispatch(String toolName, Map<String, Object> input) {
        try {
            return switch (toolName) {
                case "list_classes" -> ToolResult.ok(academicService.listClasses(), null);
                case "create_class" -> {
                    var result = academicService.createClass(convert(input, ClassRequest.class));
                    yield ToolResult.ok(result, "Created class \"" + result.name() + "\"");
                }
                case "list_arms" -> ToolResult.ok(academicService.listArms(uuid(input, "classId")), null);
                case "create_class_arm" -> {
                    var result = academicService.createArm(convert(input, ArmRequest.class));
                    yield ToolResult.ok(result, "Created arm \"" + result.name() + "\" under " + result.className());
                }
                case "list_sessions" -> ToolResult.ok(academicService.listSessions(), null);
                case "create_session" -> {
                    var result = academicService.createSession(convert(input, SessionRequest.class));
                    yield ToolResult.ok(result, "Created session \"" + result.label() + "\"");
                }
                case "list_terms" -> ToolResult.ok(academicService.listTerms(), null);
                case "create_term" -> {
                    var result = academicService.createTerm(convert(input, TermRequest.class));
                    yield ToolResult.ok(result, "Created term \"" + result.label() + "\"");
                }
                case "list_students" -> {
                    UUID classArmId = input.get("classArmId") != null ? uuid(input, "classArmId") : null;
                    yield ToolResult.ok(studentService.list(classArmId), null);
                }
                case "add_student" -> {
                    var result = studentService.create(convert(input, StudentRequest.class));
                    yield ToolResult.ok(result, "Enrolled student " + result.fullName() + " (" + result.admissionNumber() + ")");
                }
                case "delete_student" -> {
                    studentService.delete(uuid(input, "studentId"));
                    yield ToolResult.ok(Map.of("deleted", true), "Deleted a student record");
                }
                case "mark_attendance" -> {
                    var result = attendanceService.markForClass(convert(input, MarkAttendanceRequest.class));
                    yield ToolResult.ok(result, "Marked attendance for " + result.size() + " student(s)");
                }
                case "list_subjects" -> ToolResult.ok(gradingService.listSubjects(), null);
                case "create_subject" -> {
                    var result = gradingService.createSubject(convert(input, SubjectRequest.class));
                    yield ToolResult.ok(result, "Created subject \"" + result.name() + "\"");
                }
                case "record_scores" -> {
                    var result = gradingService.recordScores(convert(input, RecordScoresRequest.class));
                    yield ToolResult.ok(result, "Recorded scores for " + result.size() + " student(s)");
                }
                case "get_report_card" -> ToolResult.ok(
                        gradingService.reportCard(uuid(input, "studentId"), uuid(input, "termId")), null);
                case "list_fee_structures" -> ToolResult.ok(feeService.listFeeStructures(), null);
                case "create_fee_structure" -> {
                    var result = feeService.createFeeStructure(convert(input, FeeStructureRequest.class));
                    yield ToolResult.ok(result, "Set up fee \"" + result.name() + "\" for " + result.className());
                }
                case "generate_invoices" -> {
                    var result = feeService.generateInvoices(uuid(input, "classArmId"), uuid(input, "termId"));
                    yield ToolResult.ok(result, "Generated " + result.size() + " invoice(s)");
                }
                case "list_student_invoices" -> ToolResult.ok(
                        feeService.listInvoicesForStudent(uuid(input, "studentId")), null);
                default -> ToolResult.failure("Unknown tool: " + toolName);
            };
        } catch (ApiException e) {
            return ToolResult.failure(e.getMessage());
        } catch (Exception e) {
            return ToolResult.failure("Could not complete that action: " + e.getMessage());
        }
    }

    private <T> T convert(Map<String, Object> input, Class<T> type) {
        return objectMapper.convertValue(input, type);
    }

    private UUID uuid(Map<String, Object> input, String key) {
        Object value = input.get(key);
        if (value == null) {
            throw ApiException.badRequest("Missing required field: " + key);
        }
        return UUID.fromString(value.toString());
    }
}
