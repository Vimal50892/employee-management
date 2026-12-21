package com.vvdn.notification.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Generated;

import java.time.Instant;

@Entity
public class Notification {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Long id;

    private Long employeeId;

    private String recipient;
    private String message;
    private String type;

    @Generated
    @Column(updatable=false,insertable=false)
    private Instant createdAt;

    public Notification() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public void setType(String type){
        this.type=type;
    }

    public String getType(){
        return this.type;
    }

}
