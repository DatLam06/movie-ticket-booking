package com.example.movieticketbooking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "ticket.server.enabled=false")
class MovieTicketBookingApplicationTests {

    @Test
    void contextLoads() {
    }

}

