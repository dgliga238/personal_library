package com.pls.service.command;

import com.pls.domain.entity.Loan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Decorator pattern: has the same interface as the executor it wraps, passes every command on to it,
 * and adds logging before and after. The wrapped executor and the commands do not change.
 */
public class LoggingCommandExecutor implements CommandExecutor {

    private static final Logger log = LoggerFactory.getLogger(LoggingCommandExecutor.class);

    private final CommandExecutor wrapped;

    public LoggingCommandExecutor(CommandExecutor wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public Loan execute(LoanCommand command) {
        long start = System.currentTimeMillis();
        log.info("Start: {}", command.describe());
        try {
            Loan loan = wrapped.execute(command);
            log.info("Done: {} ({} ms)", command.describe(), System.currentTimeMillis() - start);
            return loan;
        } catch (RuntimeException e) {
            log.warn("Failed: {} - {}", command.describe(), e.getMessage());
            throw e;
        }
    }
}
