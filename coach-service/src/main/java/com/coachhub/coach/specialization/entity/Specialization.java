package com.coachhub.coach.specialization.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "specializations")
public class Specialization {

    @Id
    @Column(name = "code", length = 50)
    private String code;

    @Column(
            name = "name",
            nullable = false,
            length = 100
    )
    private String name;

    protected Specialization() {
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }
}