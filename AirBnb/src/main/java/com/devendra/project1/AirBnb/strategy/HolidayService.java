package com.devendra.project1.AirBnb.strategy;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Service
public class HolidayService {
    private final Map<LocalDate, BigDecimal> holidays = Map.ofEntries(

            // =========================
            // 2026
            // =========================

            Map.entry(
                    LocalDate.of(2026, 10, 11),
                    BigDecimal.valueOf(1.20)
            ), // Navratri Begins

            Map.entry(
                    LocalDate.of(2026, 10, 19),
                    BigDecimal.valueOf(1.25)
            ), // Durga Ashtami

            Map.entry(
                    LocalDate.of(2026, 10, 20),
                    BigDecimal.valueOf(1.30)
            ), // Dussehra

            Map.entry(
                    LocalDate.of(2026, 11, 6),
                    BigDecimal.valueOf(1.30)
            ), // Dhanteras

            Map.entry(
                    LocalDate.of(2026, 11, 8),
                    BigDecimal.valueOf(1.50)
            ), // Diwali

            Map.entry(
                    LocalDate.of(2026, 11, 10),
                    BigDecimal.valueOf(1.25)
            ), // Govardhan Puja

            Map.entry(
                    LocalDate.of(2026, 11, 11),
                    BigDecimal.valueOf(1.25)
            ), // Bhai Dooj

            Map.entry(
                    LocalDate.of(2026, 11, 15),
                    BigDecimal.valueOf(1.20)
            ), // Chhath Puja

            Map.entry(
                    LocalDate.of(2026, 11, 24),
                    BigDecimal.valueOf(1.20)
            ), // Guru Nanak Jayanti

            Map.entry(
                    LocalDate.of(2026, 12, 25),
                    BigDecimal.valueOf(1.30)
            ), // Christmas


            // =========================
            // 2027
            // =========================

            Map.entry(
                    LocalDate.of(2027, 1, 1),
                    BigDecimal.valueOf(1.40)
            ), // New Year

            Map.entry(
                    LocalDate.of(2027, 1, 14),
                    BigDecimal.valueOf(1.20)
            ), // Lohri

            Map.entry(
                    LocalDate.of(2027, 1, 15),
                    BigDecimal.valueOf(1.20)
            ), // Makar Sankranti / Pongal

            Map.entry(
                    LocalDate.of(2027, 1, 26),
                    BigDecimal.valueOf(1.15)
            ), // Republic Day

            Map.entry(
                    LocalDate.of(2027, 2, 11),
                    BigDecimal.valueOf(1.15)
            ), // Vasant Panchami

            Map.entry(
                    LocalDate.of(2027, 3, 6),
                    BigDecimal.valueOf(1.25)
            ), // Maha Shivratri

            Map.entry(
                    LocalDate.of(2027, 3, 22),
                    BigDecimal.valueOf(1.30)
            ), // Holi

            Map.entry(
                    LocalDate.of(2027, 4, 7),
                    BigDecimal.valueOf(1.20)
            ), // Ugadi / Gudi Padwa

            Map.entry(
                    LocalDate.of(2027, 4, 14),
                    BigDecimal.valueOf(1.20)
            ), // Baisakhi

            Map.entry(
                    LocalDate.of(2027, 4, 15),
                    BigDecimal.valueOf(1.20)
            ), // Ram Navami

            Map.entry(
                    LocalDate.of(2027, 4, 19),
                    BigDecimal.valueOf(1.15)
            ), // Mahavir Jayanti

            Map.entry(
                    LocalDate.of(2027, 4, 20),
                    BigDecimal.valueOf(1.20)
            ), // Hanuman Jayanti

            Map.entry(
                    LocalDate.of(2027, 5, 17),
                    BigDecimal.valueOf(1.30)
            ), // Eid-ul-Adha / Bakrid

            Map.entry(
                    LocalDate.of(2027, 5, 20),
                    BigDecimal.valueOf(1.15)
            ), // Buddha Purnima

            Map.entry(
                    LocalDate.of(2027, 6, 15),
                    BigDecimal.valueOf(1.20)
            ), // Muharram

            Map.entry(
                    LocalDate.of(2027, 7, 5),
                    BigDecimal.valueOf(1.20)
            ), // Rath Yatra

            Map.entry(
                    LocalDate.of(2027, 7, 18),
                    BigDecimal.valueOf(1.15)
            ), // Guru Purnima

            Map.entry(
                    LocalDate.of(2027, 8, 15),
                    BigDecimal.valueOf(1.25)
            ), // Independence Day / Milad-un-Nabi

            Map.entry(
                    LocalDate.of(2027, 8, 17),
                    BigDecimal.valueOf(1.30)
            ), // Raksha Bandhan

            Map.entry(
                    LocalDate.of(2027, 8, 25),
                    BigDecimal.valueOf(1.30)
            ), // Janmashtami

            Map.entry(
                    LocalDate.of(2027, 9, 4),
                    BigDecimal.valueOf(1.30)
            ), // Ganesh Chaturthi

            Map.entry(
                    LocalDate.of(2027, 9, 12),
                    BigDecimal.valueOf(1.25)
            ), // Onam

            Map.entry(
                    LocalDate.of(2027, 9, 30),
                    BigDecimal.valueOf(1.20)
            ), // Navratri Begins

            Map.entry(
                    LocalDate.of(2027, 10, 2),
                    BigDecimal.valueOf(1.15)
            ), // Gandhi Jayanti

            Map.entry(
                    LocalDate.of(2027, 10, 7),
                    BigDecimal.valueOf(1.25)
            ), // Durga Ashtami

            Map.entry(
                    LocalDate.of(2027, 10, 8),
                    BigDecimal.valueOf(1.25)
            ), // Maha Navami

            Map.entry(
                    LocalDate.of(2027, 10, 9),
                    BigDecimal.valueOf(1.30)
            ) // Dussehra
    );


    public BigDecimal getMultiplier(LocalDate date) {
        return holidays.getOrDefault(
                date,
                BigDecimal.ONE
        );
    }
}
