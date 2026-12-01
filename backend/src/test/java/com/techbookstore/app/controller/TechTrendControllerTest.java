package com.techbookstore.app.controller;

import com.techbookstore.app.service.*;
import com.techbookstore.app.service.TechTrendAnalysisService;
import com.techbookstore.app.exception.TechCategoryNotFoundException;
import com.techbookstore.app.dto.TechTrendPayloads;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import com.techbookstore.app.config.SecurityConfig;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import java.util.*;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test class for TechTrendController
 * 技術トレンドコントローラのテストクラス
 */

@WebMvcTest(TechTrendController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
public class TechTrendControllerTest {

    @MockBean
    private CustomerReportService customerReportService;

    @MockBean
    private DashboardReportService dashboardReportService;

    @MockBean
    private InventoryReportService inventoryReportService;

    @MockBean
    private SalesReportService salesReportService;
    @MockBean
    private DemandPlanningAnalysisService demandPlanningAnalysisService;

    @MockBean
    private InventoryAnalyticsService inventoryAnalyticsService;

    @MockBean
    private SalesAnalyticsService salesAnalyticsService;

    @MockBean
    private TechTrendReportService techTrendReportService;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TechTrendAnalysisService techTrendAnalysisService;

    @BeforeEach
    void setUp() {
        // Mock data setup
        var mockReport = new TechTrendPayloads.TechTrendReport();
        var marketOverview = new TechTrendPayloads.MarketOverview();
        marketOverview.totalMarketRevenue = BigDecimal.valueOf(100000);
        marketOverview.averageGrowthRate = BigDecimal.valueOf(12.5);
        marketOverview.totalCategories = 6;
        mockReport.marketOverview = marketOverview;
        
        when(techTrendAnalysisService.generateTechTrendReport()).thenReturn(mockReport);
        
        // Mock emerging technologies
        List<TechTrendPayloads.EmergingTechnology> emergingTech = new ArrayList<>();
        var tech = new TechTrendPayloads.EmergingTechnology();
        tech.categoryName = "React";
        tech.emergingScore = BigDecimal.valueOf(85.0);
        tech.growthRate = BigDecimal.valueOf(15.5);
        emergingTech.add(tech);
        
        when(techTrendAnalysisService.findEmergingTechnologies()).thenReturn(emergingTech);
        
        // Mock correlations
        var correlations = new TechTrendPayloads.TechnologyCorrelations();
        List<TechTrendPayloads.TechnologyRelationship> relationships = new ArrayList<>();
        var relationship = new TechTrendPayloads.TechnologyRelationship();
        relationship.primaryTech = "React";
        relationship.relatedTech = "JavaScript";
        relationship.correlationStrength = BigDecimal.valueOf(0.75);
        relationships.add(relationship);
        correlations.relationships = relationships;
        
        when(techTrendAnalysisService.generateTechnologyCorrelations()).thenReturn(correlations);
    }

    @Test
    void shouldGetTechTrendReport() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/tech-trends/report")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.marketOverview.totalMarketRevenue").value(100000))
                .andExpect(jsonPath("$.marketOverview.averageGrowthRate").value(12.5))
                .andExpect(jsonPath("$.marketOverview.totalCategories").value(6));
    }

    @Test
    void shouldGetEmergingTechnologies() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/tech-trends/emerging")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].categoryName").value("React"))
                .andExpect(jsonPath("$[0].emergingScore").value(85.0))
                .andExpect(jsonPath("$[0].growthRate").value(15.5));
    }

    @Test
    void shouldGetTechnologyCorrelations() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/tech-trends/correlations")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.relationships[0].primaryTech").value("React"))
                .andExpect(jsonPath("$.relationships[0].relatedTech").value("JavaScript"))
                .andExpect(jsonPath("$.relationships[0].correlationStrength").value(0.75));
    }

    @Test
    void shouldGetHealthCheck() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/tech-trends/health")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.service").value("TechTrendAnalysisService"));
    }

    @Test
    void shouldHandleNotFoundCategory() throws Exception {
        when(techTrendAnalysisService.analyzeTechCategoryTrends("NONEXISTENT"))
            .thenThrow(new TechCategoryNotFoundException("NONEXISTENT"));
        
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/tech-trends/categories/NONEXISTENT/analysis")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TECH_CATEGORY_NOT_FOUND"));
    }
}
