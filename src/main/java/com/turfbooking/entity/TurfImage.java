package com.turfbooking.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "turf_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TurfImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "turfId", nullable = false)
    private Turf turf;

    @Column(nullable = false, length = 500)
    private String imgUrl;

    @Column(nullable = false)
    private Boolean isPrimary;
}
