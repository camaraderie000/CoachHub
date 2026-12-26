package com.coachhub.user.account.repository;

import com.coachhub.user.account.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    boolean existsByEmailNormalized(String emailNormalized);
}