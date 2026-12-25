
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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaskService taskService;

    private User user;
    private Task task;

    @BeforeEach
    void setUp() {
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

        verify(taskRepository, never()).saveAndFlush(any(Task.class));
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

        verify(taskRepository, never()).delete(any(Task.class));
    }

    @Test
    void shouldSearchTasksWithoutFilters() {
        when(taskRepository.findAll(Sort.by("id")))
                .thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.searchTasks(null, null);

        assertEquals(1, result.size());
        verify(taskRepository).findAll(Sort.by("id"));
    }

    @Test
    void shouldSearchTasksByStatus() {
        when(taskRepository.findByStatus(
                TaskStatus.TODO, Sort.by("id")))
                .thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.searchTasks(TaskStatus.TODO, null);

        assertEquals(1, result.size());
        verify(taskRepository)
                .findByStatus(TaskStatus.TODO, Sort.by("id"));
    }

    @Test
    void shouldSearchTasksByUserId() {
        when(userRepository.existsById(1))
                .thenReturn(true);

        when(taskRepository.findByUser_Id(1, Sort.by("id")))
                .thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.searchTasks(null, 1);

        assertEquals(1, result.size());
    }

    @Test
    void shouldSearchTasksByUserIdAndStatus() {
        when(userRepository.existsById(1))
                .thenReturn(true);

        when(taskRepository.findByUser_IdAndStatus(
                1, TaskStatus.TODO, Sort.by("id")))
                .thenReturn(List.of(task));

        List<TaskResponse> result =
                taskService.searchTasks(TaskStatus.TODO, 1);

        assertEquals(1, result.size());
    }

    @Test
    void authenticatedUserOwnsCreatedTaskEvenWhenBodyNamesAnotherUser() {
        TaskRequest request = new TaskRequest("Owned", null, null, 99, null, null);
        when(userRepository.findById(1)).thenReturn(Optional.of(user));
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(invocation -> {
            Task saved = invocation.getArgument(0);
            saved.setId(2);
            return saved;
        });
        TaskResponse response = taskService.createTaskForUser(request, 1);
        assertEquals(1, response.userId());
        verify(userRepository).findById(1);
        verify(userRepository, never()).findById(99);
    }

    @Test
    void authenticatedUserCanReadOnlyOwnedTask() {
        when(taskRepository.findByIdAndUser_Id(1, 1)).thenReturn(Optional.of(task));
        assertEquals(1, taskService.getTaskById(1, 1).userId());
        when(taskRepository.findByIdAndUser_Id(1, 2)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> taskService.getTaskById(1, 2));
    }

    @Test
    void authenticatedUserCanUpdateOwnedTaskWithoutTransferringOwnership() {
        when(taskRepository.findByIdAndUser_Id(1, 1)).thenReturn(Optional.of(task));
        when(taskRepository.saveAndFlush(task)).thenReturn(task);
        TaskRequest request = new TaskRequest("Changed", "Details", TaskStatus.DONE, 2, null, null);
        TaskResponse response = taskService.updateTask(1, request, 1);
        assertEquals("Changed", response.title());
        assertEquals(1, response.userId());
        assertEquals(TaskStatus.DONE, response.status());
        verify(userRepository, never()).findById(2);
    }

    @Test
    void authenticatedUserCanUpdateOwnedTaskWithoutChangingOptionalStatus() {
        when(taskRepository.findByIdAndUser_Id(1, 1)).thenReturn(Optional.of(task));
        when(taskRepository.saveAndFlush(task)).thenReturn(task);
        TaskRequest request = new TaskRequest("Changed", null, null, 1, null, null);
        assertEquals(TaskStatus.TODO, taskService.updateTask(1, request, 1).status());
    }

    @Test
    void authenticatedUserCanChangeStatusAndDeleteOnlyOwnedTask() {
        when(taskRepository.findByIdAndUser_Id(1, 1)).thenReturn(Optional.of(task));
        when(taskRepository.saveAndFlush(task)).thenReturn(task);
        assertEquals(TaskStatus.DONE,
                taskService.updateTaskStatus(1, TaskStatus.DONE, 1).status());
        taskService.deleteTask(1, 1);
        verify(taskRepository).delete(task);
        when(taskRepository.findByIdAndUser_Id(1, 2)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> taskService.deleteTask(1, 2));
    }

    @Test
    void authenticatedTaskSearchIsScopedAndRejectsAnotherUserFilter() {
        when(taskRepository.findByUser_Id(1, Sort.by("id"))).thenReturn(List.of(task));
        assertEquals(1, taskService.searchTasks(null, null, 1).size());
        when(taskRepository.findByUser_IdAndStatus(1, TaskStatus.TODO, Sort.by("id")))
                .thenReturn(List.of(task));
        assertEquals(1, taskService.searchTasks(TaskStatus.TODO, 1, 1).size());
        assertThrows(ResourceNotFoundException.class,
                () -> taskService.searchTasks(null, 2, 1));
    }

    @Test
    void cursorPageUsesNewestFirstAndReturnsCursorWhenAnotherPageExists() {
        Task newest = new Task("new", null, TaskStatus.TODO, user, null, null); newest.setId(3);
        Task middle = new Task("middle", null, TaskStatus.TODO, user, null, null); middle.setId(2);
        Task oldest = new Task("old", null, TaskStatus.TODO, user, null, null); oldest.setId(1);
        when(taskRepository.findByUser_IdOrderByIdDesc(1, PageRequest.of(0, 3)))
                .thenReturn(List.of(newest, middle, oldest));
        TaskPageResponse page = taskService.searchTaskPage(null, null, 1, 2, null);
        assertEquals(2, page.items().size());
        assertEquals("2", page.nextCursor());
    }

    @Test
    void cursorPageWithoutMoreRowsHasNullCursor() {
        when(taskRepository.findByUser_IdAndIdLessThanOrderByIdDesc(1, 1, PageRequest.of(0, 3)))
                .thenReturn(List.of(task));
        TaskPageResponse page = taskService.searchTaskPage(null, null, 1, 2, 1);
        assertNull(page.nextCursor());
    }

    @Test
    void statusCursorPageSupportsFirstAndFollowingPages() {
        when(taskRepository.findByUser_IdAndStatusOrderByIdDesc(1, TaskStatus.TODO, PageRequest.of(0, 2)))
                .thenReturn(List.of(task));
        assertNull(taskService.searchTaskPage(TaskStatus.TODO, null, 1, 1, null).nextCursor());
        when(taskRepository.findByUser_IdAndStatusAndIdLessThanOrderByIdDesc(
                1, TaskStatus.TODO, 2, PageRequest.of(0, 101))).thenReturn(List.of(task));
        assertEquals(1, taskService.searchTaskPage(TaskStatus.TODO, null, 1, 500, 2).items().size());
    }

    @Test
    void cursorLimitIsClampedAndUserFilterCannotEscapeOwnership() {
        when(taskRepository.findByUser_IdOrderByIdDesc(1, PageRequest.of(0, 2)))
                .thenReturn(List.of(task));
        assertEquals(1, taskService.searchTaskPage(null, null, 1, -5, null).items().size());
        when(taskRepository.findByUser_IdOrderByIdDesc(1, PageRequest.of(0, 101)))
                .thenReturn(List.of(task));
        assertEquals(1, taskService.searchTaskPage(null, null, 1, 200, null).items().size());
        assertThrows(ResourceNotFoundException.class,
                () -> taskService.searchTaskPage(null, 2, 1, 20, null));
    }

    @Test
    void shouldThrowExceptionWhenSearchingByUnknownUser() {
        when(userRepository.existsById(99))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.searchTasks(null, 99)
        );

        verify(taskRepository, never())
                .findByUser_Id(anyInt(), any(Sort.class));
    }
}
