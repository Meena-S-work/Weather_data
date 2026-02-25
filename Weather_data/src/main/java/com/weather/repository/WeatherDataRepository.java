package com.weather.repository;

import com.weather.entity.WeatherData;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface WeatherDataRepository extends JpaRepository<WeatherData, Long> {

    /**
     * Find weather data by condition
     */
    Page<WeatherData> findByCondition(String condition, Pageable pageable);

    /**
     * Find weather data by temperature range
     */
    Page<WeatherData> findByTemperatureBetween(Double minTemp, Double maxTemp, Pageable pageable);

    /**
     * Find weather data by humidity range
     */
    Page<WeatherData> findByHumidityBetween(Double minHumidity, Double maxHumidity, Pageable pageable);

    /**
     * Find weather data by date range
     */
    Page<WeatherData> findByDateBetween(LocalDate startDate, LocalDate endDate, Pageable pageable);

    /**
     * Find weather data by city
     */
    Page<WeatherData> findByCity(String city, Pageable pageable);

    /**
     * Find weather data by wind speed range
     */
    Page<WeatherData> findByWindSpeedBetween(Double minSpeed, Double maxSpeed, Pageable pageable);

    /**
     * Advanced search with multiple criteria
     */
    @Query("SELECT w FROM WeatherData w WHERE " +
           "(:condition IS NULL OR w.condition = :condition) AND " +
           "(:minTemp IS NULL OR w.temperature >= :minTemp) AND " +
           "(:maxTemp IS NULL OR w.temperature <= :maxTemp) AND " +
           "(:minHumidity IS NULL OR w.humidity >= :minHumidity) AND " +
           "(:maxHumidity IS NULL OR w.humidity <= :maxHumidity) AND " +
           "(:startDate IS NULL OR w.date >= :startDate) AND " +
           "(:endDate IS NULL OR w.date <= :endDate) AND " +
           "(:city IS NULL OR w.city = :city)")
    Page<WeatherData> searchByCriteria(
            @Param("condition") String condition,
            @Param("minTemp") Double minTemp,
            @Param("maxTemp") Double maxTemp,
            @Param("minHumidity") Double minHumidity,
            @Param("maxHumidity") Double maxHumidity,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("city") String city,
            Pageable pageable);

    /**
     * Get distinct weather conditions
     */
    @Query("SELECT DISTINCT w.condition FROM WeatherData w WHERE w.condition IS NOT NULL ORDER BY w.condition")
    List<String> findDistinctConditions();

    /**
     * Get distinct cities
     */
    @Query("SELECT DISTINCT w.city FROM WeatherData w WHERE w.city IS NOT NULL ORDER BY w.city")
    List<String> findDistinctCities();

    /**
     * Count records by condition
     */
    long countByCondition(String condition);

    /**
     * Count records by city
     */
    long countByCity(String city);
}
