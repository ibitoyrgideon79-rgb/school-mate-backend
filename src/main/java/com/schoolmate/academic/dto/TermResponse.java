package com.schoolmate.academic.dto;

import com.schoolmate.academic.entity.Term;

import java.util.UUID;

public record TermResponse(UUID id, UUID sessionId, String label, boolean current) {

    public static TermResponse from(Term term) {
        return new TermResponse(term.getId(), term.getSession().getId(), term.getLabel(), term.isCurrent());
    }
}
