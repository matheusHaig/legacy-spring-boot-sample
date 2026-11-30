package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.dto.TechCategoryAnalysisDto;
import com.techbookstore.app.exception.TechCategoryNotFoundException;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for comprehensive tech trend analysis
 * 包括的技術トレンド分析サービス
 */
@Service
@Transactional(readOnly = true)
public class TechTrendAnalysisService {

    private static final Logger logger = LoggerFactory.getLogger(TechTrendAnalysisService.class);

    private final TechCategoryRepository techCategoryRepository;
    private final TechTrendAnalysisRepository trendAnalysisRepository;
    private final TechRelationshipRepository relationshipRepository;

    public TechTrendAnalysisService(TechCategoryRepository techCategoryRepository, TechTrendAnalysisRepository trendAnalysisRepository, TechRelationshipRepository relationshipRepository) {
        this.techCategoryRepository = techCategoryRepository;
        this.trendAnalysisRepository = trendAnalysisRepository;
        this.relationshipRepository = relationshipRepository;
    }

    /**
     * Generate comprehensive tech trend report
     * 包括的技術トレンドレポート生成
     */
    public TechTrendPayloads.TechTrendReport generateTechTrendReport() {
        logger.info("Generating comprehensive tech trend report");
        
        TechTrendPayloads.TechTrendReport report = new TechTrendPayloads.TechTrendReport();
        
        // Overall market analysis
        report.marketOverview = generateMarketOverview();
        
        // Category analysis
        report.categoryAnalysis = generateAllCategoryAnalysis();
        
        // Emerging technologies
        report.emergingTechnologies = findEmergingTechnologies();
        
        // Technology correlations
        report.technologyCorrelations = generateTechnologyCorrelations();
        
        // Investment recommendations
        report.investmentRecommendations = generateInvestmentRecommendations();
        
        report.reportDate = LocalDate.now();
        
        return report;
    }

    /**
     * Analyze specific tech category trends
     * 特定技術カテゴリトレンド分析
     */
    public TechCategoryAnalysisDto analyzeTechCategoryTrends(String categoryCode) {
        logger.info("Analyzing tech trends for category: {}", categoryCode);
        
        Optional<TechCategory> categoryOpt = techCategoryRepository.findByCategoryCode(categoryCode);
        if (!categoryOpt.isPresent()) {
            throw new TechCategoryNotFoundException(categoryCode);
        }
        
        TechCategory category = categoryOpt.get();
        LocalDate analysisDate = LocalDate.now();
        
        TechCategoryAnalysisDto analysis = new TechCategoryAnalysisDto(analysisDate, categoryCode, category.getCategoryName());
        
        // Generate comprehensive metrics
        analysis.setMetrics(generateTechCategoryMetrics(category));
        analysis.setTrend(generateTechCategoryTrend(category));
        analysis.setCompetitiveTechnologies(generateCompetitiveTechAnalysis(category));
        analysis.setSubCategories(generateSubCategoryAnalysis(category));
        analysis.setLifecycle(generateTechLifecycleAnalysis(category));
        
        return analysis;
    }

    /**
     * Find emerging technologies based on various criteria
     * 複数の基準による新興技術検出
     */
    public List<TechTrendPayloads.EmergingTechnology> findEmergingTechnologies() {
        logger.info("Finding emerging technologies");
        
        LocalDate threeMonthsAgo = LocalDate.now().minusMonths(3);
        List<TechTrendAnalysis> emergingTrends = trendAnalysisRepository.findEmergingTechnologies(threeMonthsAgo);
        
        return emergingTrends.stream()
            .map(this::convertTrendAnalysisToMap)
            .collect(Collectors.toList());
    }

