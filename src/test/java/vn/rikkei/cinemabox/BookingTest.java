package vn.rikkei.cinemabox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.booking.CreateBookingRequest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test cho POST /api/bookings.
 * Mỗi test chạy trong transaction riêng và rollback sau khi xong (nhờ @Transactional ở lớp),
 * trừ test payment fail – dùng amount > hạn mức để trigger PaymentFailedException.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookingTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ───────────────────────────────────────────────
    // 1. Happy path: đặt vé thành công – customer STANDARD
    // ───────────────────────────────────────────────
    @Test
    void datVeThanhCong_traVe201() throws Exception {
        // Showtime id=3: price=75000, available_seats=42 → quantity=2 → total=150000 (≤ 1.000.000)
        CreateBookingRequest req = new CreateBookingRequest(2L, 3L, 2);

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.paymentRef").isString())
                .andExpect(jsonPath("$.totalAmount").value(150000))
                .andExpect(jsonPath("$.quantity").value(2));
    }

    // ───────────────────────────────────────────────
    // 2. Happy path: khách GOLD được giảm 10%
    // ───────────────────────────────────────────────
    @Test
    void datVeKhachGold_giam10Phan() throws Exception {
        // Customer id=1 (GOLD), showtime id=3: price=75000, qty=2
        // rawAmount = 75000*2 = 150000, sau giảm = round(150000*0.9) = 135000
        CreateBookingRequest req = new CreateBookingRequest(1L, 3L, 2);

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(135000))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    // ───────────────────────────────────────────────
    // 3. Hết ghế → 409 CONFLICT
    // ───────────────────────────────────────────────
    @Test
    void datVeHetGhe_tra409() throws Exception {
        // Showtime id=10: available_seats=0
        CreateBookingRequest req = new CreateBookingRequest(1L, 10L, 1);

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }

    // ───────────────────────────────────────────────
    // 4. Thanh toán lỗi (amount > 1.000.000) → 502
    // ───────────────────────────────────────────────
    @Test
    void thanhToanLoi_tra502() throws Exception {
        // Showtime id=1: price=120000, qty=9 → total=1080000 > 1.000.000 → PaymentFailedException
        CreateBookingRequest req = new CreateBookingRequest(2L, 1L, 9);

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"));
    }

    // ───────────────────────────────────────────────
    // 5. Khách hàng không tồn tại → 404
    // ───────────────────────────────────────────────
    @Test
    void khachKhongTonTai_tra404() throws Exception {
        CreateBookingRequest req = new CreateBookingRequest(9999L, 1L, 1);

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    // ───────────────────────────────────────────────
    // 6. Suất chiếu không tồn tại → 404
    // ───────────────────────────────────────────────
    @Test
    void suatChieuKhongTonTai_tra404() throws Exception {
        CreateBookingRequest req = new CreateBookingRequest(1L, 9999L, 1);

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    // ───────────────────────────────────────────────
    // 7. Request không hợp lệ: quantity = 0 → 400
    // ───────────────────────────────────────────────
    @Test
    void quantityKhongHopLe_tra400() throws Exception {
        CreateBookingRequest req = new CreateBookingRequest(1L, 1L, 0);

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ───────────────────────────────────────────────
    // 8. Request thiếu customerId → 400
    // ───────────────────────────────────────────────
    @Test
    void thieu_customerId_tra400() throws Exception {
        String body = "{\"showtimeId\":1,\"quantity\":2}";

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}

