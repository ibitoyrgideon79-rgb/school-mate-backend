package com.schoolmate.studentmanagement.records.dto;

import java.util.List;

public record BulkImportResult(int created, List<BulkImportError> errors) {
}
