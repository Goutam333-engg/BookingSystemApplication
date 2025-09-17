package com.lade.dto;

import com.lade.entity.Status;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
public class ReservationDto {
    private Long id;
    private Long resourceId;
    private Long userId;
    private Status status;
    private BigDecimal price;
    private Instant startTime;
    private Instant endTime;
}
