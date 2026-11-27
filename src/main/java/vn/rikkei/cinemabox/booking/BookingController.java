package vn.rikkei.cinemabox.booking;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /** POST /api/bookings – Đặt vé */
    @PostMapping
    public ResponseEntity<BookingResponse> book(@Valid @RequestBody CreateBookingRequest req) {
        BookingResponse response = bookingService.book(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}

