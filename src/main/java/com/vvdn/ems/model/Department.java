package com.vvdn.ems.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.ArrayList;

@Entity
@Table(name="departments")
public class Department {
    @Setter
    @Getter
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Getter
    @Column(nullable=false,unique=true)
    private String name;

    @OneToMany(mappedBy="department")
    private List<Employee> employees=new ArrayList<>();

    public Department(){}

    public Department(String name){
        this.name=name;
    }

}
