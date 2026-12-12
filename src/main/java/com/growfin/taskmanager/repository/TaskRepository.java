
package com.growfin.taskmanager.repository;

import com.growfin.taskmanager.model.Task;
import com.growfin.taskmanager.model.TaskStatus;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends
        JpaRepository<Task, Integer>,
        JpaSpecificationExecutor<Task> {

    @Override
    @EntityGraph(attributePaths = "user")
    List<Task> findAll(Sort sort);

    @Override
    @EntityGraph(attributePaths = "user")
    Optional<Task> findById(Integer id);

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

    long countByUser_IdAndStatus(
            Integer userId,
            TaskStatus status
    );
}
