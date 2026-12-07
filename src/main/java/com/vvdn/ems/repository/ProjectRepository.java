package com.vvdn.ems.repository;

import com.vvdn.ems.model.Projects;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Projects, Long> {
}
