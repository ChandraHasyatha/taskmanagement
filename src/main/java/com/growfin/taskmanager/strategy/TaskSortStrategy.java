
package com.growfin.taskmanager.strategy;

import org.springframework.data.domain.Sort;

public interface TaskSortStrategy {

    Sort getSort(String direction);
}
