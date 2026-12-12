
package com.growfin.taskmanager.strategy;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TaskSortStrategyFactoryTest {

    private final TaskIdSortStrategy idStrategy =
            new TaskIdSortStrategy();

    private final TaskTitleSortStrategy titleStrategy =
            new TaskTitleSortStrategy();

    private final TaskDueDateSortStrategy dueDateStrategy =
            new TaskDueDateSortStrategy();

    private final TaskSortStrategyFactory factory =
            new TaskSortStrategyFactory(
                    Map.of(
                            "idSort", idStrategy,
                            "titleSort", titleStrategy,
                            "dueDateSort", dueDateStrategy
                    )
            );

    @Test
    void shouldReturnIdStrategyByDefault() {
        assertSame(idStrategy, factory.getStrategy("id"));
    }

    @Test
    void shouldReturnTitleStrategy() {
        assertSame(titleStrategy, factory.getStrategy("title"));
    }

    @Test
    void shouldReturnDueDateStrategy() {
        assertSame(dueDateStrategy, factory.getStrategy("dueDate"));
    }

    @Test
    void shouldReturnIdStrategyForUnknownSortField() {
        assertSame(idStrategy, factory.getStrategy("unknown"));
    }
}
