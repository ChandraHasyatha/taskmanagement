
package com.growfin.taskmanager.repository;

import com.growfin.taskmanager.model.Task;
import com.growfin.taskmanager.model.TaskStatus;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Task, Integer> {

    @Override
    @EntityGraph(attributePaths = "user")
    List<Task> findAll(Sort sort);

    @Override
    @EntityGraph(attributePaths = "user")
    Optional<Task> findById(Integer id);

    @EntityGraph(attributePaths = "user")
    Optional<Task> findByIdAndUser_Id(Integer id, Integer userId);

    @EntityGraph(attributePaths = "user")
    List<Task> findByStatus(TaskStatus status, Sort sort);

    @EntityGraph(attributePaths = "user")
    List<Task> findByUser_Id(Integer userId, Sort sort);

    @EntityGraph(attributePaths = "user")
    List<Task> findByUser_IdAndStatus(
            Integer userId,
            TaskStatus status,
            Sort sort
    );

    @EntityGraph(attributePaths = "user")
    List<Task> findByUser_IdOrderByIdDesc(Integer userId, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    List<Task> findByUser_IdAndIdLessThanOrderByIdDesc(Integer userId, Integer cursor, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    List<Task> findByUser_IdAndStatusOrderByIdDesc(Integer userId, TaskStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "user")
    List<Task> findByUser_IdAndStatusAndIdLessThanOrderByIdDesc(
            Integer userId, TaskStatus status, Integer cursor, Pageable pageable);

    long countByUser_IdAndStatus(
            Integer userId,
            TaskStatus status
    );
}
