package com.vvdn.ems;

import com.vvdn.ems.dto.DepartmentRequest;
import com.vvdn.ems.dto.DepartmentResponse;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.repository.DepartmentRepository;
import com.vvdn.ems.service.DepartmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
public class DepartmentCacheIT {

    @Autowired
    DepartmentService departmentService;
    @Autowired
    CacheManager cacheManager;
    @MockitoSpyBean
    DepartmentRepository departmentRepository;

    @BeforeEach
    void clearCache(){
        cacheManager.getCache("departments").clear();
        cacheManager.getCache("department").clear();
        cacheManager.getCache("departmentByName").clear();
    }

    @Test
    void secondCallComesFromCache(){
        departmentService.getAll();
        departmentService.getAll();

        verify(departmentRepository,times(1)).findAll();
    }

    @Test
    void deleteRemovesFromCache() {
        DepartmentResponse department = departmentService.addDepartment(
                new DepartmentRequest("Engineering", null)
        );
        Long id = department.id();
        departmentService.getAll();
        departmentService.getDepartmentById(id);
        departmentService.getAll();
        departmentService.getDepartmentById(id);

        verify(departmentRepository, times(1)).findAll();
        verify(departmentRepository, times(1)).findDepartmentById(id);

        departmentService.deleteDepartment(id);

        assertThat(departmentService.getAll())
                .extracting(DepartmentResponse::id)
                .doesNotContain(id);

        assertThatThrownBy(() -> departmentService.getDepartmentById(id))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(departmentRepository, times(2)).findAll();
        verify(departmentRepository, times(2)).findDepartmentById(id);
    }
}
