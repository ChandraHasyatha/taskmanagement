package com.growfin.taskmanager.dto;

import java.util.List;

public record TaskPageResponse(List<TaskResponse> items, String nextCursor) {
}
