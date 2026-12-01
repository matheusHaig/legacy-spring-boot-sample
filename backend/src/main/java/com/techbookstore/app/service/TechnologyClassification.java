package com.techbookstore.app.service;

final class TechnologyClassification {
    private TechnologyClassification() {
    }

    static String analyticsCategory(String title) {
        String programmingCategory = programmingCategory(title.toLowerCase());
        return programmingCategory == null ? "OTHER" : programmingCategory;
    }

    static String orderingCategory(String title) {
        String normalized = title.toLowerCase();
        String programmingCategory = programmingCategory(normalized);
        if (programmingCategory != null) {
            return programmingCategory;
        }
        if (isAiTitle(normalized)) {
            return "AI_ML";
        }
        if (normalized.contains("database")) {
            return "DATABASE";
        }
        if (normalized.contains("cloud")) {
            return "CLOUD";
        }
        return "GENERAL";
    }

    private static String programmingCategory(String title) {
        // Preserve the legacy precedence: "java" also matches "javascript".
        if (title.contains("java")) {
            return "JAVA";
        }
        if (title.contains("python")) {
            return "PYTHON";
        }
        return null;
    }

    static String analyticsCategoryName(String categoryCode) {
        return switch (categoryCode) {
            case "JAVA" -> "Java Programming";
            case "PYTHON" -> "Python Programming";
            case "JAVASCRIPT" -> "JavaScript Programming";
            default -> "Unknown Category";
        };
    }

    static Trend obsolescenceTrend(String title) {
        String normalized = title.toLowerCase();
        if (isAiTitle(normalized)
                || containsAny(normalized, "python", "cloud", "docker", "kubernetes")) {
            return Trend.HIGH_DEMAND;
        }
        if (containsAny(normalized, "java", "react", "spring", "database")) {
            return Trend.STABLE;
        }
        if (containsAny(normalized, "flash", "silverlight", "jquery", "php 5", "legacy")) {
            return Trend.DECLINING;
        }
        return Trend.UNKNOWN;
    }

    private static boolean isAiTitle(String title) {
        return containsAny(title, "ai", "machine learning");
    }

    private static boolean containsAny(String title, String... keywords) {
        for (String keyword : keywords) {
            if (title.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    enum Trend {
        HIGH_DEMAND, STABLE, DECLINING, UNKNOWN
    }
}
