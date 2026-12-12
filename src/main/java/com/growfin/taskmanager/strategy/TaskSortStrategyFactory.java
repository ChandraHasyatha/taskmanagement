
package com.growfin.taskmanager.strategy;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class TaskSortStrategyFactory {

    private final Map<String, TaskSortStrategy> strategies;

    public TaskSortStrategyFactory(
            Map<String, TaskSortStrategy> strategies) {
        this.strategies = strategies;
    }

    public TaskSortStrategy getStrategy(String sortBy) {

        String key = switch (sortBy.toLowerCase()) {
            case "title" -> "titleSort";
            case "duedate" -> "dueDateSort";
            default -> "idSort";
        };

        return strategies.get(key);
    }
}
