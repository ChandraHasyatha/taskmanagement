package com.growfin.taskmanager.exception;

public class ForbiddenAccessException extends RuntimeException {
    public ForbiddenAccessException() { super("Administrator role is required"); }
}
