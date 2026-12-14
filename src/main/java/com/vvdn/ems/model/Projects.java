package com.vvdn.ems.model;


import jakarta.persistence.*;
import lombok.Setter;
import lombok.Getter;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name="projects")
public class Projects {

    @Getter
    @Setter
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @Getter
    @Setter
    @Column(nullable=false)
    private String name;

    @ManyToMany(mappedBy="projects")
    private Set<Employee> employees=new HashSet<>();

    public Projects(){}

    public Projects(String name){
        this.name=name;
    }

    public Set<Employee> getEmployees() {
        return employees;
    }
}
