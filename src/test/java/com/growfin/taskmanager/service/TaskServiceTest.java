
package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.TaskRequest;
import com.growfin.taskmanager.dto.TaskResponse;
import com.growfin.taskmanager.exception.ResourceNotFoundException;
import com.growfin.taskmanager.model.Task;
import com.growfin.taskmanager.model.TaskStatus;
import com.growfin.taskmanager.model.User;
import com.growfin.taskmanager.repository.TaskRepository;
import com.growfin.taskmanager.repository.UserRepository;
import com.growfin.taskmanager.strategy.TaskSortStrategy;
import com.growfin.taskmanager.strategy.TaskSortStrategyFactory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaskSortStrategyFactory sortStrategyFactory;

    @Mock
    private TaskSortStrategy taskSortStrategy;

    private TaskMapper taskMapper;
    private TaskService taskService;

    private User user;
    private Task task;

    @BeforeEach
    void setUp() {
        taskMapper = new TaskMapper();

        taskService = new TaskService(
                taskRepository,
                userRepository,
                taskMapper,
                sortStrategyFactory
        );

        user = new User("Arun", "arun@example.com");
        user.setId(1);

        task = new Task(
                "Learn Java",
                "Practice Java",
                TaskStatus.TODO,
                user,
                null,
                null
        );

        task.setId(1);
    }

    private void mockDefaultSorting() {
        when(sortStrategyFactory.getStrategy("id"))
                .thenReturn(taskSortStrategy);

        when(taskSortStrategy.getSort("asc"))
                .thenReturn(Sort.by("id"));
    }

    @Test
    void shouldCreateTask() {
        TaskRequest request = new TaskRequest(
                " Learn Java ",
                "Practice Java",
                null,
                1,
                null,
                null
        );

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(taskRepository.saveAndFlush(any(Task.class)))
                .thenAnswer(invocation -> {
                    Task saved = invocation.getArgument(0);
                    saved.setId(1);
                    return saved;
                });

        TaskResponse response = taskService.createTask(request);

        assertEquals(1, response.id());
        assertEquals("Learn Java", response.title());
        assertEquals(TaskStatus.TODO, response.status());
        assertEquals(1, response.userId());

        verify(taskRepository).saveAndFlush(any(Task.class));
    }

    @Test
    void shouldCreateTaskWithProvidedStatus() {
        TaskRequest request = new TaskRequest(
                "Learn Java",
                "Practice Java",
                TaskStatus.DONE,
                1,
                null,
                null
        );

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(taskRepository.saveAndFlush(any(Task.class)))
                .thenAnswer(invocation -> {
                    Task saved = invocation.getArgument(0);
                    saved.setId(1);
                    return saved;
                });

        TaskResponse response = taskService.createTask(request);

        assertEquals(TaskStatus.DONE, response.status());
    }

    @Test
    void shouldThrowExceptionWhenCreatingTaskForUnknownUser() {
        TaskRequest request = new TaskRequest(
                "Learn Java",
                "Practice Java",
                TaskStatus.TODO,
                99,
                null,
                null
        );

        when(userRepository.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.createTask(request)
        );

        verify(taskRepository, never())
                .saveAndFlush(any(Task.class));
    }

    @Test
    void shouldGetAllTasks() {
        when(taskRepository.findAll(Sort.by("id")))
                .thenReturn(List.of(task));

        List<TaskResponse> result = taskService.getAllTasks();

        assertEquals(1, result.size());
        assertEquals("Learn Java", result.getFirst().title());
    }

    @Test
    void shouldGetTaskById() {
        when(taskRepository.findById(1))
                .thenReturn(Optional.of(task));

        TaskResponse response = taskService.getTaskById(1);

        assertEquals(1, response.id());
        assertEquals("Learn Java", response.title());
    }

    @Test
    void shouldThrowExceptionWhenTaskDoesNotExist() {
        when(taskRepository.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getTaskById(99)
        );
    }

    @Test
    void shouldUpdateTask() {
        TaskRequest request = new TaskRequest(
                "Updated Java",
                "Updated description",
                TaskStatus.DONE,
                1,
                null,
                null
        );

        when(taskRepository.findById(1))
                .thenReturn(Optional.of(task));

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(taskRepository.saveAndFlush(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.updateTask(1, request);

        assertEquals("Updated Java", response.title());
        assertEquals("Updated description", response.description());
        assertEquals(TaskStatus.DONE, response.status());
    }

    @Test
    void shouldUpdateTaskWithoutChangingExistingStatus() {
        TaskRequest request = new TaskRequest(
                "Updated Java",
                "Updated description",
                null,
                1,
                null,
                null
        );

        when(taskRepository.findById(1))
                .thenReturn(Optional.of(task));

        when(userRepository.findById(1))
                .thenReturn(Optional.of(user));

        when(taskRepository.saveAndFlush(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.updateTask(1, request);

        assertEquals("Updated Java", response.title());
        assertEquals("Updated description", response.description());
        assertEquals(TaskStatus.TODO, response.status());

        verify(taskRepository).saveAndFlush(any(Task.class));
    }

    @Test
    void shouldThrowExceptionWhenUpdatingUnknownTask() {
        TaskRequest request = new TaskRequest(
                "Updated Java",
                "Description",
                TaskStatus.TODO,
                1,
                null,
                null
        );

        when(taskRepository.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.updateTask(99, request)
        );
    }

    @Test
    void shouldThrowExceptionWhenUpdatingTaskWithUnknownUser() {
        TaskRequest request = new TaskRequest(
                "Updated Java",
                "Description",
                TaskStatus.TODO,
                99,
                null,
                null
        );

        when(taskRepository.findById(1))
                .thenReturn(Optional.of(task));

        when(userRepository.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.updateTask(1, request)
        );
    }

    @Test
    void shouldUpdateTaskStatus() {
        when(taskRepository.findById(1))
                .thenReturn(Optional.of(task));

        when(taskRepository.saveAndFlush(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response =
                taskService.updateTaskStatus(1, TaskStatus.DONE);

        assertEquals(TaskStatus.DONE, response.status());
    }

    @Test
    void shouldThrowExceptionWhenUpdatingStatusOfUnknownTask() {
        when(taskRepository.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.updateTaskStatus(99, TaskStatus.DONE)
        );
    }

    @Test
    void shouldDeleteTask() {
        when(taskRepository.findById(1))
                .thenReturn(Optional.of(task));

        taskService.deleteTask(1);

        verify(taskRepository).delete(task);
    }

    @Test
    void shouldThrowExceptionWhenDeletingUnknownTask() {
        when(taskRepository.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.deleteTask(99)
        );

        verify(taskRepository, never())
                .delete(any(Task.class));
    }

    @Test
    void shouldSearchTasksWithoutFilters() {
        mockDefaultSorting();

        when(taskRepository.findAll(
                any(Specification.class),
                eq(Sort.by("id"))
        )).thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.searchTasks(null, null, "id", "asc");

        assertEquals(1, result.size());

        verify(taskRepository).findAll(
                any(Specification.class),
                eq(Sort.by("id"))
        );
    }

    @Test
    void shouldSearchTasksByStatus() {
        mockDefaultSorting();

        when(taskRepository.findAll(
                any(Specification.class),
                eq(Sort.by("id"))
        )).thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.searchTasks(TaskStatus.TODO, null, "id", "asc");

        assertEquals(1, result.size());

        verify(taskRepository).findAll(
                any(Specification.class),
                eq(Sort.by("id"))
        );
    }

    @Test
    void shouldSearchTasksByUserId() {
        mockDefaultSorting();

        when(userRepository.existsById(1))
                .thenReturn(true);

        when(taskRepository.findAll(
                any(Specification.class),
                eq(Sort.by("id"))
        )).thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.searchTasks(null, 1, "id", "asc");

        assertEquals(1, result.size());

        verify(userRepository).existsById(1);

        verify(taskRepository).findAll(
                any(Specification.class),
                eq(Sort.by("id"))
        );
    }

    @Test
    void shouldSearchTasksByUserIdAndStatus() {
        mockDefaultSorting();

        when(userRepository.existsById(1))
                .thenReturn(true);

        when(taskRepository.findAll(
                any(Specification.class),
                eq(Sort.by("id"))
        )).thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.searchTasks(TaskStatus.TODO, 1, "id", "asc");

        assertEquals(1, result.size());

        verify(userRepository).existsById(1);

        verify(taskRepository).findAll(
                any(Specification.class),
                eq(Sort.by("id"))
        );
    }

    @Test
    void shouldThrowExceptionWhenSearchingByUnknownUser() {
        when(userRepository.existsById(99))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.searchTasks(null, 99, "id", "asc")
        );

        verify(taskRepository, never()).findAll(
                any(Specification.class),
                any(Sort.class)
        );

        verifyNoInteractions(sortStrategyFactory, taskSortStrategy);
    }
}
