package com.growfin.taskmanager.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MockEmailRequest(@NotBlank @Email String to,
                               @NotBlank @Size(max = 200) String subject,
                               @NotBlank @Size(max = 2000) String body) {
}
