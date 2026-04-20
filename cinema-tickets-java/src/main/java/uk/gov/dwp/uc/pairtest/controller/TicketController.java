package uk.gov.dwp.uc.pairtest.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uk.gov.dwp.uc.pairtest.TicketService;
import uk.gov.dwp.uc.pairtest.TicketServiceImpl;
import uk.gov.dwp.uc.pairtest.domain.TicketTypeRequest;
import uk.gov.dwp.uc.pairtest.dto.ApiResponseDto;
import uk.gov.dwp.uc.pairtest.helper.AppConstant;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService service;

    public TicketController(TicketServiceImpl service) {
        this.service = service;
    }

    @PostMapping("/purchase")
    public ResponseEntity<ApiResponseDto> purchaseV2(
            @RequestParam Long accountId,
            @RequestBody TicketTypeRequest[] requests) {

        service.purchaseTickets(accountId, requests);

        return ResponseEntity.ok(
                new ApiResponseDto<>(
                        AppConstant.SUCCESS_200,
                        AppConstant.SUCCESS_STRING,
                        "Success"
                )
        );
    }
}
