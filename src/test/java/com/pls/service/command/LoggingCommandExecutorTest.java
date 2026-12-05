package com.pls.service.command;

import com.pls.domain.entity.Loan;
import com.pls.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoggingCommandExecutorTest {

    private final CommandExecutor wrapped = mock(CommandExecutor.class);
    private final CommandExecutor decorator = new LoggingCommandExecutor(wrapped);
    private final LoanCommand command = mock(LoanCommand.class);

    @Test
    @DisplayName("the decorator passes the command to the executor it wraps and returns its result")
    void passesCommandOn() {
        Loan loan = mock(Loan.class);
        when(command.describe()).thenReturn("user 7 LEND copy 42");
        when(wrapped.execute(command)).thenReturn(loan);

        Loan result = decorator.execute(command);

        assertSame(loan, result);
        verify(wrapped).execute(command);
    }

    @Test
    @DisplayName("a failing command still fails: the decorator logs it and passes the error on")
    void passesErrorsOn() {
        when(command.describe()).thenReturn("user 7 LEND copy 42");
        when(wrapped.execute(command)).thenThrow(new BusinessRuleException("This copy is already on loan"));

        assertThrows(BusinessRuleException.class, () -> decorator.execute(command));
    }

    @Test
    @DisplayName("SimpleCommandExecutor just runs the command")
    void simpleExecutorRunsCommand() {
        Loan loan = mock(Loan.class);
        when(command.execute()).thenReturn(loan);

        assertSame(loan, new SimpleCommandExecutor().execute(command));
    }
}
