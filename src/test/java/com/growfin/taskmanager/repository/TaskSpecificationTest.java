
package com.growfin.taskmanager.repository;

import com.growfin.taskmanager.model.Task;
import com.growfin.taskmanager.model.TaskStatus;

import org.junit.jupiter.api.Test;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

class TaskSpecificationTest {

    @Test
    void shouldCreateStatusSpecification() {

        Root<Task> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);

        Path<Object> statusPath = mock(Path.class);
        Predicate expectedPredicate = mock(Predicate.class);

        when(root.get("status")).thenReturn(statusPath);

        when(criteriaBuilder.equal(statusPath, TaskStatus.TODO))
                .thenReturn(expectedPredicate);

        Specification<Task> specification =
                TaskSpecification.hasStatus(TaskStatus.TODO);

        Predicate result = specification.toPredicate(
                root,
                query,
                criteriaBuilder
        );

        assertSame(expectedPredicate, result);

        verify(root).get("status");

        verify(criteriaBuilder).equal(
                statusPath,
                TaskStatus.TODO
        );
    }

    @Test
    void shouldCreateUserSpecification() {

        Root<Task> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);

        Path<Object> userPath = mock(Path.class);
        Path<Object> userIdPath = mock(Path.class);

        Predicate expectedPredicate = mock(Predicate.class);

        when(root.get("user")).thenReturn(userPath);
        when(userPath.get("id")).thenReturn(userIdPath);

        when(criteriaBuilder.equal(userIdPath, 1))
                .thenReturn(expectedPredicate);

        Specification<Task> specification =
                TaskSpecification.belongsToUser(1);

        Predicate result = specification.toPredicate(
                root,
                query,
                criteriaBuilder
        );

        assertSame(expectedPredicate, result);

        verify(root).get("user");
        verify(userPath).get("id");

        verify(criteriaBuilder).equal(userIdPath, 1);
    }
}
