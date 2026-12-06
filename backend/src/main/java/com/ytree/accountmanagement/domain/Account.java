package com.ytree.accountmanagement.domain;

import com.ytree.accountmanagement.domain.exception.StatementDatedInFutureException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * The client's holding with one Provider. It holds at most one Statement, and refuses one dated
 * after today.
 *
 * <p>A JPA entity. Hibernate gives it its id when it is saved, and the database numbers it, see
 * {@link #position}. Its Status is not stored: {@link AccountSummary#statusOn} derives it.
 */
@Entity
public class Account {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  private Client client;

  @ManyToOne(optional = false)
  private Provider provider;

  /**
   * The order the account was added in, which is the order the accounts are listed in. An identity
   * column: the database sets it on insert, so the app only sorts by it.
   */
  @Column(insertable = false, updatable = false)
  private Integer position;

  private Statement statement;

  /** For JPA only. */
  protected Account() {}

  private Account(Client client, Provider provider) {
    this.client = Objects.requireNonNull(client, "client");
    this.provider = Objects.requireNonNull(provider, "provider");
  }

  /** A new account for the client, with no statement yet. */
  public static Account open(Client client, Provider provider) {
    return new Account(client, provider);
  }

  public Provider provider() {
    return provider;
  }

  /** Null until a statement is uploaded. */
  public Statement statement() {
    return statement;
  }

  /**
   * Replaces any previous statement: an account holds at most one. An already old statement is
   * accepted and shows as Outdated, so the client can see what they sent.
   *
   * @throws StatementDatedInFutureException the statement is dated after today
   */
  public void attach(Statement newStatement, LocalDate today) {
    Objects.requireNonNull(newStatement, "statement");
    if (newStatement.isDatedAfter(today)) {
      throw new StatementDatedInFutureException();
    }
    this.statement = newStatement;
  }
}
