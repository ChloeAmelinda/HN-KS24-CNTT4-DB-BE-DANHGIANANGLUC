package vn.rikkei.cinemabox.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;
import vn.rikkei.cinemabox.customer.Customer;
import vn.rikkei.cinemabox.customer.CustomerRepository;
import vn.rikkei.cinemabox.payment.PaymentGateway;
import vn.rikkei.cinemabox.showtime.Showtime;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@Service
@Transactional(readOnly = true)
public class BookingService {

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final ShowtimeRepository showtimeRepository;
    private final PaymentGateway paymentGateway;

    public BookingService(BookingRepository bookingRepository,
                          CustomerRepository customerRepository,
                          ShowtimeRepository showtimeRepository,
                          PaymentGateway paymentGateway) {
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.showtimeRepository = showtimeRepository;
        this.paymentGateway = paymentGateway;
    }

    /**
     * Đặt vé:
     * 1. Kiểm tra khách hàng và suất chiếu tồn tại (lock suất chiếu ngay).
     * 2. Kiểm tra còn đủ ghế, ném 409 nếu không.
     * 3. Tính tổng tiền; giảm 10% cho thành viên GOLD.
     * 4. Gọi PaymentGateway – nếu thất bại, transaction tự rollback, trả 502.
     * 5. Lưu Booking, trừ available_seats, trả BookingResponse 201.
     */
    @Transactional
    public BookingResponse book(CreateBookingRequest req) {
        // 1. Tìm khách hàng
        Customer customer = customerRepository.findById(req.customerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy khách hàng id=" + req.customerId()));

        // 2. Tìm suất chiếu với PESSIMISTIC_WRITE lock (chống race condition)
        Showtime showtime = showtimeRepository.findByIdWithLock(req.showtimeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy suất chiếu id=" + req.showtimeId()));

        // 3. Kiểm tra còn đủ ghế
        if (showtime.getAvailableSeats() < req.quantity()) {
            throw new NotEnoughSeatsException(
                    "Suất chiếu id=" + req.showtimeId()
                    + " chỉ còn " + showtime.getAvailableSeats() + " ghế, yêu cầu " + req.quantity());
        }

        // 4. Tính tổng tiền (giảm 10% nếu GOLD)
        long rawAmount = (long) showtime.getPrice() * req.quantity();
        long totalAmount = "GOLD".equals(customer.getMemberLevel())
                ? Math.round(rawAmount * 0.9)
                : rawAmount;

        // 5. Gọi payment gateway (PaymentFailedException sẽ rollback transaction)
        String paymentRef = paymentGateway.charge(customer.getId(), totalAmount);

        // 6. Trừ ghế và tạo booking
        showtime.setAvailableSeats(showtime.getAvailableSeats() - req.quantity());

        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setShowtime(showtime);
        booking.setQuantity(req.quantity());
        booking.setTotalAmount(totalAmount);
        booking.setStatus("CONFIRMED");
        booking.setPaymentRef(paymentRef);

        Booking saved = bookingRepository.save(booking);
        return BookingResponse.from(saved);
    }
}

