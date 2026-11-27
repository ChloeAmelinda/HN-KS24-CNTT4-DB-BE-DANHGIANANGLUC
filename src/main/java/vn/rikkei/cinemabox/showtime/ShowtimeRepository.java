package vn.rikkei.cinemabox.showtime;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    /**
     * Lấy suất chiếu với Pessimistic Write Lock để tránh race condition
     * khi nhiều người đặt vé cùng lúc (tránh bán vượt số ghế).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Showtime s WHERE s.id = :id")
    Optional<Showtime> findByIdWithLock(Long id);
}
