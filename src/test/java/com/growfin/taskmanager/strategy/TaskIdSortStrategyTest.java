
package com.growfin.taskmanager.strategy;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.*;

class TaskIdSortStrategyTest {

    private final TaskIdSortStrategy strategy =
            new TaskIdSortStrategy();

    @Test
    void shouldSortByIdAscending() {
        Sort sort = strategy.getSort("asc");

        Sort.Order order = sort.getOrderFor("id");

        assertNotNull(order);
        assertEquals(Sort.Direction.ASC, order.getDirection());
    }

    @Test
    void shouldSortByIdDescending() {
        Sort sort = strategy.getSort("desc");

        Sort.Order order = sort.getOrderFor("id");

        assertNotNull(order);
        assertEquals(Sort.Direction.DESC, order.getDirection());
    }
}
