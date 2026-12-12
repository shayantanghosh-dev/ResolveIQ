package com.resolveiq.service;

import com.resolveiq.model.Employee;
import com.resolveiq.model.Technician;
import com.resolveiq.model.Category;
import com.resolveiq.model.SlaPolicy;

import com.resolveiq.repository.EmployeeRepository;
import com.resolveiq.repository.TechnicianRepository;
import com.resolveiq.repository.CategoryRepository;
import com.resolveiq.repository.SlaPolicyRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class MasterDataService {

    private final EmployeeRepository employeeRepository;

    private final TechnicianRepository technicianRepository;

    private final CategoryRepository categoryRepository;

    private final SlaPolicyRepository slaPolicyRepository;


    // Constructor dependency injection

    public MasterDataService(
            EmployeeRepository employeeRepository,
            TechnicianRepository technicianRepository,
            CategoryRepository categoryRepository,
            SlaPolicyRepository slaPolicyRepository) {

        this.employeeRepository = employeeRepository;

        this.technicianRepository = technicianRepository;

        this.categoryRepository = categoryRepository;

        this.slaPolicyRepository = slaPolicyRepository;
    }


    // Retrieve all employees

    public List<Employee> getAllEmployees() {

        return employeeRepository.findAll();
    }


    // Retrieve all technicians

    public List<Technician> getAllTechnicians() {

        return technicianRepository.findAll();
    }


    // Retrieve only active technicians

    public List<Technician> getActiveTechnicians() {

        return technicianRepository.findAllActive();
    }


    // Retrieve all categories

    public List<Category> getAllCategories() {

        return categoryRepository.findAll();
    }


    // Retrieve all SLA policies

    public List<SlaPolicy> getAllSlaPolicies() {

        return slaPolicyRepository.findAll();
    }
}