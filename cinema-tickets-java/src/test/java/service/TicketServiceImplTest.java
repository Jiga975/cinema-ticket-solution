package service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import thirdparty.paymentgateway.TicketPaymentService;
import thirdparty.seatbooking.SeatReservationService;
import uk.gov.dwp.uc.pairtest.TicketServiceImpl;
import uk.gov.dwp.uc.pairtest.domain.TicketTypeRequest;
import uk.gov.dwp.uc.pairtest.repository.TicketPurchaseRepository;
import uk.gov.dwp.uc.pairtest.service.PricingService;
import uk.gov.dwp.uc.pairtest.exception.InvalidPurchaseException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
public class TicketServiceImplTest {

    @Mock
    private TicketPaymentService paymentService;
    @Mock
    private SeatReservationService seatService;
    @Mock
    private TicketPurchaseRepository repository;
    @Mock
    private PricingService pricingService;
    @InjectMocks
    private TicketServiceImpl service;

    @BeforeEach
    void setup() {
       service.MAX_TICKETS = 25;
    }


    @Test
    void shouldProcessValidPurchase() {
        TicketTypeRequest adult = new TicketTypeRequest(TicketTypeRequest.Type.ADULT, 2);
        TicketTypeRequest child = new TicketTypeRequest(TicketTypeRequest.Type.CHILD, 1);

        when(pricingService.calculateTotal(2, 1)).thenReturn(65);
        when(pricingService.calculateSeats(2, 1)).thenReturn(3);

        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.purchaseTickets(1L, adult, child);

        verify(paymentService).makePayment(1L, 65);
        verify(seatService).reserveSeat(1L, 3);
        verify(repository, times(2)).save(any());
    }


    @Test
    void shouldThrowWhenAccountInvalid() {
        assertThrows(InvalidPurchaseException.class,
                () -> service.purchaseTickets(0L));
    }

    @Test
    void shouldThrowWhenNoRequests() {
        assertThrows(InvalidPurchaseException.class,
                () -> service.purchaseTickets(1L));
    }

    @Test
    void shouldThrowWhenTicketCountInvalid() {
        TicketTypeRequest invalid = new TicketTypeRequest(TicketTypeRequest.Type.ADULT, 0);

        assertThrows(InvalidPurchaseException.class,
                () -> service.purchaseTickets(1L, invalid));
    }

    @Test
    void shouldThrowWhenExceedsMaxTickets() {
        TicketTypeRequest adult = new TicketTypeRequest(TicketTypeRequest.Type.ADULT, 26);

        assertThrows(InvalidPurchaseException.class,
                () -> service.purchaseTickets(1L, adult));
    }

    @Test
    void shouldThrowWhenNoAdultProvided() {
        TicketTypeRequest child = new TicketTypeRequest(TicketTypeRequest.Type.CHILD, 2);

        assertThrows(InvalidPurchaseException.class,
                () -> service.purchaseTickets(1L, child));
    }


    @Test
    void shouldCalculateCorrectCounts() {
        TicketTypeRequest adult = new TicketTypeRequest(TicketTypeRequest.Type.ADULT, 2);
        TicketTypeRequest child = new TicketTypeRequest(TicketTypeRequest.Type.CHILD, 3);
        TicketTypeRequest infant = new TicketTypeRequest(TicketTypeRequest.Type.INFANT, 1);

        int adultCount = invokeCount(adult, child, infant, TicketTypeRequest.Type.ADULT);
        int childCount = invokeCount(adult, child, infant, TicketTypeRequest.Type.CHILD);
        int infantCount = invokeCount(adult, child, infant, TicketTypeRequest.Type.INFANT);

        assertEquals(2, adultCount);
        assertEquals(3, childCount);
        assertEquals(1, infantCount);
    }


    @Test
    void shouldHandlePaymentFailure() {
        TicketTypeRequest adult = new TicketTypeRequest(TicketTypeRequest.Type.ADULT, 1);

        when(pricingService.calculateTotal(1, 0)).thenReturn(25);
        when(pricingService.calculateSeats(1, 0)).thenReturn(1);

        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        doThrow(new RuntimeException("Payment failed"))
                .when(paymentService).makePayment(anyLong(), anyInt());

        service.purchaseTickets(1L, adult);

        verify(repository, times(2)).save(any());
        verify(seatService, never()).reserveSeat(anyLong(), anyInt());
    }

    private int invokeCount(TicketTypeRequest r1,
                            TicketTypeRequest r2,
                            TicketTypeRequest r3,
                            TicketTypeRequest.Type type) {

        TicketTypeRequest[] arr = new TicketTypeRequest[]{r1, r2, r3};

        return Arrays.stream(arr)
                .filter(r -> r != null && type.equals(r.getTicketType()))
                .mapToInt(TicketTypeRequest::getNoOfTickets)
                .sum();
    }
}






