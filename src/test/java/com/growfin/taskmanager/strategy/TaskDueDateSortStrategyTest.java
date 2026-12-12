
package com.growfin.taskmanager.strategy;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.*;

class TaskDueDateSortStrategyTest {

    private final TaskDueDateSortStrategy strategy =
            new TaskDueDateSortStrategy();

    @Test
    void shouldSortByDueDateAscending() {
        Sort sort = strategy.getSort("asc");

        Sort.Order order = sort.getOrderFor("dueDate");

        assertNotNull(order);
        assertEquals(Sort.Direction.ASC, order.getDirection());
    }

    @Test
    void shouldSortByDueDateDescending() {
        Sort sort = strategy.getSort("desc");

        Sort.Order order = sort.getOrderFor("dueDate");

        assertNotNull(order);
        assertEquals(Sort.Direction.DESC, order.getDirection());
    }
}
