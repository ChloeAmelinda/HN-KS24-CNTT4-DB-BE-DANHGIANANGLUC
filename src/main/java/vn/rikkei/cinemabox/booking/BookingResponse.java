package vn.rikkei.cinemabox.booking;

import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long customerId,
        String customerName,
        Long showtimeId,
        String movieTitle,
        LocalDateTime startTime,
        Integer quantity,
        Long totalAmount,
        String status,
        String paymentRef,
        LocalDateTime createdAt
) {
    public static BookingResponse from(Booking b) {
        return new BookingResponse(
                b.getId(),
                b.getCustomer().getId(),
                b.getCustomer().getFullName(),
                b.getShowtime().getId(),
                b.getShowtime().getMovie().getTitle(),
                b.getShowtime().getStartTime(),
                b.getQuantity(),
                b.getTotalAmount(),
                b.getStatus(),
                b.getPaymentRef(),
                b.getCreatedAt()
        );
    }
}

