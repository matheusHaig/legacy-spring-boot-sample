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
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

/**
 * Service for comprehensive tech trend analysis
 * 包括的技術トレンド分析サービス
 */
@Service
@Transactional(readOnly = true)
public class TechTrendAnalysisService {

    private static final Logger logger = LoggerFactory.getLogger(TechTrendAnalysisService.class);
    private static final int QUERY_BATCH_SIZE = 500;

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
        List<TechTrendAnalysis> latestAnalysis = trendAnalysisRepository.findLatestAnalysisForAllCategories();
        TechTrendPayloads.TechTrendReport report = new TechTrendPayloads.TechTrendReport();
        
        // Overall market analysis
        report.marketOverview = generateMarketOverview(latestAnalysis);
        
        // Category analysis
        report.categoryAnalysis = generateAllCategoryAnalysis(latestAnalysis);
        
        // Emerging technologies
        report.emergingTechnologies = findEmergingTechnologies();
        
        // Technology correlations
        report.technologyCorrelations = generateTechnologyCorrelations();
        
        // Investment recommendations
        report.investmentRecommendations = generateInvestmentRecommendations(latestAnalysis);
        
        report.reportDate = LocalDate.now();
        
        return report;
    }

    /**
     * Analyze specific tech category trends
     * 特定技術カテゴリトレンド分析
     */
    public TechCategoryAnalysisDto analyzeTechCategoryTrends(String categoryCode) {
        logger.info("Analyzing tech trends for category: {}", categoryCode);

        TechCategory category = techCategoryRepository.findByCategoryCode(categoryCode)
            .orElseThrow(() -> new TechCategoryNotFoundException(categoryCode));
        List<TechCategory> children = techCategoryRepository.findByParentIdIn(List.of(category.getId()));
        List<String> codes = new ArrayList<>(children.size() + 1);
        codes.add(category.getCategoryCode());
        children.stream().map(TechCategory::getCategoryCode).forEach(codes::add);
        codes.removeIf(Objects::isNull);
        List<TechTrendAnalysis> latest = new ArrayList<>();
        for (int start = 0; start < codes.size(); start += QUERY_BATCH_SIZE) {
            latest.addAll(trendAnalysisRepository.findLatestAnalysisByCategoryCodeIn(
                codes.subList(start, Math.min(start + QUERY_BATCH_SIZE, codes.size()))));
        }
        Map<String, List<TechRelationship>> competitorsByCode = loadCompetitiveRelationships(List.of(category));
        return buildCategoryAnalysis(category, categoryCode, children, latestPerCategory(latest),
            competitorsByCode.getOrDefault(category.getCategoryCode(), List.of()));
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
        return generateInvestmentRecommendations(trendAnalysisRepository.findLatestAnalysisForAllCategories());
    }

    private List<TechTrendPayloads.InvestmentRecommendation> generateInvestmentRecommendations(
        List<TechTrendAnalysis> latestAnalysis) {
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

    private TechTrendPayloads.MarketOverview generateMarketOverview(List<TechTrendAnalysis> latestAnalysis) {
        TechTrendPayloads.MarketOverview overview = new TechTrendPayloads.MarketOverview();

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

    private List<TechCategoryAnalysisDto> generateAllCategoryAnalysis(List<TechTrendAnalysis> latestAnalysis) {
        List<TechCategory> roots = techCategoryRepository.findTopLevelCategories();
        if (roots.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> rootIds = roots.stream().map(TechCategory::getId).toList();
        Map<Long, List<TechCategory>> childrenByParent = new HashMap<>();
        for (int start = 0; start < rootIds.size(); start += QUERY_BATCH_SIZE) {
            List<Long> batch = rootIds.subList(start, Math.min(start + QUERY_BATCH_SIZE, rootIds.size()));
            for (TechCategory child : techCategoryRepository.findByParentIdIn(batch)) {
                childrenByParent.computeIfAbsent(child.getParent().getId(), id -> new ArrayList<>()).add(child);
            }
        }
        Map<String, TechTrendAnalysis> latestByCode = latestPerCategory(latestAnalysis);
        Map<String, List<TechRelationship>> competitorsByCode = loadCompetitiveRelationships(roots);
        return roots.stream()
            .map(category -> buildCategoryAnalysis(category, category.getCategoryCode(),
                childrenByParent.getOrDefault(category.getId(), List.of()), latestByCode,
                competitorsByCode.getOrDefault(category.getCategoryCode(), List.of())))
            .collect(Collectors.toList());
    }

    private Map<String, TechTrendAnalysis> latestPerCategory(List<TechTrendAnalysis> latestAnalysis) {
        // tech_trend_schema.sql allows multiple rows per category and date.
        // Category details use the lowest ID among the latest rows. Aggregates keep all latest rows.
        return latestAnalysis.stream()
            .filter(analysis -> analysis.getTechCategory().getCategoryCode() != null)
            .collect(Collectors.toMap(analysis -> analysis.getTechCategory().getCategoryCode(), analysis -> analysis,
                BinaryOperator.minBy(Comparator.comparing(TechTrendAnalysis::getId))));
    }

    private Map<String, List<TechRelationship>> loadCompetitiveRelationships(List<TechCategory> categories) {
        List<String> codes = categories.stream().map(TechCategory::getCategoryCode).filter(Objects::nonNull).toList();
        Map<String, List<TechRelationship>> byCode = new HashMap<>();
        for (int start = 0; start < codes.size(); start += QUERY_BATCH_SIZE) {
            Set<String> batch = new HashSet<>(codes.subList(start, Math.min(start + QUERY_BATCH_SIZE, codes.size())));
            for (TechRelationship relationship : relationshipRepository.findRelationshipsByTypeAndCategoryCodeIn(
                    TechRelationship.RelationshipType.COMPETITIVE, batch)) {
                String primary = relationship.getPrimaryTech().getCategoryCode();
                String related = relationship.getRelatedTech().getCategoryCode();
                if (batch.contains(primary)) {
                    byCode.computeIfAbsent(primary, code -> new ArrayList<>()).add(relationship);
                }
                if (!Objects.equals(primary, related) && batch.contains(related)) {
                    byCode.computeIfAbsent(related, code -> new ArrayList<>()).add(relationship);
                }
            }
        }
        return byCode;
    }

    private TechCategoryAnalysisDto buildCategoryAnalysis(TechCategory category, String categoryCode,
            List<TechCategory> children, Map<String, TechTrendAnalysis> latestByCode,
            List<TechRelationship> competitors) {
        TechTrendAnalysis latest = latestByCode.get(category.getCategoryCode());
        TechCategoryAnalysisDto analysis = new TechCategoryAnalysisDto(LocalDate.now(), categoryCode, category.getCategoryName());
        analysis.setMetrics(generateTechCategoryMetrics(latest));
        analysis.setTrend(generateTechCategoryTrend(latest));
        analysis.setCompetitiveTechnologies(generateCompetitiveTechAnalysis(category, competitors));
        analysis.setSubCategories(generateSubCategoryAnalysis(children, latestByCode));
        analysis.setLifecycle(generateTechLifecycleAnalysis(latest));
        return analysis;
    }

    private TechCategoryAnalysisDto.TechCategoryMetrics generateTechCategoryMetrics(TechTrendAnalysis latest) {
        if (latest == null) {
            // Return default metrics if no analysis exists
            return new TechCategoryAnalysisDto.TechCategoryMetrics(0, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        
        TechCategoryAnalysisDto.TechCategoryMetrics metrics = new TechCategoryAnalysisDto.TechCategoryMetrics();
        metrics.setTotalRevenue(latest.getTotalRevenue() != null ? latest.getTotalRevenue() : BigDecimal.ZERO);
        metrics.setMarketShare(latest.getMarketShare() != null ? latest.getMarketShare() : BigDecimal.ZERO);
        metrics.setTotalBooks(latest.getTotalUnitsSold() != null ? latest.getTotalUnitsSold() : 0);
        
        return metrics;
    }

    private TechCategoryAnalysisDto.TechCategoryTrend generateTechCategoryTrend(TechTrendAnalysis latest) {
        if (latest == null) {
            return new TechCategoryAnalysisDto.TechCategoryTrend("STABLE", BigDecimal.ZERO, "LOW");
        }
        
        String trendDirection = latest.getTrendDirection() != null ? latest.getTrendDirection().name() : "STABLE";
        BigDecimal growthRate = latest.getGrowthRate() != null ? latest.getGrowthRate() : BigDecimal.ZERO;
        
        return new TechCategoryAnalysisDto.TechCategoryTrend(trendDirection, growthRate, "MEDIUM");
    }

    private List<TechCategoryAnalysisDto.CompetitiveTech> generateCompetitiveTechAnalysis(
        TechCategory category, List<TechRelationship> relationships) {
        return relationships.stream()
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

    private List<TechCategoryAnalysisDto.SubCategoryAnalysis> generateSubCategoryAnalysis(
        List<TechCategory> subCategories, Map<String, TechTrendAnalysis> latestByCode) {
        return subCategories.stream()
            .map(subCat -> {
                TechCategoryAnalysisDto.SubCategoryAnalysis analysis = new TechCategoryAnalysisDto.SubCategoryAnalysis();
                analysis.setSubCategoryCode(subCat.getCategoryCode());
                analysis.setSubCategoryName(subCat.getCategoryName());
                
                // Get revenue and market share for subcategory
                TechTrendAnalysis latest = latestByCode.get(subCat.getCategoryCode());
                if (latest != null) {
                    analysis.setRevenue(latest.getTotalRevenue());
                    analysis.setMarketShare(latest.getMarketShare());
                }
                
                return analysis;
            })
            .collect(Collectors.toList());
    }

    private TechCategoryAnalysisDto.TechLifecycleAnalysis generateTechLifecycleAnalysis(TechTrendAnalysis latest) {
        if (latest == null) {
            return new TechCategoryAnalysisDto.TechLifecycleAnalysis("MATURITY", 18, "STABLE");
        }
        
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
