package com.growfin.taskmanager.dto;

public record TokenResponse(Integer userId, String accessToken, String tokenType, long expiresIn) {
}
