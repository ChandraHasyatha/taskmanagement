
package com.growfin.taskmanager.strategy;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.*;

class TaskTitleSortStrategyTest {

    private final TaskTitleSortStrategy strategy =
            new TaskTitleSortStrategy();

    @Test
    void shouldSortByTitleAscending() {
        Sort sort = strategy.getSort("asc");

        Sort.Order order = sort.getOrderFor("title");

        assertNotNull(order);
        assertEquals(Sort.Direction.ASC, order.getDirection());
    }

    @Test
    void shouldSortByTitleDescending() {
        Sort sort = strategy.getSort("desc");

        Sort.Order order = sort.getOrderFor("title");

        assertNotNull(order);
        assertEquals(Sort.Direction.DESC, order.getDirection());
    }
}

