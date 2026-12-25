package net.sdia.ebankservice;

import net.sdia.ebankservice.entities.BankAccount;
import net.sdia.ebankservice.repositories.BankAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.util.Date;
import java.time.Instant;
import java.util.List;

@SpringBootApplication
@EnableFeignClients
public class EBankServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(EBankServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner initAccounts(BankAccountRepository bankAccountRepository) {
        return args -> {
            List.of(
                    account("ACC-1001", "2024-10-14T09:00:00Z", 42_750.50, "CURRENT_ACCOUNT", 1L),
                    account("ACC-1002", "2025-03-21T09:00:00Z", 128_400.00, "SAVING_ACCOUNT", 1L),
                    account("ACC-2001", "2024-12-02T09:00:00Z", 18_250.00, "CURRENT_ACCOUNT", 2L),
                    account("ACC-2002", "2025-06-18T09:00:00Z", 74_900.80, "SAVING_ACCOUNT", 2L),
                    account("ACC-3001", "2025-01-19T09:00:00Z", 11_600.00, "CURRENT_ACCOUNT", 3L),
                    account("ACC-3002", "2025-02-07T09:00:00Z", 56_320.00, "SAVING_ACCOUNT", 3L)
            ).forEach(bankAccountRepository::save);
        };
    }

    private static BankAccount account(String id, String openedAt, double balance, String type, Long customerId) {
        return new BankAccount(id, Date.from(Instant.parse(openedAt)), balance, type, customerId, null);
    }
}
