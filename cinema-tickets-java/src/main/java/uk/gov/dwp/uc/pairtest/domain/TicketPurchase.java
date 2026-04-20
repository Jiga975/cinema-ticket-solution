package uk.gov.dwp.uc.pairtest.domain;


import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketPurchase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long accountId;
    private int adultTickets;
    private int childTickets;
    private int infantTickets;
    private int totalAmount;
    private int seatsReserved;
    private String ticketPurchaseStatus;
    private int ticketPurchaseRetryCount;
}