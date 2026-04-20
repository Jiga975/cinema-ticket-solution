package uk.gov.dwp.uc.pairtest;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import thirdparty.paymentgateway.TicketPaymentService;
import thirdparty.seatbooking.SeatReservationService;
import uk.gov.dwp.uc.pairtest.domain.TicketTypeRequest;
import uk.gov.dwp.uc.pairtest.domain.TicketPurchase;
import uk.gov.dwp.uc.pairtest.helper.AppConstant;

import uk.gov.dwp.uc.pairtest.repository.TicketPurchaseRepository;
import uk.gov.dwp.uc.pairtest.service.PricingService;
import uk.gov.dwp.uc.pairtest.exception.InvalidPurchaseException;

import java.util.Arrays;



@Service
@RequiredArgsConstructor
@Slf4j
public class TicketServiceImpl implements TicketService {


    @Value("${maximum.ticket.number:25}")
    public int MAX_TICKETS;

    private final TicketPaymentService paymentService;
    private final SeatReservationService seatService;

    private final TicketPurchaseRepository repository;
    private final PricingService pricingService;

    @Override
    @Async
    public void purchaseTickets(Long accountId, TicketTypeRequest... requests) {

        log.info("Request Purchase tickets for account {}, ticket request {}", accountId, Arrays.toString(requests));

        validate(accountId, requests);

        int adult = count(requests, TicketTypeRequest.Type.ADULT);
        int child = count(requests, TicketTypeRequest.Type.CHILD);
        int infant = count(requests, TicketTypeRequest.Type.INFANT);

        int totalTickets = adult + child + infant;

        if (totalTickets > MAX_TICKETS) {
            throw new InvalidPurchaseException("Max 25 tickets allowed");
        }

        if (adult == 0 && (child > 0 || infant > 0)) {
            throw new InvalidPurchaseException("Only Adults can purchase ticket");
        }


        int totalAmount = pricingService.calculateTotal(adult, child);
        int seats = pricingService.calculateSeats(adult, child);

        TicketPurchase ticket = repository.save(
                TicketPurchase.builder()
                        .accountId(accountId)
                        .adultTickets(adult)
                        .childTickets(child)
                        .infantTickets(infant)
                        .totalAmount(totalAmount)
                        .seatsReserved(seats)
                        .ticketPurchaseStatus(AppConstant.PENDING_STRING)
                        .ticketPurchaseRetryCount(0)
                        .build()
        );

        log.info("saved ticket for account {},{}", accountId, ticket);

        processExternalServices(ticket);
    }

    private void processExternalServices(TicketPurchase ticket) {
        try {
            paymentService.makePayment(ticket.getAccountId(), ticket.getTotalAmount());
            seatService.reserveSeat(ticket.getAccountId(), ticket.getSeatsReserved());

            ticket.setTicketPurchaseStatus(AppConstant.SUCCESS_STRING);

            log.info("Purchase successful for account {}", ticket.getAccountId());

        } catch (Exception ex) {
            ticket.setTicketPurchaseStatus(AppConstant.FAILED_STRING);
            ticket.setTicketPurchaseRetryCount(ticket.getTicketPurchaseRetryCount() + 1);

            log.error("Purchase failed for account {}: {}",
                    ticket.getAccountId(), ex.getMessage());
        }

        repository.save(ticket);
    }

    public void retryTicket(TicketPurchase ticket) {
        processExternalServices(ticket);
    }

    private void validate(Long accountId, TicketTypeRequest... requests) {
        if (accountId == null || accountId <= 0) {
            throw new InvalidPurchaseException("Invalid account");
        }

        if (requests == null || requests.length == 0) {
            throw new InvalidPurchaseException("No tickets provided");
        }

        if (Arrays.stream(requests).anyMatch(r -> r.getNoOfTickets() <= 0)) {
            throw new InvalidPurchaseException("Invalid ticket count");
        }
    }

    private int count(TicketTypeRequest[] requests, TicketTypeRequest.Type type) {
        return Arrays.stream(requests)
                .filter(r -> r != null && type.equals(r.getTicketType()))
                .mapToInt(TicketTypeRequest::getNoOfTickets)
                .sum();
    }
}