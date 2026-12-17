package com.vvdn.ems.model;


import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @CreatedDate
    @Column(name="created_at",nullable=false,updatable=false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name="updated_at",nullable=false)
    private Instant updatedAt;

    @CreatedBy
    @Column(name="created_by",updatable=false,length=100)
    private String createdBy;

    @LastModifiedBy
    @Column(name="updated_by",length=100)
    private String updatedBy;

    @Version
    @Column(nullable=false)
    private Long version;

    public Long getVersion() {
        return version;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
