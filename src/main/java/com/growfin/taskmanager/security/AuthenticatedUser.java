package com.growfin.taskmanager.security;

public record AuthenticatedUser(Integer userId, boolean administrator) {
}
