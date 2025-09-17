package com.lade.controller;

import com.lade.dto.ReservationDto;
import com.lade.entity.Reservation;
import com.lade.entity.Status;
import com.lade.service.ReservationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Parameter;
import org.springdoc.core.annotations.ParameterObject;

import java.math.BigDecimal;

@RestController
@RequestMapping("/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public Page<Reservation> listReservations(
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @ParameterObject Pageable pageable,
            @Parameter(hidden = true) Authentication auth) {
        return reservationService.list(status, minPrice, maxPrice, pageable, auth);
    }

    @GetMapping("/{id}")
    public Reservation getReservation(@PathVariable Long id, @Parameter(hidden = true) Authentication auth) {
        return reservationService.getById(id, auth);
    }

    @PostMapping
    public Reservation createReservation(@RequestBody ReservationDto reservation,
            @Parameter(hidden = true) Authentication auth) {
        return reservationService.createFromDto(reservation, auth);
    }

    @PutMapping("/{id}")
    public Reservation updateReservation(@PathVariable Long id, @RequestBody ReservationDto reservation,
            @Parameter(hidden = true) Authentication auth) {
        return reservationService.updateFromDto(id, reservation, auth);
    }

    @DeleteMapping("/{id}")
    public void deleteReservation(@PathVariable Long id, @Parameter(hidden = true) Authentication auth) {
        reservationService.delete(id, auth);
    }
}
