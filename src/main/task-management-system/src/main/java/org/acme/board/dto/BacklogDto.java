package org.acme.board.dto;

import jakarta.validation.constraints.Size;

public class BacklogDto {
  private Long boardId;

  @Size(max = 255, message = "must not be longer than {max} characters")
  private String name;

  public BacklogDto() {}

  public BacklogDto(Long boardId, String name) {
    this.boardId = boardId;
    this.name = name;
  }

  public Long getBoardId() {
    return boardId;
  }

  public void setBoardId(Long boardId) {
    this.boardId = boardId;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }
}
