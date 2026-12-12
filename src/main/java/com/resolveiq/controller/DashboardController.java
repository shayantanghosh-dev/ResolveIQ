package com.resolveiq.controller;

import com.resolveiq.dto.DashboardSummary;
import com.resolveiq.dto.ChartData;

import com.resolveiq.service.DashboardService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;


    // Constructor dependency injection

    public DashboardController(
            DashboardService dashboardService) {

        this.dashboardService = dashboardService;
    }


    // ==========================================
    // 1. COMPLETE DASHBOARD DATA
    // ==========================================

    @GetMapping
    public Map<String, Object> getDashboardData() {

        return dashboardService.getDashboardData();
    }


    // ==========================================
    // 2. DASHBOARD SUMMARY
    // ==========================================

    @GetMapping("/summary")
    public DashboardSummary getSummary() {

        return dashboardService.getSummary();
    }


    // ==========================================
    // 3. STATUS DISTRIBUTION
    // ==========================================

    @GetMapping("/status-distribution")
    public List<ChartData> getStatusDistribution() {

        return dashboardService.getStatusDistribution();
    }


    // ==========================================
    // 4. CATEGORY DISTRIBUTION
    // ==========================================

    @GetMapping("/category-distribution")
    public List<ChartData> getCategoryDistribution() {

        return dashboardService.getCategoryDistribution();
    }


    // ==========================================
    // 5. PRIORITY DISTRIBUTION
    // ==========================================

    @GetMapping("/priority-distribution")
    public List<ChartData> getPriorityDistribution() {

        return dashboardService.getPriorityDistribution();
    }


    // ==========================================
    // 6. DEPARTMENT DISTRIBUTION
    // ==========================================

    @GetMapping("/department-distribution")
    public List<ChartData> getDepartmentDistribution() {

        return dashboardService.getDepartmentDistribution();
    }


    // ==========================================
    // 7. MONTHLY TICKET TRENDS
    // ==========================================

    @GetMapping("/monthly-trends")
    public List<ChartData> getMonthlyTrends() {

        return dashboardService.getMonthlyTrends();
    }


    // ==========================================
    // 8. TECHNICIAN WORKLOAD
    // ==========================================

    @GetMapping("/technician-workload")
    public List<ChartData> getTechnicianWorkload() {

        return dashboardService.getTechnicianWorkload();
    }


    // ==========================================
    // 9. SLA DISTRIBUTION
    // ==========================================

    @GetMapping("/sla-distribution")
    public List<ChartData> getSlaDistribution() {

        return dashboardService.getSlaDistribution();
    }
}