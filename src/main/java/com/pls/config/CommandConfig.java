package com.pls.config;

import com.pls.service.command.CommandExecutor;
import com.pls.service.command.LoggingCommandExecutor;
import com.pls.service.command.SimpleCommandExecutor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CommandConfig {

    // Decorator: the simple executor is wrapped in the logging one.
    @Bean
    public CommandExecutor commandExecutor() {
        return new LoggingCommandExecutor(new SimpleCommandExecutor());
    }
}
