package com.resolveiq.controller;

import com.resolveiq.model.Employee;
import com.resolveiq.model.Technician;
import com.resolveiq.model.Category;
import com.resolveiq.model.SlaPolicy;

import com.resolveiq.service.MasterDataService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class MasterDataController {

    private final MasterDataService masterDataService;


    // Constructor dependency injection

    public MasterDataController(
            MasterDataService masterDataService) {

        this.masterDataService = masterDataService;
    }


    // ==========================================
    // 1. GET ALL EMPLOYEES
    // ==========================================

    @GetMapping("/employees")
    public List<Employee> getAllEmployees() {

        var a=com.resolveiq.security.Account.current();
        return masterDataService.getAllEmployees().stream().filter(e->a==null || a.admin() || java.util.Objects.equals(a.employeeId(),e.getEmployeeId())).toList();
    }


    // ==========================================
    // 2. GET ALL TECHNICIANS
    // ==========================================

    @GetMapping("/technicians")
    public List<Technician> getAllTechnicians() {

        return masterDataService.getAllTechnicians();
    }


    // ==========================================
    // 3. GET ACTIVE TECHNICIANS
    // ==========================================

    @GetMapping("/technicians/active")
    public List<Technician> getActiveTechnicians() {

        return masterDataService.getActiveTechnicians();
    }


    // ==========================================
    // 4. GET ALL CATEGORIES
    // ==========================================

    @GetMapping("/categories")
    public List<Category> getAllCategories() {

        return masterDataService.getAllCategories();
    }


    // ==========================================
    // 5. GET ALL SLA POLICIES
    // ==========================================

    @GetMapping("/sla-policies")
    public List<SlaPolicy> getAllSlaPolicies() {

        return masterDataService.getAllSlaPolicies();
    }
}