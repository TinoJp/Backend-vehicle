package com.vehiclecare.service;

import com.vehiclecare.dto.VehicleRequest;
import com.vehiclecare.dto.VehicleResponse;
import com.vehiclecare.dto.VehicleUpdateRequest;
import com.vehiclecare.entity.Role;
import com.vehiclecare.entity.User;
import com.vehiclecare.entity.Vehicle;
import com.vehiclecare.exception.ConflictException;
import com.vehiclecare.exception.ForbiddenException;
import com.vehiclecare.exception.NotFoundException;
import com.vehiclecare.mapper.VehicleMapper;
import com.vehiclecare.repository.UserRepository;
import com.vehiclecare.repository.VehicleRepository;
import com.vehiclecare.security.AuthenticatedUser;
import com.vehiclecare.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final ActivityService activityService;
    private final R2StorageService r2StorageService;

    public VehicleService(VehicleRepository vehicleRepository,
                          UserRepository userRepository,
                          ActivityService activityService,
                          R2StorageService r2StorageService) {
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.activityService = activityService;
        this.r2StorageService = r2StorageService;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> list(UUID customerId) {
        AuthenticatedUser current = SecurityUtils.currentUser();
        List<Vehicle> vehicles;

        if (current.getRole() == Role.ADMIN) {
            vehicles = customerId == null
                    ? vehicleRepository.findAllByOrderByCreatedAtDesc()
                    : vehicleRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        } else {
            if (customerId != null && !customerId.equals(current.getId())) {
                throw new ForbiddenException("You cannot access another customer's vehicles.");
            }
            vehicles = vehicleRepository.findByCustomerIdOrderByCreatedAtDesc(current.getId());
        }

        return vehicles.stream().map(VehicleMapper::toResponse).toList();
    }

    @Transactional
    public VehicleResponse create(VehicleRequest request) {
        User owner = resolveOwner(request.customerId());
        String registrationNumber = ParsingUtils.requireNonBlank(
                request.registrationNumber(), "Registration number");

        if (vehicleRepository.existsByRegistrationNumberIgnoreCase(registrationNumber)) {
            throw new ConflictException("A vehicle with this registration number already exists.");
        }

        Vehicle vehicle = new Vehicle();
        vehicle.setCustomer(owner);
        vehicle.setRegistrationNumber(registrationNumber);
        vehicle.setMake(request.make().trim());
        vehicle.setModel(request.model().trim());
        vehicle.setYear(request.year());
        vehicle.setColor(normalizeOptionalText(request.color()));
        vehicle.setFuelType(normalizeOptionalText(request.fuelType()));
        vehicle.setMileage(request.mileage());
        vehicle.setImageUrl(VehicleImageValidator.normalize(request.imageUrl()));
        vehicle.setRetrievalLocation(normalizeOptionalText(request.retrievalLocation()));
        vehicle.setCreatedAt(Instant.now());

        Vehicle saved = vehicleRepository.save(vehicle);
        activityService.log(owner,
                "Vehicle " + saved.getMake() + " " + saved.getModel() + " (" + saved.getRegistrationNumber()
                        + ") was added to the garage.", "info");
        return VehicleMapper.toResponse(saved);
    }

    @Transactional
    public VehicleResponse update(UUID id, VehicleUpdateRequest request) {
        Vehicle vehicle = findVehicle(id);
        requireOwnerOrAdmin(vehicle);

        AuthenticatedUser current = SecurityUtils.currentUser();
        if (request.getCustomerId() != null) {
            UUID requestedOwner = ParsingUtils.parseUuid(request.getCustomerId(), "Customer id");
            if (!requestedOwner.equals(vehicle.getCustomer().getId())) {
                if (current.getRole() != Role.ADMIN) {
                    throw new ForbiddenException("You cannot transfer a vehicle to another customer.");
                }
                vehicle.setCustomer(findCustomer(requestedOwner));
            }
        }

        if (request.getRegistrationNumber() != null) {
            String registrationNumber = ParsingUtils.requireNonBlank(
                    request.getRegistrationNumber(), "Registration number");
            if (vehicleRepository.existsByRegistrationNumberIgnoreCaseAndIdNot(registrationNumber, id)) {
                throw new ConflictException("A vehicle with this registration number already exists.");
            }
            vehicle.setRegistrationNumber(registrationNumber);
        }
        if (request.getMake() != null) {
            vehicle.setMake(ParsingUtils.requireNonBlank(request.getMake(), "Make"));
        }
        if (request.getModel() != null) {
            vehicle.setModel(ParsingUtils.requireNonBlank(request.getModel(), "Model"));
        }

        // Optional fields are only touched when present; explicit null clears them.
        if (request.isYearPresent()) {
            vehicle.setYear(request.getYear());
        }
        if (request.isColorPresent()) {
            vehicle.setColor(normalizeOptionalText(request.getColor()));
        }
        if (request.isFuelTypePresent()) {
            vehicle.setFuelType(normalizeOptionalText(request.getFuelType()));
        }
        if (request.isMileagePresent()) {
            vehicle.setMileage(request.getMileage());
        }
        if (request.isImageUrlPresent()) {
            vehicle.setImageUrl(VehicleImageValidator.normalize(request.getImageUrl()));
        }
        if (request.isRetrievalLocationPresent()) {
            vehicle.setRetrievalLocation(normalizeOptionalText(request.getRetrievalLocation()));
        }

        return VehicleMapper.toResponse(vehicleRepository.save(vehicle));
    }

    @Transactional
    public void delete(UUID id) {
        Vehicle vehicle = findVehicle(id);
        requireOwnerOrAdmin(vehicle);
        vehicleRepository.delete(vehicle);
    }

    @Transactional(readOnly = true)
    public Vehicle findVehicle(UUID id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Vehicle not found."));
    }

    private User resolveOwner(String requestedCustomerId) {
        AuthenticatedUser current = SecurityUtils.currentUser();

        if (current.getRole() == Role.ADMIN) {
            if (requestedCustomerId == null || requestedCustomerId.isBlank()) {
                throw new com.vehiclecare.exception.BadRequestException(
                        "customerId is required when an administrator adds a vehicle.");
            }
            return findCustomer(ParsingUtils.parseUuid(requestedCustomerId, "Customer id"));
        }

        if (requestedCustomerId != null && !requestedCustomerId.isBlank()
                && !ParsingUtils.parseUuid(requestedCustomerId, "Customer id").equals(current.getId())) {
            throw new ForbiddenException("You can only add vehicles to your own account.");
        }
        return findCustomer(current.getId());
    }

    private User findCustomer(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Customer account not found."));
        if (user.getRole() != Role.CUSTOMER) {
            throw new com.vehiclecare.exception.BadRequestException(
                    "Vehicles can only belong to customer accounts.");
        }
        return user;
    }

    private void requireOwnerOrAdmin(Vehicle vehicle) {
        AuthenticatedUser current = SecurityUtils.currentUser();
        if (current.getRole() != Role.ADMIN
                && !vehicle.getCustomer().getId().equals(current.getId())) {
            throw new ForbiddenException("You cannot access another customer's vehicle.");
        }
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
