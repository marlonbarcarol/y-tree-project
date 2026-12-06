package com.ytree.accountmanagement.model;

import com.ytree.accountmanagement.domain.Statement;
import java.time.LocalDate;

public record StatementResponse(String fileName, LocalDate statementDate) {

  public static StatementResponse from(Statement statement) {
    return new StatementResponse(statement.fileName(), statement.statementDate());
  }
}
