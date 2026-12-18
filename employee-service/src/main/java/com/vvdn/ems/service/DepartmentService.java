package com.vvdn.ems.service;

import com.vvdn.ems.dto.DepartmentRequest;
import com.vvdn.ems.dto.DepartmentResponse;
import com.vvdn.ems.dto.EmployeeResponse;
import com.vvdn.ems.exception.DuplicateResourceException;
import com.vvdn.ems.exception.InvalidOperationException;
import com.vvdn.ems.exception.ResourceNotFoundException;
import com.vvdn.ems.mapper.DepartmentMapper;
import com.vvdn.ems.mapper.EmployeeMapper;
import com.vvdn.ems.model.Department;
import com.vvdn.ems.repository.DepartmentRepository;
import com.vvdn.ems.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;
    private final EmployeeMapper employeeMapper;
    private final EmployeeRepository employeeRepository;
    private static final Logger log= LoggerFactory.getLogger(DepartmentService.class);

    public DepartmentService(DepartmentRepository departmentRepository, DepartmentMapper departmentMapper, EmployeeMapper employeeMapper, EmployeeRepository employeeRepository){
        this.departmentRepository=departmentRepository;
        this.departmentMapper=departmentMapper;
        this.employeeMapper=employeeMapper;
        this.employeeRepository=employeeRepository;
    }

    @Cacheable(cacheNames="departments")
    public List<DepartmentResponse> getAll(){
        return departmentMapper.toResponses(departmentRepository.findAll());
    }
    @Cacheable(cacheNames = "department", key = "#id")
    public DepartmentResponse getDepartmentById(Long id){
        return departmentMapper.entityToResponse(departmentRepository.findDepartmentById(id).orElseThrow(
                () -> new ResourceNotFoundException("Department not found with ID:"+id)
        ));
    }
    @Cacheable(cacheNames="departmentByName",key="#name")
    public DepartmentResponse getDepartmentByName(String name){
        return departmentMapper.entityToResponse(departmentRepository.findDepartmentByName(name).orElseThrow(
                () -> new ResourceNotFoundException("Department not found with Name:"+name)
        ));
    }
    public List<EmployeeResponse> getEmployeesByDepartment(Long id){
        return employeeMapper.toResponses(departmentRepository.findEmployeesByDepartment(id));
    }

    @CacheEvict(cacheNames = "departments",allEntries = true)
    @Transactional
    public DepartmentResponse addDepartment(DepartmentRequest departmentRequest){
        if(departmentRepository.existsByName(departmentRequest.name())){
            throw new DuplicateResourceException("Department with that name already exists");
        }
        Department department=departmentMapper.requestToEntity(departmentRequest);
        Department savedDepartment=departmentRepository.save(department);
        log.info("Saved department with ID={}",savedDepartment.getId());
        return departmentMapper.entityToResponse(savedDepartment);
    }

    @Caching(evict={
            @CacheEvict(cacheNames="departments",allEntries=true),
            @CacheEvict(cacheNames="department",key="#id"),
            @CacheEvict(cacheNames="departmentByName",allEntries = true)
    })
    @Transactional
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest departmentRequest) {
        Department department = departmentRepository.findDepartmentById(id).orElseThrow(
                () -> new ResourceNotFoundException("Department not found with ID:"+id)
        );
        VersionCheck.requireCurrent(department, departmentRequest.version());
        if(departmentRepository.existsDepartmentByNameAndIdNot(departmentRequest.name(),id)){
            throw new DuplicateResourceException("Department with that name already exists");
        }
        departmentMapper.updateEntity(departmentRequest, department);
        Department savedDepartment = departmentRepository.saveAndFlush(department);
        log.info("Updated department with ID={}",savedDepartment.getId());
        return departmentMapper.entityToResponse(savedDepartment);
    }

    @Caching(evict={
            @CacheEvict(cacheNames="departments",allEntries=true),
            @CacheEvict(cacheNames="department",key="#id"),
            @CacheEvict(cacheNames="departmentByName",allEntries = true)
    })
    @Transactional
    public void deleteDepartment(Long id){
        Department department=departmentRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Department not found with ID:"+id)
        );
        if(employeeRepository.existsEmployeeByDepartment(department)){
            throw new InvalidOperationException("Cannot delete departments as employees are assigned to it");
        }
        departmentRepository.delete(department);
        log.info("Deleted department with ID={}",id);
    }
}
