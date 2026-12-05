package com.pls.service.command;

import com.pls.domain.entity.Loan;

public class SimpleCommandExecutor implements CommandExecutor {

    @Override
    public Loan execute(LoanCommand command) {
        return command.execute();
    }
}
