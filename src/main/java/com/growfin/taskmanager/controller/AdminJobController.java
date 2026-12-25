package com.growfin.taskmanager.controller;

import com.growfin.taskmanager.dto.EmailJobResponse;
import com.growfin.taskmanager.exception.ForbiddenAccessException;
import com.growfin.taskmanager.security.AuthenticatedUser;
import com.growfin.taskmanager.service.EmailJobService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/jobs")
public class AdminJobController {
    private final EmailJobService service;
    public AdminJobController(EmailJobService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<List<EmailJobResponse>> list(
            @RequestParam(defaultValue = "PENDING") String status,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        requireAdmin(user);
        return ResponseEntity.ok(service.list(status));
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<Void> retry(@PathVariable Integer id,
            @RequestAttribute("com.growfin.taskmanager.security.AuthenticatedUser") AuthenticatedUser user) {
        requireAdmin(user);
        service.retryDead(id);
        return ResponseEntity.accepted().build();
    }

    private void requireAdmin(AuthenticatedUser user) {
        if (!user.administrator()) throw new ForbiddenAccessException();
    }
}
