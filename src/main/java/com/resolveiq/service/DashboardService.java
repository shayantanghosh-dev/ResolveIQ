package com.resolveiq.service;

import com.resolveiq.dto.DashboardSummary;
import com.resolveiq.dto.ChartData;

import com.resolveiq.repository.DashboardRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final DashboardRepository dashboardRepository;


    // Constructor dependency injection

    public DashboardService(
            DashboardRepository dashboardRepository) {

        this.dashboardRepository =
                dashboardRepository;
    }


    // ==========================================
    // 1. DASHBOARD SUMMARY
    // ==========================================

    public DashboardSummary getSummary() {

        return dashboardRepository.getSummary();
    }


    // ==========================================
    // 2. STATUS DISTRIBUTION
    // ==========================================

    public List<ChartData> getStatusDistribution() {

        return dashboardRepository
                .getStatusDistribution();
    }


    // ==========================================
    // 3. CATEGORY DISTRIBUTION
    // ==========================================

    public List<ChartData> getCategoryDistribution() {

        return dashboardRepository
                .getCategoryDistribution();
    }


    // ==========================================
    // 4. PRIORITY DISTRIBUTION
    // ==========================================

    public List<ChartData> getPriorityDistribution() {

        return dashboardRepository
                .getPriorityDistribution();
    }


    // ==========================================
    // 5. DEPARTMENT DISTRIBUTION
    // ==========================================

    public List<ChartData> getDepartmentDistribution() {

        return dashboardRepository
                .getDepartmentDistribution();
    }


    // ==========================================
    // 6. MONTHLY TICKET TRENDS
    // ==========================================

    public List<ChartData> getMonthlyTrends() {

        return dashboardRepository
                .getMonthlyTrends();
    }


    // ==========================================
    // 7. TECHNICIAN WORKLOAD
    // ==========================================

    public List<ChartData> getTechnicianWorkload() {

        return dashboardRepository
                .getTechnicianWorkload();
    }


    // ==========================================
    // 8. SLA DISTRIBUTION
    // ==========================================

    public List<ChartData> getSlaDistribution() {

        return dashboardRepository
                .getSlaDistribution();
    }


    // ==========================================
    // 9. COMPLETE DASHBOARD DATA
    // ==========================================

    public Map<String, Object> getDashboardData() {

        Map<String, Object> dashboard =
                new LinkedHashMap<>();

        dashboard.put(
                "summary",
                getSummary()
        );

        dashboard.put(
                "statusDistribution",
                getStatusDistribution()
        );

        dashboard.put(
                "categoryDistribution",
                getCategoryDistribution()
        );

        dashboard.put(
                "priorityDistribution",
                getPriorityDistribution()
        );

        dashboard.put(
                "departmentDistribution",
                getDepartmentDistribution()
        );

        dashboard.put(
                "monthlyTrends",
                getMonthlyTrends()
        );

        dashboard.put(
                "technicianWorkload",
                getTechnicianWorkload()
        );

        dashboard.put(
                "slaDistribution",
                getSlaDistribution()
        );

        return dashboard;
    }
}