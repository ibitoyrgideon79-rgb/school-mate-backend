package com.schoolmate.student.dto;

import java.util.List;

public record BulkImportResult(int created, List<BulkImportError> errors) {
}
