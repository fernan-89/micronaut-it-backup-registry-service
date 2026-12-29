package com.thinklab.domain.exception;

import com.thinklab.kit.web.GlobalExceptionHandler;
import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ErrorContractTest {

    private GlobalExceptionHandler exceptionHandler;
    private HttpRequest<?> request;
    private HttpHeaders headers;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler(List.of());
        request = Mockito.mock(HttpRequest.class);
        headers = Mockito.mock(HttpHeaders.class);
        Mockito.when(request.getPath()).thenReturn("/it-backup-registry/v1/test");
        Mockito.when(request.getAttribute(Mockito.eq("traceId"), Mockito.eq(String.class))).thenReturn(Optional.empty());
        Mockito.when(request.getHeaders()).thenReturn(headers);
        Mockito.when(headers.get("X-Trace-Id")).thenReturn(null);
    }

    private Map<String, Object> assertProblem(HttpResponse<Map<String, Object>> response, HttpStatus status, String code) {
        assertNotNull(response);
        assertEquals(status, response.getStatus());
        Map<String, Object> body = response.body();
        assertNotNull(body);
        assertEquals(status.getCode(), body.get("status"));
        assertEquals(code, body.get("error_code"));
        assertEquals("/it-backup-registry/v1/test", body.get("instance"));
        assertNotNull(body.get("timestamp"));
        assertNotNull(body.get("title"));
        assertNotNull(body.get("type"));
        return body;
    }

    @Test
    @DisplayName("BackupPolicyNotFoundException maps to 404 with ERR-BKP-00404")
    void notFound() {
        UUID id = UUID.randomUUID();

        Map<String, Object> body = assertProblem(exceptionHandler.handle(request, new BackupPolicyNotFoundException("BackupPolicy " + id + " not found.")),
                HttpStatus.NOT_FOUND, "ERR-BKP-00404");

        assertTrue(body.get("detail").toString().contains(id.toString()));
        assertEquals("https://api.thinklab.com/errors/err-bkp-00404", body.get("type"));
    }

    @Test
    @DisplayName("DuplicateBackupPolicyException maps to 409 with ERR-BKP-00409")
    void conflict() {
        assertProblem(exceptionHandler.handle(request, new DuplicateBackupPolicyException("dup")), HttpStatus.CONFLICT, "ERR-BKP-00409");
    }

    @Test
    @DisplayName("InvalidBackupPolicyStatusException maps to 409 Conflict with ERR-BKP-00409 (AST-03)")
    void stateConflictIs409() {
        Map<String, Object> body = assertProblem(exceptionHandler.handle(request, new InvalidBackupPolicyStatusException("Illegal transition")),
                HttpStatus.CONFLICT, "ERR-BKP-00409");

        assertEquals("Illegal transition", body.get("detail"));
    }

    @Test
    @DisplayName("BackupAccessDeniedException maps to 403 with ERR-BKP-00403")
    void forbidden() {
        assertProblem(exceptionHandler.handle(request, new BackupAccessDeniedException("Staff only.")), HttpStatus.FORBIDDEN, "ERR-BKP-00403");
    }
}
