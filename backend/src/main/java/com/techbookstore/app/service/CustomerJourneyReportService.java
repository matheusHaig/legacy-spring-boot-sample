package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Arrays;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerJourneyReportService {

    private static final Logger logger = LoggerFactory.getLogger(CustomerJourneyReportService.class);

    private final CustomerReportService customerReportService;

    public CustomerJourneyReportService(CustomerReportService customerReportService) {
        this.customerReportService = customerReportService;
    }

    public ReportPayloads.CustomerTechJourneyJourney generateCustomerTechJourney(Long customerId, String analysisType) {

        logger.info("Getting customer tech journey analysis for customer: {}, type: {}",
                   customerId, analysisType);

        ReportPayloads.CustomerTechJourneyJourney journey = new ReportPayloads.CustomerTechJourneyJourney();

        // Basic customer analytics
        CustomerAnalyticsDto customerAnalytics = customerReportService.generateCustomerAnalytics();
        journey.customerAnalytics = customerAnalytics;

        // Tech skill progression
        journey.techSkillProgression = generateTechSkillProgression(customerId);

        // Learning path analysis
        journey.learningPathAnalysis = generateLearningPathAnalysis(customerId);

        // Customer lifecycle analysis
        journey.customerLifecycleAnalysis = generateCustomerLifecycleAnalysis();

        // Extended RFM with tech considerations
        journey.extendedRfmAnalysis = generateExtendedRfmAnalysis();

        return journey;
    }

    private ReportPayloads.TechSkillProgressionResult generateTechSkillProgression(Long customerId) {
        ReportPayloads.TechSkillProgressionResult result = new ReportPayloads.TechSkillProgressionResult();
        result.skillPath = Arrays.asList("HTML/CSS", "JavaScript", "React", "Node.js");
        result.currentLevel = "Intermediate React";
        result.nextRecommendations = Arrays.asList("Advanced React Patterns", "React Testing");
        result.progressRate = "Normal (3 months per level)";
        return result;
    }

    private ReportPayloads.LearningPathAnalysisResult generateLearningPathAnalysis(Long customerId) {
        ReportPayloads.LearningPathAnalysisSuccessRates successRates = new ReportPayloads.LearningPathAnalysisSuccessRates();
        successRates.frontend = 85.7;
        successRates.backend = 79.3;
        successRates.fullstack = 72.1;

        ReportPayloads.LearningPathAnalysisResult result = new ReportPayloads.LearningPathAnalysisResult();
        result.commonPaths = Arrays.asList(
            "Frontend: HTML -> CSS -> JS -> Framework",
            "Backend: Programming Language -> Framework -> Database",
            "Full-stack: Frontend + Backend + DevOps"
        );
        result.successRates = successRates;
        return result;
    }

    private ReportPayloads.CustomerLifecycleAnalysisResult generateCustomerLifecycleAnalysis() {
        ReportPayloads.CustomerLifecycleAnalysisNewcomer newcomer = new ReportPayloads.CustomerLifecycleAnalysisNewcomer();
        newcomer.count = 45;
        newcomer.avgValue = 2800;

        ReportPayloads.CustomerLifecycleAnalysisDeveloping developing = new ReportPayloads.CustomerLifecycleAnalysisDeveloping();
        developing.count = 78;
        developing.avgValue = 5200;

        ReportPayloads.CustomerLifecycleAnalysisAdvanced advanced = new ReportPayloads.CustomerLifecycleAnalysisAdvanced();
        advanced.count = 34;
        advanced.avgValue = 8900;

        ReportPayloads.CustomerLifecycleAnalysisExpert expert = new ReportPayloads.CustomerLifecycleAnalysisExpert();
        expert.count = 12;
        expert.avgValue = 15600;

        ReportPayloads.CustomerLifecycleAnalysisStages stages = new ReportPayloads.CustomerLifecycleAnalysisStages();
        stages.newcomer = newcomer;
        stages.developing = developing;
        stages.advanced = advanced;
        stages.expert = expert;

        ReportPayloads.CustomerLifecycleAnalysisResult result = new ReportPayloads.CustomerLifecycleAnalysisResult();
        result.stages = stages;
        return result;
    }

    private ReportPayloads.ExtendedRfmAnalysisResult generateExtendedRfmAnalysis() {
        ReportPayloads.ExtendedRfmAnalysisTechChampions techChampions = new ReportPayloads.ExtendedRfmAnalysisTechChampions();
        techChampions.recency = 5;
        techChampions.frequency = 5;
        techChampions.monetary = 5;
        techChampions.techDiversity = 5;

        ReportPayloads.ExtendedRfmAnalysisTechLoyal techLoyal = new ReportPayloads.ExtendedRfmAnalysisTechLoyal();
        techLoyal.recency = 4;
        techLoyal.frequency = 4;
        techLoyal.monetary = 4;
        techLoyal.techDiversity = 3;

        ReportPayloads.ExtendedRfmAnalysisEmergingTechAdopters emergingTechAdopters = new ReportPayloads.ExtendedRfmAnalysisEmergingTechAdopters();
        emergingTechAdopters.recency = 5;
        emergingTechAdopters.frequency = 3;
        emergingTechAdopters.monetary = 3;
        emergingTechAdopters.techDiversity = 4;

        ReportPayloads.ExtendedRfmAnalysisTechRfmSegments techRfmSegments = new ReportPayloads.ExtendedRfmAnalysisTechRfmSegments();
        techRfmSegments.techChampions = techChampions;
        techRfmSegments.techLoyal = techLoyal;
        techRfmSegments.emergingTechAdopters = emergingTechAdopters;

        ReportPayloads.ExtendedRfmAnalysisResult result = new ReportPayloads.ExtendedRfmAnalysisResult();
        result.techRfmSegments = techRfmSegments;
        return result;
    }
}
