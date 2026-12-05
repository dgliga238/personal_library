package com.pls.service.command;

import com.pls.domain.entity.Loan;

/**
 * Runs a loan command. Two implementations: SimpleCommandExecutor just runs it;
 * LoggingCommandExecutor (Decorator pattern) wraps another executor and adds logging around it.
 */
public interface CommandExecutor {

    Loan execute(LoanCommand command);
}
