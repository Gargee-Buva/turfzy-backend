package com.turfbooking.service;

import com.turfbooking.dto.response.SportResponse;
import com.turfbooking.repository.SportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SportService {

    private final SportRepository sportRepository;

    @Transactional(readOnly = true)
    public List<SportResponse> getAllSports() {
        return sportRepository.findAll().stream()
                .map(sport -> SportResponse.builder()
                        .sportId(sport.getSportId())
                        .sportName(sport.getSportName())
                        .build())
                .sorted((a, b) -> a.getSportName().compareToIgnoreCase(b.getSportName()))
                .collect(Collectors.toList());
    }
}
