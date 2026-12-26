package net.sdia.customerservice;

import net.sdia.customerservice.entities.Customer;
import net.sdia.customerservice.repositories.CustomerRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CustomerServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner initCustomers(CustomerRepository customerRepository,
                                    @Value("${app.demo-seed.enabled:false}") boolean demoSeedEnabled) {
        return args -> {
            customerRepository.save(new Customer(null, "Yasser El Amrani", "yasser@example.test"));
            customerRepository.save(new Customer(null, "Imane Benali", "imane@example.test"));
            customerRepository.save(new Customer(null, "Salma Idrissi", "salma@example.test"));
            if (demoSeedEnabled) {
                customerRepository.save(new Customer(null, "Amina El Fassi", "amina@example.test"));
                customerRepository.save(new Customer(null, "Rachid Berrada", "rachid@example.test"));
                customerRepository.save(new Customer(null, "Nadia Benjelloun", "nadia@example.test"));
            }
        };
    }
}
