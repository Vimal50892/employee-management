package com.vvdn.notification.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;

import java.time.Instant;

@Setter
@Getter
@Entity
public class Notification {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Long id;

    private Long employeeId;

    private String recipient;
    private String type;
    public enum Status { RECORDED, PENDING, SENT, FAILED }

    @Enumerated(EnumType.STRING)
    private Status status;

    @Generated
    @Column(updatable=false,insertable=false)
    private Instant createdAt;

    public Notification() {}

}
