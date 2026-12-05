package com.vehiclecare.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Partial vehicle update payload.
 *
 * <p>Optional fields track whether they were present in the JSON body so an
 * omitted field keeps its stored value, while an explicit {@code null} clears it.
 * Required fields cannot be cleared; sending them with a blank value is rejected.</p>
 */
public class VehicleUpdateRequest {

    private String customerId;

    @Size(min = 2, max = 30, message = "Registration number must be between 2 and 30 characters.")
    private String registrationNumber;

    @Size(max = 80, message = "Make is too long.")
    private String make;

    @Size(max = 80, message = "Model is too long.")
    private String model;

    @Min(value = 1900, message = "Year must be 1900 or later.")
    @Max(value = 2100, message = "Year is not valid.")
    private Integer year;

    @Size(max = 40, message = "Color is too long.")
    private String color;

    @Size(max = 40, message = "Fuel type is too long.")
    private String fuelType;

    @Min(value = 0, message = "Mileage cannot be negative.")
    private Integer mileage;

    @Size(max = 5_000_000, message = "Vehicle image is too large.")
    private String imageUrl;

    @Size(max = 500, message = "Retrieval location is too long.")
    private String retrievalLocation;

    private boolean yearPresent;
    private boolean colorPresent;
    private boolean fuelTypePresent;
    private boolean mileagePresent;
    private boolean imageUrlPresent;
    private boolean retrievalLocationPresent;

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public String getMake() {
        return make;
    }

    public void setMake(String make) {
        this.make = make;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
        this.yearPresent = true;
    }

    public boolean isYearPresent() {
        return yearPresent;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
        this.colorPresent = true;
    }

    public boolean isColorPresent() {
        return colorPresent;
    }

    public String getFuelType() {
        return fuelType;
    }

    public void setFuelType(String fuelType) {
        this.fuelType = fuelType;
        this.fuelTypePresent = true;
    }

    public boolean isFuelTypePresent() {
        return fuelTypePresent;
    }

    public Integer getMileage() {
        return mileage;
    }

    public void setMileage(Integer mileage) {
        this.mileage = mileage;
        this.mileagePresent = true;
    }

    public boolean isMileagePresent() {
        return mileagePresent;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
        this.imageUrlPresent = true;
    }

    public boolean isImageUrlPresent() {
        return imageUrlPresent;
    }

    public String getRetrievalLocation() {
        return retrievalLocation;
    }

    public void setRetrievalLocation(String retrievalLocation) {
        this.retrievalLocation = retrievalLocation;
        this.retrievalLocationPresent = true;
    }

    public boolean isRetrievalLocationPresent() {
        return retrievalLocationPresent;
    }
}
