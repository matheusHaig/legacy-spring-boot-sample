package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.AggregationCache;
import com.techbookstore.app.repository.AggregationCacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReportTemplateService {

    private static final Logger logger = LoggerFactory.getLogger(ReportTemplateService.class);

    private final AggregationCacheRepository cacheRepository;

    public ReportTemplateService(AggregationCacheRepository cacheRepository) {
        this.cacheRepository = cacheRepository;
    }

    /**
     * Get available report templates
     * 利用可能なレポートテンプレート取得
     */
    public List<ReportTemplateDto> getAvailableTemplates() {
        logger.info("Getting available report templates");

        List<ReportTemplateDto> templates = new ArrayList<>();

        // Sales Analysis Templates
        templates.add(new ReportTemplateDto(
            "SALES_BY_TECH_CATEGORY",
            "技術カテゴリ別売上分析",
            "技術カテゴリごとの売上実績と成長率を分析",
            Arrays.asList("startDate", "endDate", "techCategories"),
            Arrays.asList("CHART", "TABLE", "SUMMARY")
        ));

        templates.add(new ReportTemplateDto(
            "TECH_LEVEL_PERFORMANCE",
            "技術レベル別パフォーマンス",
            "初級・中級・上級書籍の売上パフォーマンス比較",
            Arrays.asList("startDate", "endDate", "techLevel"),
            Arrays.asList("CHART", "TABLE")
        ));

        templates.add(new ReportTemplateDto(
            "SEASONAL_SALES_ANALYSIS",
            "季節性売上分析",
            "学習期間・技術イベント連動の季節性分析",
            Arrays.asList("year", "seasonType"),
            Arrays.asList("CHART", "HEATMAP")
        ));

        // Customer Analysis Templates
        templates.add(new ReportTemplateDto(
            "CUSTOMER_TECH_JOURNEY",
            "顧客技術学習ジャーニー",
            "顧客の技術スキル習得順序と進化分析",
            Arrays.asList("customerId", "startDate", "endDate"),
            Arrays.asList("FLOWCHART", "TABLE")
        ));

        templates.add(new ReportTemplateDto(
            "CUSTOMER_SEGMENT_ANALYSIS",
            "顧客セグメント分析",
            "技術レベル別顧客セグメントの詳細分析",
            Arrays.asList("segmentType", "startDate", "endDate"),
            Arrays.asList("CHART", "TABLE", "SUMMARY")
        ));

        // Inventory Templates
        templates.add(new ReportTemplateDto(
            "INVENTORY_OPTIMIZATION",
            "在庫最適化レポート",
            "技術陳腐化リスクを考慮した在庫最適化提案",
            Arrays.asList("categoryCode", "riskLevel"),
            Arrays.asList("TABLE", "ALERT", "RECOMMENDATION")
        ));

        templates.add(new ReportTemplateDto(
            "DEAD_STOCK_ANALYSIS",
            "デッドストック分析",
            "60日・90日売上なし書籍の詳細分析",
            Arrays.asList("daysThreshold", "categoryCode"),
            Arrays.asList("TABLE", "CHART")
        ));

        // Tech Trend Templates
        templates.add(new ReportTemplateDto(
            "TECH_TREND_FORECAST",
            "技術トレンド予測",
            "新興技術の成長予測と書籍需要予測",
            Arrays.asList("forecastPeriod", "techCategories"),
            Arrays.asList("CHART", "FORECAST", "SUMMARY")
        ));

        templates.add(new ReportTemplateDto(
            "TECH_LIFECYCLE_ANALYSIS",
            "技術ライフサイクル分析",
            "技術の新興→成長→成熟→衰退サイクル分析",
            Arrays.asList("techCategory", "analysisDepth"),
            Arrays.asList("LIFECYCLE", "CHART")
        ));

        return templates;
    }

    /**
     * Save a report template for reuse
     * 再利用のためのレポートテンプレート保存
     */
    public ReportTemplateDto saveReportTemplate(ReportTemplateDto template) {
        logger.info("Saving report template: {}", template.getTemplateName());

        template.setTemplateId(UUID.randomUUID().toString());
        template.setCreatedDate(LocalDate.now());

        // In production, save to database
        // For now, cache it
        String cacheKey = "template_" + template.getTemplateId();
        AggregationCache cache = new AggregationCache(
            cacheKey,
            "report_template",
            LocalDate.now(),
            template.toString(), // In production, use JSON serialization
            LocalDateTime.now().plusMonths(12)
        );

        cacheRepository.save(cache);

        logger.info("Report template saved: {}", template.getTemplateId());
        return template;
    }
}
