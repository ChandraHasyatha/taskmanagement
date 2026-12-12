
package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.TaskRequest;
import com.growfin.taskmanager.dto.TaskResponse;
import com.growfin.taskmanager.exception.ResourceNotFoundException;
import com.growfin.taskmanager.model.Task;
import com.growfin.taskmanager.model.TaskStatus;
import com.growfin.taskmanager.model.User;
import com.growfin.taskmanager.repository.TaskRepository;
import com.growfin.taskmanager.repository.TaskSpecification;
import com.growfin.taskmanager.repository.UserRepository;
import com.growfin.taskmanager.strategy.TaskSortStrategyFactory;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TaskMapper taskMapper;
    private final TaskSortStrategyFactory sortStrategyFactory;

    public TaskService(
            TaskRepository taskRepository,
            UserRepository userRepository,
            TaskMapper taskMapper,
            TaskSortStrategyFactory sortStrategyFactory) {

        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.taskMapper = taskMapper;
        this.sortStrategyFactory = sortStrategyFactory;
    }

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

    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks() {
        return taskMapper.toResponses(
                taskRepository.findAll(Sort.by("id"))
        );
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Integer id) {
        return taskMapper.toResponse(findTaskOrThrow(id));
    }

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

    public TaskResponse updateTaskStatus(Integer id, TaskStatus status) {

        Task task = findTaskOrThrow(id);
        task.setStatus(status);

        return taskMapper.toResponse(
                taskRepository.saveAndFlush(task)
        );
    }

    public void deleteTask(Integer id) {
        Task task = findTaskOrThrow(id);
        taskRepository.delete(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> searchTasks(
            TaskStatus status,
            Integer userId,
            String sortBy,
            String direction) {

        Specification<Task> specification =
                (root, query, criteriaBuilder) ->
                        criteriaBuilder.conjunction();

        if (status != null) {
            specification = specification.and(
                    TaskSpecification.hasStatus(status)
            );
        }

        if (userId != null) {
            ensureUserExists(userId);

            specification = specification.and(
                    TaskSpecification.belongsToUser(userId)
            );
        }

        Sort sort = sortStrategyFactory
                .getStrategy(sortBy)
                .getSort(direction);

        List<Task> result = taskRepository.findAll(
                specification,
                sort
        );

        return taskMapper.toResponses(result);
    }

    private Task findTaskOrThrow(Integer id) {
        return taskRepository.findById(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Task", id)
                );
    }

    private User findUserOrThrow(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(
                        () -> new ResourceNotFoundException("User", userId)
                );
    }

    private void ensureUserExists(Integer userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User", userId);
        }
    }
}
