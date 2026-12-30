package com.coachhub.coach.specialization.controller;

import com.coachhub.coach.specialization.dto.SpecializationResponse;
import com.coachhub.coach.specialization.repository.SpecializationRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/specializations")
public class SpecializationController {

    private final SpecializationRepository repository;

    public SpecializationController(
            SpecializationRepository repository
    ) {
        this.repository = repository;
    }

    @GetMapping
    public List<SpecializationResponse> getAll() {

        return repository.findAllByOrderByNameAsc()
                .stream()
                .map(SpecializationResponse::from)
                .toList();
    }
}