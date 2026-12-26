package net.biyi.creditservice;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, String> {
    Optional<CreditRequest> findByRequestId(String requestId);
    List<CreditRequest> findByCustomerIdOrderByCreatedAtDesc(String customerId);
}
