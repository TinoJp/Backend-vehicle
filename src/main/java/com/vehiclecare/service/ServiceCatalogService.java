package com.vehiclecare.service;

import com.vehiclecare.dto.ServiceRequest;
import com.vehiclecare.dto.ServiceResponse;
import com.vehiclecare.dto.ServiceUpdateRequest;
import com.vehiclecare.entity.Service;
import com.vehiclecare.exception.NotFoundException;
import com.vehiclecare.mapper.ServiceMapper;
import com.vehiclecare.repository.ServiceRepository;
import com.vehiclecare.security.SecurityUtils;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@org.springframework.stereotype.Service
public class ServiceCatalogService {

    private final ServiceRepository serviceRepository;

    public ServiceCatalogService(ServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> list() {
        boolean admin = SecurityUtils.optionalCurrentUser()
                .map(user -> user.getRole() == com.vehiclecare.entity.Role.ADMIN)
                .orElse(false);

        List<Service> services = admin
                ? serviceRepository.findAllByOrderByNameAsc()
                : serviceRepository.findByActiveTrueOrderByNameAsc();
        return services.stream().map(ServiceMapper::toResponse).toList();
    }

    @Transactional
    public ServiceResponse create(ServiceRequest request) {
        SecurityUtils.requireAdmin();

        Service service = new Service();
        service.setName(ParsingUtils.requireNonBlank(request.name(), "Service name"));
        service.setDescription(ParsingUtils.requireNonBlank(request.description(), "Description"));
        service.setPrice(request.price());
        service.setDurationMinutes(request.durationMinutes());
        service.setIcon(ParsingUtils.requireNonBlank(request.icon(), "Icon"));
        service.setActive(request.active() == null || request.active());

        return ServiceMapper.toResponse(serviceRepository.save(service));
    }

    @Transactional
    public ServiceResponse update(UUID id, ServiceUpdateRequest request) {
        SecurityUtils.requireAdmin();
        Service service = findService(id);

        if (request.name() != null) {
            service.setName(ParsingUtils.requireNonBlank(request.name(), "Service name"));
        }
        if (request.description() != null) {
            service.setDescription(ParsingUtils.requireNonBlank(request.description(), "Description"));
        }
        if (request.price() != null) {
            service.setPrice(request.price());
        }
        if (request.durationMinutes() != null) {
            service.setDurationMinutes(request.durationMinutes());
        }
        if (request.icon() != null) {
            service.setIcon(ParsingUtils.requireNonBlank(request.icon(), "Icon"));
        }
        if (request.active() != null) {
            service.setActive(request.active());
        }

        return ServiceMapper.toResponse(serviceRepository.save(service));
    }

    @Transactional
    public void delete(UUID id) {
        SecurityUtils.requireAdmin();
        Service service = findService(id);
        serviceRepository.delete(service);
    }

    @Transactional(readOnly = true)
    public Service findService(UUID id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Service not found."));
    }
}
