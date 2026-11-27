package vn.rikkei.cinemabox.booking;

/** Ném ra khi suất chiếu không còn đủ ghế. GlobalExceptionHandler chuyển thành 409 CONFLICT. */
public class NotEnoughSeatsException extends RuntimeException {

    public NotEnoughSeatsException(String message) {
        super(message);
    }
}

