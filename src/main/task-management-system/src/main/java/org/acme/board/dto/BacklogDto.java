package org.acme.board.dto;

public class BacklogDto {
  private Long boardId;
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
