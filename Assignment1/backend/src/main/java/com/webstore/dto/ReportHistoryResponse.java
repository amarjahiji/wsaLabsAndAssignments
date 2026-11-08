package com.webstore.dto;

import com.webstore.domain.Report;
import java.time.LocalDateTime;

public record ReportHistoryResponse(Long id, String type, String parameters, String generatedBy, LocalDateTime generatedAt,
                                    String data) {

    public static ReportHistoryResponse from(Report r, boolean includeData) {
        return new ReportHistoryResponse(r.getId(), r.getType(), r.getParameters(), r.getGeneratedBy(),
                r.getGeneratedAt(), includeData ? r.getData() : null);
    }
}
