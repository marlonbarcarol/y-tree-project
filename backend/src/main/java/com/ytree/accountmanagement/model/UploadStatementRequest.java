package com.ytree.accountmanagement.model;

import com.ytree.accountmanagement.domain.Statement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record UploadStatementRequest(@NotBlank String fileName, @NotNull LocalDate statementDate) {

  public Statement toStatement() {
    return new Statement(fileName, statementDate);
  }
}
