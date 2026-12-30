package com.coachhub.coach.specialization.repository;

import com.coachhub.coach.specialization.entity.Specialization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpecializationRepository
        extends JpaRepository<Specialization, String> {

    List<Specialization> findAllByOrderByNameAsc();
}