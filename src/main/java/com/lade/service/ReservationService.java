package com.lade.service;

import com.lade.dto.ReservationDto;
import com.lade.entity.Reservation;
import com.lade.entity.Resource;
import com.lade.entity.Status;
import com.lade.entity.User;
import com.lade.exception.ResourceNotFoundException;
import com.lade.repository.ReservationRepository;
import com.lade.repository.ResourceRepository;
import com.lade.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ResourceRepository resourceRepository;
    private final UserRepository userRepository;

    public ReservationService(ReservationRepository reservationRepository, ResourceRepository resourceRepository, UserRepository userRepository) {
        this.reservationRepository = reservationRepository;
        this.resourceRepository = resourceRepository;
        this.userRepository = userRepository;
    }

    public Page<Reservation> list(Status status, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable,
            Authentication auth) {
        Specification<Reservation> spec = Specification.where(null);

        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (minPrice != null) {
            spec = spec.and((root, query, cb) -> cb.ge(root.get("price"), minPrice));
        }
        if (maxPrice != null) {
            spec = spec.and((root, query, cb) -> cb.le(root.get("price"), maxPrice));
        }
        if (auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("USER"))) {
            String username = auth.getName();
            spec = spec.and((root, query, cb) -> cb.equal(root.get("user").get("username"), username));
        }

        return reservationRepository.findAll(spec, pageable);
    }

    public Reservation getById(Long id, Authentication auth) {
        Reservation res = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found: " + id));
        if (auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("USER"))) {
            if (!auth.getName().equals(res.getUser().getUsername())) {
                throw new ResourceNotFoundException("Reservation not found: " + id);
            }
        }
        return res;
    }

    public Reservation createFromDto(ReservationDto dto, Authentication auth) {
        Resource resource = resourceRepository.findById(dto.getResourceId())
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found: " + dto.getResourceId()));
        User user = userRepository.findByUsername(auth.getName()).orElseThrow();
        // Optional: prevent overlapping confirmed
        if (dto.getStatus() == Status.CONFIRMED) {
            ensureNoOverlap(resource, dto.getStartTime(), dto.getEndTime());
        }
        Reservation res = new Reservation();
        res.setResource(resource);
        res.setUser(user);
        res.setStatus(dto.getStatus());
        res.setPrice(dto.getPrice());
        res.setStartTime(dto.getStartTime());
        res.setEndTime(dto.getEndTime());
        res.setCreatedAt(Instant.now());
        res.setUpdatedAt(Instant.now());
        return reservationRepository.save(res);
    }

    public Reservation updateFromDto(Long id, ReservationDto dto, Authentication auth) {
        Reservation existing = getById(id, auth);
        if (dto.getResourceId() != null) {
            Resource resource = resourceRepository.findById(dto.getResourceId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resource not found: " + dto.getResourceId()));
            existing.setResource(resource);
        }
        if (dto.getStatus() != null) existing.setStatus(dto.getStatus());
        if (dto.getPrice() != null) existing.setPrice(dto.getPrice());
        if (dto.getStartTime() != null) existing.setStartTime(dto.getStartTime());
        if (dto.getEndTime() != null) existing.setEndTime(dto.getEndTime());
        existing.setUpdatedAt(Instant.now());
        return reservationRepository.save(existing);
    }

    public void delete(Long id, Authentication auth) {
        Reservation existing = getById(id, auth);
        reservationRepository.delete(existing);
    }

    private void ensureNoOverlap(Resource resource, java.time.Instant start, java.time.Instant end) {
        // Simple check via specification; consider native query in real-world usage
        Specification<Reservation> overlap = (root, query, cb) -> cb.and(
                cb.equal(root.get("resource"), resource),
                cb.equal(root.get("status"), Status.CONFIRMED),
                cb.lessThan(root.get("startTime"), end),
                cb.greaterThan(root.get("endTime"), start)
        );
        if (reservationRepository.findAll(overlap).size() > 0) {
            throw new IllegalStateException("Overlapping confirmed reservation exists for resource " + resource.getId());
        }
    }
}
