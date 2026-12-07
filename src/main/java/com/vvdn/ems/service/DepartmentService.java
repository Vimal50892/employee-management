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
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class DepartmentService {

    DepartmentRepository departmentRepository;
    DepartmentMapper departmentMapper;
    EmployeeMapper employeeMapper;
    EmployeeRepository employeeRepository;

    public DepartmentService(DepartmentRepository departmentRepository, DepartmentMapper departmentMapper, EmployeeMapper employeeMapper, EmployeeRepository employeeRepository){
        this.departmentRepository=departmentRepository;
        this.departmentMapper=departmentMapper;
        this.employeeMapper=employeeMapper;
        this.employeeRepository=employeeRepository;
    }
    public DepartmentResponse getDepartmentById(Long id){
        return departmentMapper.entityToResponse(departmentRepository.findDepartmentById(id).orElseThrow(
                () -> new ResourceNotFoundException("Department not found with ID:"+id)
        ));
    }
    public DepartmentResponse getDepartmentByName(String name){
        return departmentMapper.entityToResponse(departmentRepository.findDepartmentByName(name).orElseThrow(
                () -> new ResourceNotFoundException("Department not found with Name:"+name)
        ));
    }
    public List<EmployeeResponse> getEmployeesByDepartment(Long id){
        return employeeMapper.toResponses(departmentRepository.findEmployeesByDepartment(id));
    }

    public DepartmentResponse addDepartment(DepartmentRequest departmentRequest){
        Department department=departmentMapper.requestToEntity(departmentRequest);
        Department savedDepartment=departmentRepository.save(department);
        return departmentMapper.entityToResponse(savedDepartment);
    }

    public DepartmentResponse updateDepartment(Long id, DepartmentRequest departmentRequest) {
        Department department = departmentRepository.findDepartmentById(id).orElseThrow(
                () -> new ResourceNotFoundException("Department not found with ID:"+id)
        );
        if(departmentRepository.existsDepartmentByNameAndIdNot(departmentRequest.name(),id)){
            throw new DuplicateResourceException("Department with that name already exists");
        }
        departmentMapper.updateEntity(departmentRequest, department);
        Department savedDepartment = departmentRepository.save(department);
        return departmentMapper.entityToResponse(savedDepartment);
    }

    public void deleteDepartment(Long id){
        Department department=departmentRepository.findById(id).orElseThrow(
                () -> new ResourceNotFoundException("Department not found with ID:"+id)
        );
        if(employeeRepository.existsEmployeeByDepartment(department)){
            throw new InvalidOperationException("Cannot delete departments as employees are assigned to it");
        }
        departmentRepository.delete(department);
    }
}
