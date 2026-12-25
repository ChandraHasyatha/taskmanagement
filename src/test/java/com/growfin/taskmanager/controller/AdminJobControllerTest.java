package com.growfin.taskmanager.controller;

import com.growfin.taskmanager.dto.EmailJobResponse;
import com.growfin.taskmanager.exception.ForbiddenAccessException;
import com.growfin.taskmanager.security.AuthenticatedUser;
import com.growfin.taskmanager.service.EmailJobService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminJobControllerTest {
    private final EmailJobService service = mock(EmailJobService.class);
    private final AdminJobController controller = new AdminJobController(service);

    @Test
    void administratorCanListAndRetryDeadJob() {
        AuthenticatedUser admin = new AuthenticatedUser(1, true);
        when(service.list("DEAD")).thenReturn(List.of());
        assertTrue(controller.list("DEAD", admin).getBody().isEmpty());
        assertEquals(202, controller.retry(4, admin).getStatusCode().value());
        verify(service).retryDead(4);
    }

    @Test
    void regularUserCannotUseAdminJobEndpoints() {
        AuthenticatedUser regular = new AuthenticatedUser(2, false);
        assertThrows(ForbiddenAccessException.class, () -> controller.list("DEAD", regular));
        assertThrows(ForbiddenAccessException.class, () -> controller.retry(4, regular));
        verifyNoInteractions(service);
    }
}
