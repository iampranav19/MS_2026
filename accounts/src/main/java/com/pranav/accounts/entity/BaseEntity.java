package com.pranav.accounts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@MappedSuperclass
@Getter
@Setter
public class BaseEntity {

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDate createdAt;

    @Column(name = "created_by", length = 20, nullable = false, updatable = false)
    private String createdBy;

    @Column(name = "updated_at", insertable = false)
    private LocalDate updatedAt;

    @Column(name = "updated_by", length = 20, insertable = false)
    private String updatedBy;
}
