
package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.TaskRequest;
import com.growfin.taskmanager.dto.TaskResponse;
import com.growfin.taskmanager.exception.ResourceNotFoundException;
import com.growfin.taskmanager.model.Task;
import com.growfin.taskmanager.model.TaskStatus;
import com.growfin.taskmanager.model.User;
import com.growfin.taskmanager.repository.TaskRepository;
import com.growfin.taskmanager.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TaskService {

    private static final Sort BY_ID = Sort.by("id");

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TaskMapper taskMapper;

    public TaskService(
            TaskRepository taskRepository,
            UserRepository userRepository,
            TaskMapper taskMapper) {

        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.taskMapper = taskMapper;
    }

    // 1. Create a new task
    public TaskResponse createTask(TaskRequest request) {

        User user = findUserOrThrow(request.userId());

        TaskStatus status = request.status() != null
                ? request.status()
                : TaskStatus.TODO;

        Task task = new Task(
                request.title().trim(),
                request.description(),
                status,
                user,
                request.dueDate(),
                request.dueTime()
        );

        return taskMapper.toResponse(
                taskRepository.saveAndFlush(task)
        );
    }

    // 2. Get all tasks
    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks() {

        return taskMapper.toResponses(
                taskRepository.findAll(BY_ID)
        );
    }

    // 3. Get task by ID
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Integer id) {

        return taskMapper.toResponse(
                findTaskOrThrow(id)
        );
    }

    // 4. Update task details
    public TaskResponse updateTask(Integer id, TaskRequest request) {

        Task task = findTaskOrThrow(id);
        User user = findUserOrThrow(request.userId());

        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setDueDate(request.dueDate());
        task.setDueTime(request.dueTime());

        if (request.status() != null) {
            task.setStatus(request.status());
        }

        task.setUser(user);

        return taskMapper.toResponse(
                taskRepository.saveAndFlush(task)
        );
    }

    // 5. Update only task status
    public TaskResponse updateTaskStatus(Integer id, TaskStatus status) {

        Task task = findTaskOrThrow(id);
        task.setStatus(status);

        return taskMapper.toResponse(
                taskRepository.saveAndFlush(task)
        );
    }

    // 6. Delete task
    public void deleteTask(Integer id) {

        Task task = findTaskOrThrow(id);
        taskRepository.delete(task);
    }

    // 7. Search tasks by status and/or user ID
    @Transactional(readOnly = true)
    public List<TaskResponse> searchTasks(
            TaskStatus status,
            Integer userId) {

        List<Task> result;

        if (userId != null) {

            ensureUserExists(userId);

            result = (status != null)
                    ? taskRepository.findByUser_IdAndStatus(
                    userId, status, BY_ID)
                    : taskRepository.findByUser_Id(
                    userId, BY_ID);

        } else if (status != null) {

            result = taskRepository.findByStatus(
                    status, BY_ID);

        } else {

            result = taskRepository.findAll(BY_ID);
        }

        return taskMapper.toResponses(result);
    }

    // 8. Find task or throw exception
    private Task findTaskOrThrow(Integer id) {

        return taskRepository.findById(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Task", id)
                );
    }

    // 9. Find user or throw exception
    private User findUserOrThrow(Integer userId) {

        return userRepository.findById(userId)
                .orElseThrow(
                        () -> new ResourceNotFoundException("User", userId)
                );
    }

    // 10. Check whether user exists
    private void ensureUserExists(Integer userId) {

        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User", userId);
        }
    }
}
