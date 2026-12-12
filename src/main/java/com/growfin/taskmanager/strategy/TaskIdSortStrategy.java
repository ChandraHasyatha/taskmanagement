
package com.growfin.taskmanager.strategy;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component("idSort")
public class TaskIdSortStrategy implements TaskSortStrategy {

    @Override
    public Sort getSort(String direction) {
        return Sort.by(
                direction.equalsIgnoreCase("desc")
                        ? Sort.Direction.DESC
                        : Sort.Direction.ASC,
                "id"
        );
    }
}
