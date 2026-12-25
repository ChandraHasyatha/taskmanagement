package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.TaskRequest;
import com.growfin.taskmanager.dto.TaskResponse;
import com.growfin.taskmanager.dto.TaskPageResponse;
import com.growfin.taskmanager.exception.ResourceNotFoundException;
import com.growfin.taskmanager.model.Task;
import com.growfin.taskmanager.model.TaskStatus;
import com.growfin.taskmanager.model.User;
import com.growfin.taskmanager.repository.TaskRepository;
import com.growfin.taskmanager.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
@Transactional
public class TaskService {

    private static final Sort BY_ID = Sort.by("id");

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    public TaskService(TaskRepository taskRepository,
                       UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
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
        return TaskResponse.from(taskRepository.saveAndFlush(task));
    }

    public TaskResponse createTaskForUser(TaskRequest request, Integer authenticatedUserId) {
        TaskRequest ownedRequest = new TaskRequest(request.title(), request.description(),
                request.status(), authenticatedUserId, request.dueDate(), request.dueTime());
        return createTask(ownedRequest);
    }

    // 2. Get all tasks
    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks() {
        return toResponses(taskRepository.findAll(BY_ID));
    }

    // 3. Get task by ID
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Integer id) {
        return TaskResponse.from(findTaskOrThrow(id));
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Integer id, Integer authenticatedUserId) {
        return TaskResponse.from(findOwnedTaskOrThrow(id, authenticatedUserId));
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
        // saveAndFlush so updatedAt is set before building the response
        return TaskResponse.from(taskRepository.saveAndFlush(task));
    }

    public TaskResponse updateTask(Integer id, TaskRequest request, Integer authenticatedUserId) {
        Task ownedTask = findOwnedTaskOrThrow(id, authenticatedUserId);
        User owner = ownedTask.getUser();
        ownedTask.setTitle(request.title().trim());
        ownedTask.setDescription(request.description());
        ownedTask.setDueDate(request.dueDate());
        ownedTask.setDueTime(request.dueTime());
        if (request.status() != null) {
            ownedTask.setStatus(request.status());
        }
        ownedTask.setUser(owner);
        return TaskResponse.from(taskRepository.saveAndFlush(ownedTask));
    }

    // 5. Update only task status
    public TaskResponse updateTaskStatus(Integer id, TaskStatus status) {
        Task task = findTaskOrThrow(id);
        task.setStatus(status);
        return TaskResponse.from(taskRepository.saveAndFlush(task));
    }

    public TaskResponse updateTaskStatus(Integer id, TaskStatus status, Integer authenticatedUserId) {
        Task task = findOwnedTaskOrThrow(id, authenticatedUserId);
        task.setStatus(status);
        return TaskResponse.from(taskRepository.saveAndFlush(task));
    }

    // 6. Delete task
    public void deleteTask(Integer id) {
        Task task = findTaskOrThrow(id);
        taskRepository.delete(task);
    }

    public void deleteTask(Integer id, Integer authenticatedUserId) {
        taskRepository.delete(findOwnedTaskOrThrow(id, authenticatedUserId));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> searchTasks(TaskStatus status, Integer requestedUserId,
                                          Integer authenticatedUserId) {
        if (requestedUserId != null && !requestedUserId.equals(authenticatedUserId)) {
            throw new ResourceNotFoundException("User", requestedUserId);
        }
        List<Task> tasks = status == null
                ? taskRepository.findByUser_Id(authenticatedUserId, BY_ID)
                : taskRepository.findByUser_IdAndStatus(authenticatedUserId, status, BY_ID);
        return toResponses(tasks);
    }

    @Transactional(readOnly = true)
    public TaskPageResponse searchTaskPage(TaskStatus status, Integer requestedUserId,
                                           Integer authenticatedUserId, int requestedLimit,
                                           Integer cursor) {
        if (requestedUserId != null && !requestedUserId.equals(authenticatedUserId)) {
            throw new ResourceNotFoundException("User", requestedUserId);
        }
        int limit = Math.min(Math.max(requestedLimit, 1), 100);
        int fetchLimit = limit + 1;
        PageRequest page = PageRequest.of(0, fetchLimit);
        List<Task> found;
        if (status == null && cursor == null) {
            found = taskRepository.findByUser_IdOrderByIdDesc(authenticatedUserId, page);
        } else if (status == null) {
            found = taskRepository.findByUser_IdAndIdLessThanOrderByIdDesc(authenticatedUserId, cursor, page);
        } else if (cursor == null) {
            found = taskRepository.findByUser_IdAndStatusOrderByIdDesc(authenticatedUserId, status, page);
        } else {
            found = taskRepository.findByUser_IdAndStatusAndIdLessThanOrderByIdDesc(
                    authenticatedUserId, status, cursor, page);
        }
        boolean hasMore = found.size() > limit;
        List<Task> pageItems = hasMore ? found.subList(0, limit) : found;
        String nextCursor = hasMore ? pageItems.getLast().getId().toString() : null;
        return new TaskPageResponse(toResponses(pageItems), nextCursor);
    }

    // 7. Search tasks by status and/or user ID (filtering done in the database)
    @Transactional(readOnly = true)
    public List<TaskResponse> searchTasks(TaskStatus status, Integer userId) {
        List<Task> result;
        if (userId != null) {
            ensureUserExists(userId);
            result = (status != null)
                    ? taskRepository.findByUser_IdAndStatus(userId, status, BY_ID)
                    : taskRepository.findByUser_Id(userId, BY_ID);
        } else if (status != null) {
            result = taskRepository.findByStatus(status, BY_ID);
        } else {
            result = taskRepository.findAll(BY_ID);
        }
        return toResponses(result);
    }

    // 8. Find task or throw exception
    private Task findTaskOrThrow(Integer id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    private Task findOwnedTaskOrThrow(Integer id, Integer userId) {
        return taskRepository.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    // 9. Find user or throw exception
    private User findUserOrThrow(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    // 10. Check whether user exists
    private void ensureUserExists(Integer userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User", userId);
        }
    }

    // 11. Convert entities into response DTOs
    private List<TaskResponse> toResponses(List<Task> tasks) {
        return tasks.stream()
                .map(TaskResponse::from)
                .toList();
    }
}

