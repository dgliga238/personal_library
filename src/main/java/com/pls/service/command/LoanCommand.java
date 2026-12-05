package com.pls.service.command;

import com.pls.domain.entity.Loan;

/**
 * Command pattern: one loan operation (lend, return) packed into an object.
 * Whoever runs it (a CommandExecutor) does not need to know what it does.
 */
public interface LoanCommand {

    Loan execute();

    // A short text for the log, e.g. "user 7 LEND copy 42". No personal data.
    String describe();
}
