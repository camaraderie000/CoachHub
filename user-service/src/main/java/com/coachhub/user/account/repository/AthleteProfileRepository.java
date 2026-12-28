package com.coachhub.user.account.repository;

import com.coachhub.user.account.entity.AthleteProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AthleteProfileRepository
        extends JpaRepository<AthleteProfile, UUID> {
}