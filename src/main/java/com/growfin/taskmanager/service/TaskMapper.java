
package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.TaskResponse;
import com.growfin.taskmanager.model.Task;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TaskMapper {

    public TaskResponse toResponse(Task task) {
        return TaskResponse.from(task);
    }

    public List<TaskResponse> toResponses(List<Task> tasks) {
        return tasks.stream()
                .map(this::toResponse)
                .toList();
    }
}
