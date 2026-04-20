package uk.gov.dwp.uc.pairtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uk.gov.dwp.uc.pairtest.domain.TicketPurchase;

import java.util.List;

public interface TicketPurchaseRepository extends JpaRepository<TicketPurchase, Long> {
    List<TicketPurchase> findByTicketPurchaseStatusAndTicketPurchaseRetryCountLessThan(String ticketPurchaseStatus, int retryCount);
}
