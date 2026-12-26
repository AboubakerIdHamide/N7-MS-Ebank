package net.sdia.creditservice.repositories;

import net.sdia.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    List<CreditRequest> findByCustomerIdOrderBySubmittedAtDesc(Long customerId);
    List<CreditRequest> findAllByOrderBySubmittedAtDesc();
    boolean existsByReference(String reference);
}
