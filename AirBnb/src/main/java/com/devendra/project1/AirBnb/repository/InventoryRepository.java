package com.devendra.project1.AirBnb.repository;

import com.devendra.project1.AirBnb.entity.Hotel;
import com.devendra.project1.AirBnb.entity.Inventory;
import com.devendra.project1.AirBnb.entity.Room;
import jakarta.persistence.LockModeType;
import jakarta.persistence.criteria.CriteriaBuilder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    void deleteByRoom(Room room);

    @Query("""
            SELECT DISTINCT i.hotel
            FROM Inventory i
            WHERE i.city = :city
                 AND i.date BETWEEN :startDate AND :endDate
                 AND i.closed = false
                 AND (i.totalCount - i.bookedCount - i.reservedCount) >= :roomsCount
            GROUP BY i.hotel, i.room
            HAVING COUNT(i.date) = :dateCount
            """)
    Page<Hotel> findHotelsWithAvailableInventory(
            @Param("city") String city,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("roomsCount") Integer roomsCount,
            @Param("dateCount") long dateCount,
            Pageable pageable
    );

    @Query("""
           SELECT i
           FROM Inventory i
           WHERE i.room.id = :roomId
                 AND i.date >= :startDate
                 AND i.date < :endDate
                 AND i.closed = false
                 AND (i.totalCount - i.bookedCount - i.reservedCount) >= :roomsCount
           """)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Inventory> findAndLockAvailableInventory(
            @Param("roomId") Long roomId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("roomsCount") Integer roomsCount
    );

    @Query("""
           SELECT i
           FROM Inventory i
           WHERE i.room.id = :roomId
                 AND i.date >= :startDate
                 AND i.date < :endDate
                 AND (i.totalCount - i.bookedCount) >= :numberOfRooms
                 AND i.closed = false
           """)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Inventory> findAndLockReservedInventory(
            @Param("roomId") Long roomId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("numberOfRooms") Integer numberOfRooms
    );

    @Modifying
    @Query("""
           UPDATE Inventory i
           SET i.reservedCount = i.reservedCount - :numberOfRooms,
               i.bookedCount = i.bookedCount + :numberOfRooms
           WHERE i.room.id = :roomId
             AND i.date >= :startDate
             AND i.date < :endDate
             AND (i.totalCount - i.bookedCount) >= :numberOfRooms
             AND i.reservedCount >= :numberOfRooms
             AND i.closed = false
           """)
    int confirmedBooking(@Param("roomId") Long roomId,
                          @Param("startDate") LocalDate startDate,
                          @Param("endDate") LocalDate endDate,
                          @Param("numberOfRooms") Integer numberOfRooms);

    @Modifying
    @Query("""
           UPDATE Inventory i
           SET i.bookedCount = i.bookedCount - :numberOfRooms
           WHERE i.room.id = :roomId
             AND i.date >= :startDate
             AND i.date < :endDate
             AND i.bookedCount >= :numberOfRooms
           """)
    int cancelBooking(@Param("roomId") Long roomId,
                         @Param("startDate") LocalDate startDate,
                         @Param("endDate") LocalDate endDate,
                         @Param("numberOfRooms") Integer numberOfRooms);

    List<Inventory> findByHotelAndDateBetween(Hotel hotel, LocalDate startDate, LocalDate endDate);

    List<Inventory> findByRoomOrderByDate(Room room);

    @Query("""
           SELECT i
           FROM Inventory i
           WHERE i.room.id = :roomId
             AND i.date BETWEEN :startDate AND :endDate
           """)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Inventory> getInventoryAndLockBeforeUpdate(@Param("roomId") Long roomId,
                        @Param("startDate") LocalDate startDate,
                        @Param("endDate") LocalDate endDate);

    @Modifying
    @Query("""
           UPDATE Inventory i
           SET i.surgeFactor = :surgeFactor,
               i.closed = :closed
           WHERE i.room.id = :roomId
             AND i.date BETWEEN :startDate AND :endDate
           """)
    int updateInventory(@Param("roomId") Long roomId,
                        @Param("startDate") LocalDate startDate,
                        @Param("endDate") LocalDate endDate,
                        @Param("closed") Boolean closed,
                        @Param("surgeFactor") BigDecimal surgeFactor);

    @Query("""
       SELECT i FROM Inventory i
       WHERE i.room.id = :roomId
         AND i.date >= :startDate
         AND i.date < :endDate
         AND i.bookedCount >= :numberOfRooms
       """)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Inventory> findAndLockBookedInventory(@Param("roomId") Long roomId,
                                               @Param("startDate") LocalDate startDate,
                                               @Param("endDate") LocalDate endDate,
                                               @Param("numberOfRooms") Integer numberOfRooms);
}
