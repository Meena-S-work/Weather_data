package com.weather.controller;

import com.weather.entity.WeatherData;
import com.weather.repository.WeatherDataRepository;
import com.weather.service.CSVProcessorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/weather")
@CrossOrigin(origins = "*", maxAge = 3600)
@Tag(name = "Weather Data Management", description = "APIs for managing and analyzing weather data")
public class WeatherController {

    private static final Logger logger = LoggerFactory.getLogger(WeatherController.class);

    @Autowired
    private WeatherDataRepository weatherDataRepository;

    @Autowired
    private CSVProcessorService csvProcessorService;

    /**
     * Get all weather data with pagination and sorting
     * GET /api/weather/list?page=0&size=20&sort=datetimeUtc,desc
     */
    @Operation(summary = "Get all weather data", 
            description = "Retrieve all weather data with pagination and sorting capabilities")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved weather data",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Map.class))),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllWeatherData(
            @Parameter(description = "Page number (0-indexed)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field", example = "datetimeUtc")
            @RequestParam(defaultValue = "datetimeUtc") String sortBy,
            @Parameter(description = "Sort direction (asc or desc)", example = "desc")
            @RequestParam(defaultValue = "desc") String direction) {
        
        try {
            Sort.Direction sortDirection = Sort.Direction.fromString(direction.toUpperCase());
            Page<WeatherData> result = weatherDataRepository.findAll(
                PageRequest.of(page, size, Sort.by(sortDirection, sortBy)));
            
            return ResponseEntity.ok(buildResponse(result, "Weather data retrieved successfully"));
        } catch (Exception e) {
            logger.error("Error retrieving weather data", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse("Error retrieving weather data"));
        }
    }

    /**
     * Search by date range
     * GET /api/weather/date-range?startDate=2023-01-01T00:00&endDate=2023-01-31T23:59&page=0&size=20
     */
    @Operation(summary = "Search weather data by date range",
            description = "Retrieve weather data within a specified date range with pagination and sorting")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved weather data"),
            @ApiResponse(responseCode = "400", description = "Invalid date parameters"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping("/date-range")
    public ResponseEntity<Map<String, Object>> searchByDateRange(
            @Parameter(description = "Start date in ISO format", example = "2023-01-01", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "End date in ISO format", example = "2023-01-31", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "Page number")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field")
            @RequestParam(defaultValue = "date") String sortBy,
            @Parameter(description = "Sort direction")
            @RequestParam(defaultValue = "desc") String direction) {
        
        try {
            Sort.Direction sortDirection = Sort.Direction.fromString(direction.toUpperCase());
            Page<WeatherData> result = weatherDataRepository.findByDateBetween(
                startDate, endDate, PageRequest.of(page, size, Sort.by(sortDirection, sortBy)));
            
            return ResponseEntity.ok(buildResponse(result, "Weather data retrieved by date range"));
        } catch (Exception e) {
            logger.error("Error searching by date range", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse("Error searching by date range"));
        }
    }

    /**
     * Search by temperature range
     * GET /api/weather/temperature?minTemp=15&maxTemp=25&page=0&size=20
     */
    @Operation(summary = "Search weather data by temperature range",
            description = "Retrieve weather data within a specified temperature range (in Celsius)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved weather data"),
            @ApiResponse(responseCode = "400", description = "Invalid temperature parameters"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping("/temperature-range")
    public ResponseEntity<Map<String, Object>> searchByTemperatureRange(
            @Parameter(description = "Minimum temperature in Celsius", example = "15.0", required = true)
            @RequestParam double minTemp,
            @Parameter(description = "Maximum temperature in Celsius", example = "30.0", required = true)
            @RequestParam double maxTemp,
            @Parameter(description = "Page number")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field")
            @RequestParam(defaultValue = "temperaturem") String sortBy,
            @Parameter(description = "Sort direction")
            @RequestParam(defaultValue = "desc") String direction) {
        
        try {
            Sort.Direction sortDirection = Sort.Direction.fromString(direction.toUpperCase());
            Page<WeatherData> result = weatherDataRepository.findByTemperatureBetween(
                minTemp, maxTemp, PageRequest.of(page, size, Sort.by(sortDirection, sortBy)));
            
            return ResponseEntity.ok(buildResponse(result, "Weather data retrieved by temperature range"));
        } catch (Exception e) {
            logger.error("Error searching by temperature range", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse("Error searching by temperature range"));
        }
    }

    /**
     * Search by humidity range
     * GET /api/weather/humidity?minHumidity=30&maxHumidity=80&page=0&size=20
     */
    @Operation(summary = "Search weather data by humidity range",
            description = "Retrieve weather data within a specified humidity percentage range")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved weather data"),
            @ApiResponse(responseCode = "400", description = "Invalid humidity parameters"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping("/humidity")
    public ResponseEntity<Map<String, Object>> searchByHumidityRange(
            @Parameter(description = "Minimum humidity percentage (0-100)", example = "30", required = true)
            @RequestParam Double minHumidity,
            @Parameter(description = "Maximum humidity percentage (0-100)", example = "80", required = true)
            @RequestParam Double maxHumidity,
            @Parameter(description = "Page number")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size) {
        
        try {
            Page<WeatherData> result = weatherDataRepository.findByHumidityBetween(
                minHumidity, maxHumidity, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "humidity")));
            
            return ResponseEntity.ok(buildResponse(result, "Weather data retrieved by humidity range"));
        } catch (Exception e) {
            logger.error("Error searching by humidity range", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse("Error searching by humidity range"));
        }
    }

    /**
     * Search by conditions
     * GET /api/weather/conditions?conditions=Rain&page=0&size=20
     */
    @Operation(summary = "Search weather data by weather conditions",
            description = "Retrieve weather data matching specific weather conditions (e.g., Rain, Snow, Clear)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved weather data"),
            @ApiResponse(responseCode = "400", description = "Invalid conditions parameter"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping("/conditions")
    public ResponseEntity<Map<String, Object>> searchByConditions(
            @Parameter(description = "Weather condition (Rain, Snow, Clear, Cloudy, etc.)", example = "Rain", required = true)
            @RequestParam String conditions,
            @Parameter(description = "Page number")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size) {
        
        try {
            Page<WeatherData> result = weatherDataRepository.findByCondition(
                conditions, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "date")));
            
            return ResponseEntity.ok(buildResponse(result, "Weather data retrieved by conditions"));
        } catch (Exception e) {
            logger.error("Error searching by conditions", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse("Error searching by conditions"));
        }
    }

    /**
     * Advanced multi-criteria search
     * GET /api/weather/search?condition=Rain&minTemp=10&maxTemp=30&minHumidity=40&maxHumidity=90&page=0&size=20
     */
    @Operation(summary = "Advanced multi-criteria search",
            description = "Search weather data using multiple criteria: condition, temperature range, humidity range, date range, and city")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved weather data"),
            @ApiResponse(responseCode = "400", description = "Invalid search parameters"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> advancedSearch(
            @Parameter(description = "Weather condition filter (e.g., Rain, Snow)")
            @RequestParam(required = false) String condition,
            @Parameter(description = "City name")
            @RequestParam(required = false) String city,
            @Parameter(description = "Minimum temperature in Celsius")
            @RequestParam(required = false) Double minTemp,
            @Parameter(description = "Maximum temperature in Celsius")
            @RequestParam(required = false) Double maxTemp,
            @Parameter(description = "Minimum humidity percentage")
            @RequestParam(required = false) Double minHumidity,
            @Parameter(description = "Maximum humidity percentage")
            @RequestParam(required = false) Double maxHumidity,
            @Parameter(description = "Start date in ISO format")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "End date in ISO format")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "Page number")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field")
            @RequestParam(defaultValue = "date") String sortBy,
            @Parameter(description = "Sort direction")
            @RequestParam(defaultValue = "desc") String direction) {
        
        try {
            Sort.Direction sortDirection = Sort.Direction.fromString(direction.toUpperCase());
            Page<WeatherData> result = weatherDataRepository.searchByCriteria(
                condition, minTemp, maxTemp, minHumidity, maxHumidity, 
                startDate, endDate, city,
                PageRequest.of(page, size, Sort.by(sortDirection, sortBy)));
            
            return ResponseEntity.ok(buildResponse(result, "Advanced search completed"));
        } catch (Exception e) {
            logger.error("Error in advanced search", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse("Error in advanced search"));
        }
    }

    /**
     * Get distinct weather conditions
     * GET /api/weather/conditions/distinct
     */
    @Operation(summary = "Get distinct weather conditions",
            description = "Retrieve all unique weather condition values available in the database")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved distinct conditions"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping("/conditions/distinct")
    public ResponseEntity<Map<String, Object>> getDistinctConditions() {
        try {
            List<String> conditions = weatherDataRepository.findDistinctConditions();
            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Distinct conditions retrieved");
            response.put("data", conditions);
            response.put("count", conditions.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error retrieving distinct conditions", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse("Error retrieving distinct conditions"));
        }
    }

    /**
     * Get distinct cities
     * GET /api/weather/cities/distinct
     */
    @Operation(summary = "Get distinct cities",
            description = "Retrieve all unique city names available in the database")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved distinct cities"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping("/cities/distinct")
    public ResponseEntity<Map<String, Object>> getDistinctCities() {
        try {
            List<String> cities = weatherDataRepository.findDistinctCities();
            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Distinct cities retrieved");
            response.put("data", cities);
            response.put("count", cities.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error retrieving distinct cities", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse("Error retrieving distinct cities"));
        }
    }

    /**
     * Upload and import CSV file
     * POST /api/weather/upload
     */
    @Operation(summary = "Upload CSV file with weather data",
            description = "Import weather data from a CSV file. File processing includes validation and batch database storage")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "File successfully uploaded and processed"),
            @ApiResponse(responseCode = "400", description = "Invalid file or file format"),
            @ApiResponse(responseCode = "413", description = "File too large"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadCSV(
            @Parameter(description = "CSV file to upload", required = true)
            @RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(errorResponse("File is empty"));
            }

            if (!file.getContentType().equals("text/csv") && 
                !file.getContentType().equals("application/vnd.ms-excel")) {
                return ResponseEntity.badRequest()
                    .body(errorResponse("File must be in CSV format"));
            }

            CSVProcessorService.ProcessingResult result = csvProcessorService.importFromFile(file);
            
            Map<String, Object> response = new HashMap<>();
            response.put("status", result.isSuccessful() ? "success" : "error");
            response.put("totalRecords", result.getTotalRecords());
            response.put("successfulRecords", result.getSuccessfulRecords());
            response.put("failedRecords", result.getFailedRecords());
            if (result.getError() != null) {
                response.put("error", result.getError());
            }
            
            logger.info("CSV upload result: {}", result);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error uploading CSV", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse("Error uploading CSV: " + e.getMessage()));
        }
    }

    /**
     * Get statistics about weather data
     * GET /api/weather/statistics
     */
    @Operation(summary = "Get weather data statistics",
            description = "Retrieve aggregate statistics about weather data including total records, rainy and snowy records")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved statistics"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getStatistics() {
        try {
            long totalRecords = weatherDataRepository.count();
            List<String> conditions = weatherDataRepository.findDistinctConditions();
            List<String> cities = weatherDataRepository.findDistinctCities();
            
            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Statistics retrieved");
            Map<String, Object> data = new HashMap<>();
            data.put("totalRecords", totalRecords);
            data.put("distinctConditions", conditions.size());
            data.put("distinctCities", cities.size());
            response.put("data", data);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error retrieving statistics", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse("Error retrieving statistics"));
        }
    }

    /**
     * Build a standardized response
     */
    private Map<String, Object> buildResponse(Page<WeatherData> page, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", message);
        response.put("data", page.getContent());
        response.put("totalElements", page.getTotalElements());
        response.put("totalPages", page.getTotalPages());
        response.put("currentPage", page.getNumber());
        response.put("pageSize", page.getSize());
        response.put("hasNext", page.hasNext());
        response.put("hasPrevious", page.hasPrevious());
        return response;
    }

    /**
     * Build an error response
     */
    private Map<String, Object> errorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "error");
        response.put("message", message);
        return response;
    }
}
