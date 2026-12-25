package com.growfin.taskmanager.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

@Entity
@Table(name = "tasks",
        indexes = {
                @Index(name = "idx_tasks_user_id", columnList = "user_id"),
                @Index(name = "idx_tasks_status", columnList = "status"),
                @Index(name = "idx_tasks_status_id", columnList = "status,id"),
                @Index(name = "idx_tasks_user_id_id", columnList = "user_id,id"),
                @Index(name = "idx_tasks_due_date", columnList = "due_date")
        })
public class Task {

    // Unique task ID
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Task title
    @Column(nullable = false, length = 150)
    private String title;

    // Task description
    @Column(length = 1000)
    private String description;

    // Current task status, stored as text (TODO / IN_PROGRESS / DONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    // User assigned to the task (many tasks -> one user)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_tasks_user"))
    private User user;

    // Task deadline (date only, optional)
    @Column(name = "due_date")
    private LocalDate dueDate;

    // Optional task deadline time
    @Column(name = "due_time")
    private LocalTime dueTime;

    // Task creation time (set automatically)
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Last update time (set automatically)
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // No-argument constructor (required by JPA)
    public Task() {
    }

    public Task(String title, String description, TaskStatus status,
                User user, LocalDate dueDate, LocalTime dueTime) {
        this.title = title;
        this.description = description;
        this.status = status;
        this.user = user;
        this.dueDate = dueDate;
        this.dueTime = dueTime;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalTime getDueTime() {
        return dueTime;
    }

    public void setDueTime(LocalTime dueTime) {
        this.dueTime = dueTime;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}

