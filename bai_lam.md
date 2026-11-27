# Bài làm CinemaBox – Database + Backend

Họ tên:Vũ Thu Trang 
Mã sinh viên:PTIT-HN-198
Lớp:HN-KS24-CNTT4

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1  - [x] I2  - [x] I3  - [x] Endpoint GET /api/showtimes/{id}
- [x] F1  - [x] F2  - [x] F3  - [x] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):

## Pha 2 (được dùng AI)

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Tôi dùng **Pessimistic Write Lock** (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) trên query `findByIdWithLock` trong `ShowtimeRepository`. Khi một transaction lấy được lock trên dòng suất chiếu, các transaction khác muốn ghi vào cùng dòng đó phải chờ cho đến khi transaction đầu tiên commit hoặc rollback. Nhờ đó, chỉ có một luồng được kiểm tra và trừ ghế tại một thời điểm, loại bỏ hoàn toàn race condition. Tôi kiểm chứng qua test `datVeHetGhe_tra409()`: khi `available_seats = 0` thì server trả đúng 409 CONFLICT.

### Cách bạn hoàn tác khi thanh toán lỗi

`BookingService.book()` được đánh dấu `@Transactional`. Khi `paymentGateway.charge()` ném `PaymentFailedException` (một `RuntimeException`), Spring tự động rollback toàn bộ transaction — không có dòng nào trong bảng `bookings` được lưu, và `available_seats` không bị trừ. `GlobalExceptionHandler` bắt `PaymentFailedException` và trả về HTTP 502 BAD_GATEWAY với `{"status":502,"error":"PAYMENT_FAILED",...}`.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

**Lớp: `BookingTest`** (`src/test/java/vn/rikkei/cinemabox/BookingTest.java`)

| Tên test | Kiểm tra điều gì |
|---|---|
| `datVeThanhCong_traVe201` | Happy path: đặt vé hợp lệ → 201, trả đủ fields, totalAmount đúng |
| `datVeKhachGold_giam10Phan` | Khách GOLD → tổng tiền giảm 10% (150000 → 135000) |
| `datVeHetGhe_tra409` | Suất chiếu hết ghế (available_seats=0) → 409 CONFLICT |
| `thanhToanLoi_tra502` | Tổng tiền > 1.000.000đ → PaymentFailedException → 502 BAD_GATEWAY |
| `khachKhongTonTai_tra404` | customerId không tồn tại → 404 NOT_FOUND |
| `suatChieuKhongTonTai_tra404` | showtimeId không tồn tại → 404 NOT_FOUND |
| `quantityKhongHopLe_tra400` | quantity = 0 → validation fail → 400 BAD_REQUEST |
| `thieu_customerId_tra400` | Body thiếu customerId → 400 BAD_REQUEST |

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Cách dùng Pessimistic Lock trong Spring Data JPA để tránh race condition khi trừ ghế | Dùng `@Lock(LockModeType.PESSIMISTIC_WRITE)` kết hợp `@Query` trên method `findByIdWithLock` trong Repository | Giữ nguyên – đây là cách chuẩn, phù hợp với H2 |
| 2 | Cách tính giảm giá GOLD và làm tròn tiền | `Math.round(rawAmount * 0.9)` | Giữ – đủ chính xác cho đơn vị đồng |
| 3 | Cách rollback transaction khi payment lỗi mà không phải tự viết try/catch | `@Transactional` tự rollback khi `RuntimeException` được ném – không cần catch | Giữ – Spring AOP tự xử lý, clean hơn |
