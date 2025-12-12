package com.lumina.dbui.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class QueryResult {
    private List<String> columns;
    private List<Map<String, Object>> data;
    private Integer rowCount;
    private String error;
    private Long executionTimeMs;

    public static QueryResult withError(String errorMessage) {
        return QueryResult.builder()
                .error(errorMessage)
                .build();
    }

    // Using Java 21 record for query requests
    public record QueryRequest(
            String sql,
            Integer maxRows,
            Integer timeoutSeconds
    ) {
        // Valid if SQL is not blank and is a SELECT query
        public boolean isValid() {
            return sql != null && !sql.isBlank() &&
                    sql.trim().toLowerCase().startsWith("select");
        }
    }
}