    /**
     * Generate technology correlation matrix
     * 技術相関マトリックス生成
     */
    public TechTrendPayloads.TechnologyCorrelations generateTechnologyCorrelations() {
        logger.info("Generating technology correlation matrix");
        
        List<TechRelationship> relationships = relationshipRepository.findStrongCorrelations(new BigDecimal("0.3"));
        
        TechTrendPayloads.TechnologyCorrelations correlationMatrix = new TechTrendPayloads.TechnologyCorrelations();
        correlationMatrix.relationships = relationships.stream()
            .map(this::convertRelationshipToMap)
            .collect(Collectors.toList());
        correlationMatrix.totalRelationships = relationships.size();
        
        return correlationMatrix;
    }

    /**
     * Generate lifecycle distribution analysis
     * ライフサイクル分布分析
     */
    public TechTrendPayloads.LifecycleDistribution generateLifecycleDistribution() {
        logger.info("Generating lifecycle distribution analysis");
        
        List<TechTrendAnalysis> latestAnalysis = trendAnalysisRepository.findLatestAnalysisForAllCategories();
        
        Map<String, Long> distribution = latestAnalysis.stream()
            .filter(analysis -> analysis.getLifecycleStage() != null)
            .collect(Collectors.groupingBy(
                analysis -> analysis.getLifecycleStage().name(),
                Collectors.counting()
            ));
        
        TechTrendPayloads.LifecycleDistribution result = new TechTrendPayloads.LifecycleDistribution();
        result.distribution = distribution;
        result.totalCategories = latestAnalysis.size();
        result.analysisDate = LocalDate.now();
        
        return result;
    }

    /**
     * Generate investment recommendations based on trend analysis
     * トレンド分析に基づく投資推奨
     */
    public List<TechTrendPayloads.InvestmentRecommendation> generateInvestmentRecommendations() {
        logger.info("Generating investment recommendations");
        
        List<TechTrendAnalysis> latestAnalysis = trendAnalysisRepository.findLatestAnalysisForAllCategories();
        
        return latestAnalysis.stream()
            .filter(analysis -> analysis.getInvestmentRecommendation() != null)
            .sorted((a, b) -> {
                // Sort by emerging score and growth rate
                BigDecimal scoreA = calculateInvestmentScore(a);
                BigDecimal scoreB = calculateInvestmentScore(b);
                return scoreB.compareTo(scoreA);
            })
            .limit(10)
            .map(this::convertAnalysisToInvestmentRecommendation)
            .collect(Collectors.toList());
    }

    // Private helper methods

    private TechTrendPayloads.MarketOverview generateMarketOverview() {
        TechTrendPayloads.MarketOverview overview = new TechTrendPayloads.MarketOverview();
        
        // Calculate overall market metrics
        List<TechTrendAnalysis> latestAnalysis = trendAnalysisRepository.findLatestAnalysisForAllCategories();
        
        BigDecimal totalRevenue = latestAnalysis.stream()
            .filter(analysis -> analysis.getTotalRevenue() != null)
            .map(TechTrendAnalysis::getTotalRevenue)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal avgGrowthRate = latestAnalysis.isEmpty()
                ? BigDecimal.ZERO.setScale(2)
                : latestAnalysis.stream()
            .filter(analysis -> analysis.getGrowthRate() != null)
            .map(TechTrendAnalysis::getGrowthRate)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(new BigDecimal(latestAnalysis.size()), 2, RoundingMode.HALF_UP);
        
        overview.totalMarketRevenue = totalRevenue;
        overview.averageGrowthRate = avgGrowthRate;
        overview.totalCategories = latestAnalysis.size();
        overview.analysisDate = LocalDate.now();
        
        return overview;
    }

    private List<TechCategoryAnalysisDto> generateAllCategoryAnalysis() {
        List<TechCategory> topLevelCategories = techCategoryRepository.findTopLevelCategories();
        
        return topLevelCategories.stream()
            .map(category -> analyzeTechCategoryTrends(category.getCategoryCode()))
            .collect(Collectors.toList());
    }

