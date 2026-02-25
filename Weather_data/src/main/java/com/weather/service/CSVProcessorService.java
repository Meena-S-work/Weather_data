package com.weather.service;

import com.weather.entity.WeatherData;
import com.weather.repository.WeatherDataRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class CSVProcessorService {

    private static final Logger logger = LoggerFactory.getLogger(CSVProcessorService.class);
    private static final int BATCH_SIZE = 500;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final double SENTINEL_VALUE = -9999.0;

    @Autowired
    private WeatherDataRepository weatherDataRepository;

    /**
     * Process and import CSV file from multipart file
     */
    @Transactional
    public ProcessingResult importFromFile(MultipartFile file) {
        logger.info("Starting CSV import from file: {}", file.getOriginalFilename());
        ProcessingResult result = new ProcessingResult();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream()));
             CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT.withFirstRecordAsHeader())) {

            List<WeatherData> batch = new ArrayList<>();
            long recordCount = 0;

            for (CSVRecord record : csvParser) {
                try {
                    WeatherData weatherData = parseRecord(record);
                    batch.add(weatherData);
                    recordCount++;

                    if (batch.size() >= BATCH_SIZE) {
                        weatherDataRepository.saveAll(batch);
                        result.addSuccessfulRecords(batch.size());
                        batch.clear();
                        logger.info("Processed {} records", recordCount);
                    }
                } catch (Exception e) {
                    result.incrementFailedRecords();
                    logger.warn("Failed to parse record {}: {}", recordCount + 1, e.getMessage());
                }
            }

            // Save remaining records
            if (!batch.isEmpty()) {
                weatherDataRepository.saveAll(batch);
                result.addSuccessfulRecords(batch.size());
            }

            result.setTotalRecords(recordCount);
            logger.info("CSV import completed. Total: {}, Successful: {}, Failed: {}", 
                recordCount, result.getSuccessfulRecords(), result.getFailedRecords());

        } catch (IOException e) {
            logger.error("Error reading CSV file", e);
            result.setError("Error reading CSV file: " + e.getMessage());
        }

        return result;
    }

    /**
     * Process and import CSV file from file path
     */
    @Transactional
    public ProcessingResult importFromPath(String filePath) {
        logger.info("Starting CSV import from path: {}", filePath);
        ProcessingResult result = new ProcessingResult();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    java.nio.file.Files.newInputStream(java.nio.file.Paths.get(filePath))));
             CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT.withFirstRecordAsHeader())) {

            List<WeatherData> batch = new ArrayList<>();
            long recordCount = 0;

            for (CSVRecord record : csvParser) {
                try {
                    WeatherData weatherData = parseRecord(record);
                    batch.add(weatherData);
                    recordCount++;

                    if (batch.size() >= BATCH_SIZE) {
                        weatherDataRepository.saveAll(batch);
                        result.addSuccessfulRecords(batch.size());
                        batch.clear();
                        logger.info("Processed {} records", recordCount);
                    }
                } catch (Exception e) {
                    result.incrementFailedRecords();
                    logger.warn("Failed to parse record {}: {}", recordCount + 1, e.getMessage());
                }
            }

            // Save remaining records
            if (!batch.isEmpty()) {
                weatherDataRepository.saveAll(batch);
                result.addSuccessfulRecords(batch.size());
            }

            result.setTotalRecords(recordCount);
            logger.info("CSV import completed. Total: {}, Successful: {}, Failed: {}", 
                recordCount, result.getSuccessfulRecords(), result.getFailedRecords());

        } catch (IOException e) {
            logger.error("Error reading CSV file", e);
            result.setError("Error reading CSV file: " + e.getMessage());
        }

        return result;
    }

    /**
     * Parse a single CSV record into WeatherData object
     */
    private WeatherData parseRecord(CSVRecord record) {
        WeatherData weatherData = new WeatherData();

        // Parse datetime_utc and extract date
        String datetime = record.get("datetime_utc");
        if (datetime != null && !datetime.trim().isEmpty()) {
            try {
                // Try parsing as datetime first
                LocalDateTime dateTime = LocalDateTime.parse(datetime.trim(), DATE_TIME_FORMATTER);
                weatherData.setDate(dateTime.toLocalDate());
            } catch (Exception e) {
                try {
                    // Try parsing as date only
                    weatherData.setDate(LocalDate.parse(datetime.trim(), DATE_FORMATTER));
                } catch (Exception ex) {
                    logger.warn("Could not parse date from: {}", datetime);
                }
            }
        }

        // Parse condition (_conds)
        String condition = getStringValue(record, "_conds");
        if (condition != null) {
            weatherData.setCondition(condition);
        }

        // Parse temperature (_tempm) - use 0.0 as default for primitive double
        Double temperature = getDoubleValue(record, "_tempm");
        weatherData.setTemperature(temperature != null ? temperature : 0.0);

        // Parse humidity (_hum) - use 0.0 as default for primitive double
        Double humidity = getDoubleValue(record, "_hum");
        weatherData.setHumidity(humidity != null ? humidity : 0.0);

        // Parse wind speed (_wspdm) - use 0.0 as default for primitive double
        Double windSpeed = getDoubleValue(record, "_wspdm");
        weatherData.setWindSpeed(windSpeed != null ? windSpeed : 0.0);

        // Set city if available in CSV, otherwise leave as null
        try {
            if (record.isMapped("city") || record.isMapped("_city")) {
                String city = getStringValue(record, record.isMapped("city") ? "city" : "_city");
                if (city != null) {
                    weatherData.setCity(city);
                }
            }
        } catch (Exception e) {
            // City column doesn't exist, leave as null
        }

        return weatherData;
    }

    /**
     * Safely extract and convert string value from CSV record
     */
    private String getStringValue(CSVRecord record, String columnName) {
        try {
            String value = record.get(columnName);
            return (value != null && !value.trim().isEmpty()) ? value.trim() : null;
        } catch (IllegalArgumentException e) {
            logger.debug("Column {} not found in CSV", columnName);
            return null;
        }
    }

    /**
     * Safely extract and convert double value from CSV record
     * Returns null for empty strings or sentinel values (-9999)
     */
    private Double getDoubleValue(CSVRecord record, String columnName) {
        try {
            String value = record.get(columnName);
            if (value == null || value.trim().isEmpty()) {
                return null;
            }
            Double doubleValue = Double.parseDouble(value.trim());
            // Treat sentinel value as null
            if (doubleValue == SENTINEL_VALUE) {
                return null;
            }
            return doubleValue;
        } catch (IllegalArgumentException e) {
            logger.debug("Could not parse double value from column {}: {}", columnName, 
                record.get(columnName));
            return null;
        }
    }

    /**
     * Safely extract and convert integer value from CSV record
     * Returns null for empty strings or sentinel values (-9999)
     */
    private Integer getIntegerValue(CSVRecord record, String columnName) {
        try {
            String value = record.get(columnName);
            if (value == null || value.trim().isEmpty()) {
                return null;
            }
            Integer intValue = Integer.parseInt(value.trim());
            // Treat sentinel value as null
            if (intValue == (int) SENTINEL_VALUE) {
                return null;
            }
            return intValue;
        } catch (IllegalArgumentException e) {
            logger.debug("Could not parse integer value from column {}: {}", columnName, 
                record.get(columnName));
            return null;
        }
    }

    /**
     * Result class for CSV processing
     */
    public static class ProcessingResult {
        private long totalRecords = 0;
        private long successfulRecords = 0;
        private long failedRecords = 0;
        private String error = null;

        public void addSuccessfulRecords(long count) {
            this.successfulRecords += count;
        }

        public void incrementFailedRecords() {
            this.failedRecords++;
        }

        public void setTotalRecords(long total) {
            this.totalRecords = total;
        }

        public void setError(String error) {
            this.error = error;
        }

        public long getTotalRecords() {
            return totalRecords;
        }

        public long getSuccessfulRecords() {
            return successfulRecords;
        }

        public long getFailedRecords() {
            return failedRecords;
        }

        public String getError() {
            return error;
        }

        public boolean isSuccessful() {
            return error == null;
        }

        @Override
        public String toString() {
            return "ProcessingResult{" +
                    "totalRecords=" + totalRecords +
                    ", successfulRecords=" + successfulRecords +
                    ", failedRecords=" + failedRecords +
                    ", error='" + error + '\'' +
                    '}';
        }
    }
}
