package uk.gov.dwp.uc.pairtest.service;

import org.springframework.stereotype.Service;

@Service
public class PricingService {

    public int calculateTotal(int adult, int child) {
        return (adult * 25) + (child * 15);
    }

    public int calculateSeats(int adult, int child) {
        return adult + child;
    }
}