    private TechCategoryAnalysisDto.TechCategoryMetrics generateTechCategoryMetrics(TechCategory category) {
        // Get latest trend analysis for the category
        List<TechTrendAnalysis> trends = trendAnalysisRepository.findByTechCategoryCode(category.getCategoryCode());
        
        if (trends.isEmpty()) {
            // Return default metrics if no analysis exists
            return new TechCategoryAnalysisDto.TechCategoryMetrics(0, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        
        TechTrendAnalysis latest = trends.get(0);
        
        TechCategoryAnalysisDto.TechCategoryMetrics metrics = new TechCategoryAnalysisDto.TechCategoryMetrics();
        metrics.setTotalRevenue(latest.getTotalRevenue() != null ? latest.getTotalRevenue() : BigDecimal.ZERO);
        metrics.setMarketShare(latest.getMarketShare() != null ? latest.getMarketShare() : BigDecimal.ZERO);
        metrics.setTotalBooks(latest.getTotalUnitsSold() != null ? latest.getTotalUnitsSold() : 0);
        
        return metrics;
    }

    private TechCategoryAnalysisDto.TechCategoryTrend generateTechCategoryTrend(TechCategory category) {
        List<TechTrendAnalysis> trends = trendAnalysisRepository.findByTechCategoryCode(category.getCategoryCode());
        
        if (trends.isEmpty()) {
            return new TechCategoryAnalysisDto.TechCategoryTrend("STABLE", BigDecimal.ZERO, "LOW");
        }
        
        TechTrendAnalysis latest = trends.get(0);
        
        String trendDirection = latest.getTrendDirection() != null ? latest.getTrendDirection().name() : "STABLE";
        BigDecimal growthRate = latest.getGrowthRate() != null ? latest.getGrowthRate() : BigDecimal.ZERO;
        
        return new TechCategoryAnalysisDto.TechCategoryTrend(trendDirection, growthRate, "MEDIUM");
    }

    private List<TechCategoryAnalysisDto.CompetitiveTech> generateCompetitiveTechAnalysis(TechCategory category) {
        List<TechRelationship> relationships = relationshipRepository.findRelationshipsForCategory(category.getCategoryCode());
        
        return relationships.stream()
            .filter(rel -> rel.getRelationshipType() == TechRelationship.RelationshipType.COMPETITIVE)
            .map(rel -> {
                TechCategory relatedTech = rel.getRelatedTech().getId().equals(category.getId()) 
                    ? rel.getPrimaryTech() : rel.getRelatedTech();
                
                TechCategoryAnalysisDto.CompetitiveTech comp = new TechCategoryAnalysisDto.CompetitiveTech();
                comp.setTechName(relatedTech.getCategoryName());
                comp.setCompetitorCategory(relatedTech.getCategoryCode());
                comp.setMarketShareImpact(rel.getCorrelationStrength().abs());
                comp.setRelationshipType("COMPETITIVE");
                
                return comp;
            })
            .collect(Collectors.toList());
    }

    private List<TechCategoryAnalysisDto.SubCategoryAnalysis> generateSubCategoryAnalysis(TechCategory category) {
        List<TechCategory> subCategories = techCategoryRepository.findByParent(category);
        
        return subCategories.stream()
            .map(subCat -> {
                TechCategoryAnalysisDto.SubCategoryAnalysis analysis = new TechCategoryAnalysisDto.SubCategoryAnalysis();
                analysis.setSubCategoryCode(subCat.getCategoryCode());
                analysis.setSubCategoryName(subCat.getCategoryName());
                
                // Get revenue and market share for subcategory
                List<TechTrendAnalysis> subTrends = trendAnalysisRepository.findByTechCategoryCode(subCat.getCategoryCode());
                if (!subTrends.isEmpty()) {
                    TechTrendAnalysis latest = subTrends.get(0);
                    analysis.setRevenue(latest.getTotalRevenue());
                    analysis.setMarketShare(latest.getMarketShare());
                }
                
                return analysis;
            })
            .collect(Collectors.toList());
    }

    private TechCategoryAnalysisDto.TechLifecycleAnalysis generateTechLifecycleAnalysis(TechCategory category) {
        List<TechTrendAnalysis> trends = trendAnalysisRepository.findByTechCategoryCode(category.getCategoryCode());
        
        if (trends.isEmpty()) {
            return new TechCategoryAnalysisDto.TechLifecycleAnalysis("MATURITY", 18, "STABLE");
        }
        
        TechTrendAnalysis latest = trends.get(0);
        String currentStage = latest.getLifecycleStage() != null ? latest.getLifecycleStage().name() : "MATURITY";
        
        TechCategoryAnalysisDto.TechLifecycleAnalysis lifecycle = new TechCategoryAnalysisDto.TechLifecycleAnalysis();
        lifecycle.setCurrentStage(currentStage);
        lifecycle.setEstimatedMonthsInStage(18); // Default estimate
        lifecycle.setNextStageProjection("STABLE");
        lifecycle.setInvestmentRecommendation(latest.getInvestmentRecommendation());
        
        return lifecycle;
    }

    private TechTrendPayloads.EmergingTechnology convertTrendAnalysisToMap(TechTrendAnalysis analysis) {
        TechTrendPayloads.EmergingTechnology map = new TechTrendPayloads.EmergingTechnology();
        map.categoryCode = analysis.getTechCategory().getCategoryCode();
        map.categoryName = analysis.getTechCategory().getCategoryName();
        map.emergingScore = analysis.getEmergingScore();
        map.growthRate = analysis.getGrowthRate();
        map.lifecycleStage = (analysis.getLifecycleStage() == null ? null : analysis.getLifecycleStage().toString());
        map.analysisDate = analysis.getAnalysisDate();
        return map;
    }

    private TechTrendPayloads.TechnologyRelationship convertRelationshipToMap(TechRelationship relationship) {
        TechTrendPayloads.TechnologyRelationship map = new TechTrendPayloads.TechnologyRelationship();
        map.primaryTech = relationship.getPrimaryTech().getCategoryName();
        map.relatedTech = relationship.getRelatedTech().getCategoryName();
        map.relationshipType = (relationship.getRelationshipType() == null ? null : relationship.getRelationshipType().toString());
        map.correlationStrength = relationship.getCorrelationStrength();
        map.confidenceLevel = (relationship.getConfidenceLevel() == null ? null : relationship.getConfidenceLevel().toString());
        return map;
    }

    private BigDecimal calculateInvestmentScore(TechTrendAnalysis analysis) {
        BigDecimal score = BigDecimal.ZERO;
        
        if (analysis.getEmergingScore() != null) {
            score = score.add(analysis.getEmergingScore().multiply(new BigDecimal("0.4")));
        }
        
        if (analysis.getGrowthRate() != null) {
            score = score.add(analysis.getGrowthRate().multiply(new BigDecimal("0.3")));
        }
        
        if (analysis.getMarketShare() != null) {
            score = score.add(analysis.getMarketShare().multiply(new BigDecimal("0.3")));
        }
        
        return score;
    }

    private TechTrendPayloads.InvestmentRecommendation convertAnalysisToInvestmentRecommendation(TechTrendAnalysis analysis) {
        TechTrendPayloads.InvestmentRecommendation recommendation = new TechTrendPayloads.InvestmentRecommendation();
        recommendation.categoryCode = analysis.getTechCategory().getCategoryCode();
        recommendation.categoryName = analysis.getTechCategory().getCategoryName();
        recommendation.lifecycleStage = (analysis.getLifecycleStage() == null ? null : analysis.getLifecycleStage().toString());
        recommendation.growthRate = analysis.getGrowthRate();
        recommendation.investmentScore = calculateInvestmentScore(analysis);
        recommendation.recommendation = analysis.getInvestmentRecommendation();
        
        return recommendation;
    }
}
