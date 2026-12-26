package com.turfbooking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "slot_blocks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SlotBlock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "turfId", nullable = false)
    private Turf turf;

    @Column(nullable = false)
    private LocalDate date;

    /** Start hour (inclusive), e.g., 9 means block starts at 09:00 */
    @Column(name = "start_hour", nullable = false)
    private Integer startHour;

    /** End hour (exclusive), e.g., 11 means block ends at 11:00 */
    @Column(name = "end_hour", nullable = false)
    private Integer endHour;

    @Column(nullable = false, length = 255)
    private String reason;
}
