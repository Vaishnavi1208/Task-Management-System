package org.acme.task.dto;

import java.util.List;

/** One page of tasks, and the number of tasks on all pages together. */
public class TaskPage {
  private final List<TaskResponse> data;
  private final int page;
  private final int size;
  private final long total;

  public TaskPage(List<TaskResponse> data, int page, int size, long total) {
    this.data = data;
    this.page = page;
    this.size = size;
    this.total = total;
  }

  public List<TaskResponse> getData() {
    return data;
  }

  public int getPage() {
    return page;
  }

  public int getSize() {
    return size;
  }

  public long getTotal() {
    return total;
  }
}
