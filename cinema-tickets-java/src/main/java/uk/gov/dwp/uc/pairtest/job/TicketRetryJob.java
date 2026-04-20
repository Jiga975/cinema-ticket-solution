
package uk.gov.dwp.uc.pairtest.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import uk.gov.dwp.uc.pairtest.domain.TicketPurchase;
import uk.gov.dwp.uc.pairtest.helper.AppConstant;
import uk.gov.dwp.uc.pairtest.repository.TicketPurchaseRepository;
import uk.gov.dwp.uc.pairtest.TicketServiceImpl;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class TicketRetryJob {

    private final TicketPurchaseRepository repository;
    private final TicketServiceImpl ticketService;

    private static final int MAX_RETRY = 3;

    @Scheduled(fixedDelayString = "${retry.job.delay:30000}")
    public void retryFailedTickets() {

        List<TicketPurchase> failedTickets =
                repository.findByTicketPurchaseStatusAndTicketPurchaseRetryCountLessThan(
                        AppConstant.FAILED_STRING,
                        MAX_RETRY
                );

        if (failedTickets.isEmpty()) {
            return;
        }

        log.info("Retrying {} failed tickets", failedTickets.size());

        for (TicketPurchase ticket : failedTickets) {
            log.info("Retrying ticket id {} attempt {}",
                    ticket.getId(),
                    ticket.getTicketPurchaseRetryCount() + 1);

            ticketService.retryTicket(ticket);
        }
    }
}