package com.techbookstore.app.controller;

import com.techbookstore.app.service.MessageService;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * REST API for internationalization support.
 */
@RestController
@RequestMapping("/api/v1/i18n")
public class I18nController {
    
    private final MessageService messageService;
    private final LocaleResolver localeResolver;
    
    public I18nController(MessageService messageService, LocaleResolver localeResolver) {
        this.localeResolver = localeResolver;
        this.messageService = messageService;
    }
    
    /**
     * Get messages for current locale.
     */
    @GetMapping("/messages")
    public Map<String, String> getMessages(HttpServletRequest request) {
        Locale locale = localeResolver.resolveLocale(request);
        
        Map<String, String> messages = new HashMap<>();
        
        // Common labels
        messages.put("app.title", messageService.getMessage("app.title", locale));
        messages.put("app.welcome", messageService.getMessage("app.welcome", locale));
        messages.put("app.language", messageService.getMessage("app.language", locale));
        
        // Menu items
        messages.put("menu.dashboard", messageService.getMessage("menu.dashboard", locale));
        messages.put("menu.books", messageService.getMessage("menu.books", locale));
        messages.put("menu.orders", messageService.getMessage("menu.orders", locale));
        messages.put("menu.customers", messageService.getMessage("menu.customers", locale));
        messages.put("menu.reports", messageService.getMessage("menu.reports", locale));
        
        // Inventory management
        messages.put("inventory.title", messageService.getMessage("inventory.title", locale));
        messages.put("inventory.book.title", messageService.getMessage("inventory.book.title", locale));
        messages.put("inventory.available.stock", messageService.getMessage("inventory.available.stock", locale));
        messages.put("inventory.status", messageService.getMessage("inventory.status", locale));
        messages.put("inventory.location", messageService.getMessage("inventory.location", locale));
        messages.put("inventory.actions", messageService.getMessage("inventory.actions", locale));
        messages.put("inventory.receive", messageService.getMessage("inventory.receive", locale));
        messages.put("inventory.sell", messageService.getMessage("inventory.sell", locale));
        messages.put("inventory.status.outofstock", messageService.getMessage("inventory.status.outofstock", locale));
        messages.put("inventory.status.lowstock", messageService.getMessage("inventory.status.lowstock", locale));
        messages.put("inventory.status.instock", messageService.getMessage("inventory.status.instock", locale));
        messages.put("inventory.location.store", messageService.getMessage("inventory.location.store", locale));
        messages.put("inventory.location.warehouse", messageService.getMessage("inventory.location.warehouse", locale));
        
        // Customer management
        messages.put("customer.basic.info", messageService.getMessage("customer.basic.info", locale));
        messages.put("customer.email", messageService.getMessage("customer.email", locale));
        messages.put("customer.phone", messageService.getMessage("customer.phone", locale));
        messages.put("customer.birthdate", messageService.getMessage("customer.birthdate", locale));
        messages.put("customer.gender", messageService.getMessage("customer.gender", locale));
        messages.put("customer.gender.male", messageService.getMessage("customer.gender.male", locale));
        messages.put("customer.gender.female", messageService.getMessage("customer.gender.female", locale));
        messages.put("customer.gender.other", messageService.getMessage("customer.gender.other", locale));
        messages.put("customer.occupation.info", messageService.getMessage("customer.occupation.info", locale));
        messages.put("customer.occupation", messageService.getMessage("customer.occupation", locale));
        messages.put("customer.company", messageService.getMessage("customer.company", locale));
        messages.put("customer.department", messageService.getMessage("customer.department", locale));
        
        // Book management
        messages.put("book.title", messageService.getMessage("book.title", locale));
        messages.put("book.title.english", messageService.getMessage("book.title.english", locale));
        messages.put("book.publication.date", messageService.getMessage("book.publication.date", locale));
        messages.put("book.edition", messageService.getMessage("book.edition", locale));
        messages.put("book.list.price", messageService.getMessage("book.list.price", locale));
        messages.put("book.selling.price", messageService.getMessage("book.selling.price", locale));
        messages.put("book.version.info", messageService.getMessage("book.version.info", locale));
        messages.put("book.sample.code.url", messageService.getMessage("book.sample.code.url", locale));
        messages.put("book.detail.dialog.title", messageService.getMessage("book.detail.dialog.title", locale));
        messages.put("book.level.beginner", messageService.getMessage("book.level.beginner", locale));
        messages.put("book.level.intermediate", messageService.getMessage("book.level.intermediate", locale));
        messages.put("book.level.advanced", messageService.getMessage("book.level.advanced", locale));
        
        // Receive stock dialog
        messages.put("receive.dialog.title", messageService.getMessage("receive.dialog.title", locale));
        messages.put("receive.quantity", messageService.getMessage("receive.quantity", locale));
        messages.put("receive.location", messageService.getMessage("receive.location", locale));
        messages.put("receive.reason", messageService.getMessage("receive.reason", locale));
        messages.put("receive.delivery.note", messageService.getMessage("receive.delivery.note", locale));
        messages.put("receive.operation.success", messageService.getMessage("receive.operation.success", locale));
        
        // Forms
        messages.put("form.submit", messageService.getMessage("form.submit", locale));
        messages.put("form.cancel", messageService.getMessage("form.cancel", locale));
        messages.put("form.save", messageService.getMessage("form.save", locale));
        
        // Error messages
        messages.put("error.data.load.failed", messageService.getMessage("error.data.load.failed", locale));
        messages.put("error.server.connection", messageService.getMessage("error.server.connection", locale));
        messages.put("error.details", messageService.getMessage("error.details", locale));
        
        // Common actions
        messages.put("action.retry", messageService.getMessage("action.retry", locale));
        messages.put("actions", messageService.getMessage("actions", locale));
        
        // UI Labels
        messages.put("ui.close", messageService.getMessage("ui.close", locale));
        messages.put("ui.edit", messageService.getMessage("ui.edit", locale));
        messages.put("ui.detail", messageService.getMessage("ui.detail", locale));
        messages.put("ui.search", messageService.getMessage("ui.search", locale));
        messages.put("ui.search.keyword", messageService.getMessage("ui.search.keyword", locale));
        messages.put("ui.search.placeholder", messageService.getMessage("ui.search.placeholder", locale));
        messages.put("ui.page.title.books", messageService.getMessage("ui.page.title.books", locale));
        messages.put("ui.tab.basic.info", messageService.getMessage("ui.tab.basic.info", locale));
        messages.put("ui.tab.related.info", messageService.getMessage("ui.tab.related.info", locale));
        messages.put("ui.tab.inventory.info", messageService.getMessage("ui.tab.inventory.info", locale));
        messages.put("ui.field.title", messageService.getMessage("ui.field.title", locale));
        messages.put("ui.field.isbn13", messageService.getMessage("ui.field.isbn13", locale));
        messages.put("ui.field.publisher", messageService.getMessage("ui.field.publisher", locale));
        messages.put("ui.field.publication.date", messageService.getMessage("ui.field.publication.date", locale));
        messages.put("ui.field.edition", messageService.getMessage("ui.field.edition", locale));
        messages.put("ui.field.pages", messageService.getMessage("ui.field.pages", locale));
        messages.put("ui.field.level", messageService.getMessage("ui.field.level", locale));
        messages.put("ui.field.list.price", messageService.getMessage("ui.field.list.price", locale));
        messages.put("ui.field.selling.price", messageService.getMessage("ui.field.selling.price", locale));
        messages.put("ui.table.header.id", messageService.getMessage("ui.table.header.id", locale));
        messages.put("ui.table.header.title", messageService.getMessage("ui.table.header.title", locale));
        messages.put("ui.table.header.publisher", messageService.getMessage("ui.table.header.publisher", locale));
        messages.put("ui.table.header.publication.date", messageService.getMessage("ui.table.header.publication.date", locale));
        messages.put("ui.table.header.list.price", messageService.getMessage("ui.table.header.list.price", locale));
        messages.put("ui.table.header.level", messageService.getMessage("ui.table.header.level", locale));
        messages.put("ui.reload", messageService.getMessage("ui.reload", locale));
        
        // Reports
        messages.put("report.customers.under.development", messageService.getMessage("report.customers.under.development", locale));
        
        // Version Info and Description
        messages.put("book.version.info.label", messageService.getMessage("book.version.info.label", locale));
        messages.put("book.sample.code.url.label", messageService.getMessage("book.sample.code.url.label", locale));
        messages.put("book.description.label", messageService.getMessage("book.description.label", locale));
        
        // Future Development Messages
        messages.put("future.author.info", messageService.getMessage("future.author.info", locale));
        messages.put("future.author.info.description", messageService.getMessage("future.author.info.description", locale));
        messages.put("future.author.info.future", messageService.getMessage("future.author.info.future", locale));
        messages.put("future.author.profile", messageService.getMessage("future.author.profile", locale));
        messages.put("future.author.other.books", messageService.getMessage("future.author.other.books", locale));
        messages.put("future.author.experience", messageService.getMessage("future.author.experience", locale));
        
        messages.put("future.tech.category", messageService.getMessage("future.tech.category", locale));
        messages.put("future.tech.category.description", messageService.getMessage("future.tech.category.description", locale));
        messages.put("future.tech.category.future", messageService.getMessage("future.tech.category.future", locale));
        messages.put("future.tech.category.fields", messageService.getMessage("future.tech.category.fields", locale));
        messages.put("future.tech.category.keywords", messageService.getMessage("future.tech.category.keywords", locale));
        messages.put("future.tech.category.related", messageService.getMessage("future.tech.category.related", locale));
        
        messages.put("future.inventory.status", messageService.getMessage("future.inventory.status", locale));
        messages.put("future.inventory.status.description", messageService.getMessage("future.inventory.status.description", locale));
        messages.put("future.inventory.status.future", messageService.getMessage("future.inventory.status.future", locale));
        messages.put("future.inventory.store.stock", messageService.getMessage("future.inventory.store.stock", locale));
        messages.put("future.inventory.warehouse.stock", messageService.getMessage("future.inventory.warehouse.stock", locale));
        messages.put("future.inventory.total.stock", messageService.getMessage("future.inventory.total.stock", locale));
        messages.put("future.inventory.reserved.orders", messageService.getMessage("future.inventory.reserved.orders", locale));
        messages.put("future.inventory.planned.orders", messageService.getMessage("future.inventory.planned.orders", locale));
        messages.put("future.inventory.alerts", messageService.getMessage("future.inventory.alerts", locale));
        
        messages.put("future.sales.performance", messageService.getMessage("future.sales.performance", locale));
        messages.put("future.sales.performance.description", messageService.getMessage("future.sales.performance.description", locale));
        messages.put("future.sales.performance.future", messageService.getMessage("future.sales.performance.future", locale));
        messages.put("future.sales.monthly.quantity", messageService.getMessage("future.sales.monthly.quantity", locale));
        messages.put("future.sales.trend.graph", messageService.getMessage("future.sales.trend.graph", locale));
        messages.put("future.sales.popularity.ranking", messageService.getMessage("future.sales.popularity.ranking", locale));
        
        // UI Field Suffixes
        messages.put("ui.field.suffix.pages", messageService.getMessage("ui.field.suffix.pages", locale));
        
        // Reports Page Messages
        messages.put("report.title", messageService.getMessage("report.title", locale));
        messages.put("report.description", messageService.getMessage("report.description", locale));
        messages.put("report.show.button", messageService.getMessage("report.show.button", locale));
        messages.put("report.usage.title", messageService.getMessage("report.usage.title", locale));
        messages.put("report.usage.update", messageService.getMessage("report.usage.update", locale));
        messages.put("report.usage.processing", messageService.getMessage("report.usage.processing", locale));
        messages.put("report.usage.export", messageService.getMessage("report.usage.export", locale));
        
        // Report Types
        messages.put("report.sales.title", messageService.getMessage("report.sales.title", locale));
        messages.put("report.sales.description", messageService.getMessage("report.sales.description", locale));
        messages.put("report.sales.analysis.title", messageService.getMessage("report.sales.analysis.title", locale));
        messages.put("report.sales.analysis.description", messageService.getMessage("report.sales.analysis.description", locale));
        messages.put("report.inventory.title", messageService.getMessage("report.inventory.title", locale));
        messages.put("report.inventory.description", messageService.getMessage("report.inventory.description", locale));
        messages.put("report.inventory.analysis.title", messageService.getMessage("report.inventory.analysis.title", locale));
        messages.put("report.inventory.analysis.description", messageService.getMessage("report.inventory.analysis.description", locale));
        messages.put("report.customers.title", messageService.getMessage("report.customers.title", locale));
        messages.put("report.customers.description", messageService.getMessage("report.customers.description", locale));
        messages.put("report.tech.trends.title", messageService.getMessage("report.tech.trends.title", locale));
        messages.put("report.tech.trends.description", messageService.getMessage("report.tech.trends.description", locale));
        messages.put("report.dashboard.title", messageService.getMessage("report.dashboard.title", locale));
        messages.put("report.dashboard.description", messageService.getMessage("report.dashboard.description", locale));
        
        // Breadcrumbs
        messages.put("breadcrumb.dashboard", messageService.getMessage("breadcrumb.dashboard", locale));
        messages.put("breadcrumb.reports", messageService.getMessage("breadcrumb.reports", locale));
        
        // Dashboard
        messages.put("dashboard.title", messageService.getMessage("dashboard.title", locale));
        messages.put("dashboard.total.books", messageService.getMessage("dashboard.total.books", locale));
        messages.put("dashboard.low.stock", messageService.getMessage("dashboard.low.stock", locale));
        messages.put("dashboard.out.of.stock", messageService.getMessage("dashboard.out.of.stock", locale));
        messages.put("dashboard.recent.books", messageService.getMessage("dashboard.recent.books", locale));
        messages.put("dashboard.no.recent.books", messageService.getMessage("dashboard.no.recent.books", locale));
        messages.put("dashboard.inventory.alerts", messageService.getMessage("dashboard.inventory.alerts", locale));
        messages.put("dashboard.no.alerts", messageService.getMessage("dashboard.no.alerts", locale));
        messages.put("dashboard.no.alerts.description", messageService.getMessage("dashboard.no.alerts.description", locale));
        messages.put("dashboard.error.occurred", messageService.getMessage("dashboard.error.occurred", locale));
        
        // Order Management
        messages.put("order.management", messageService.getMessage("order.management", locale));
        messages.put("order.status.pending", messageService.getMessage("order.status.pending", locale));
        messages.put("order.status.confirmed", messageService.getMessage("order.status.confirmed", locale));
        messages.put("order.status.picking", messageService.getMessage("order.status.picking", locale));
        messages.put("order.status.shipped", messageService.getMessage("order.status.shipped", locale));
        messages.put("order.status.delivered", messageService.getMessage("order.status.delivered", locale));
        messages.put("order.status.cancelled", messageService.getMessage("order.status.cancelled", locale));
        messages.put("order.type.walk.in", messageService.getMessage("order.type.walk.in", locale));
        messages.put("order.type.online", messageService.getMessage("order.type.online", locale));
        messages.put("order.type.phone", messageService.getMessage("order.type.phone", locale));
        messages.put("order.action.confirm", messageService.getMessage("order.action.confirm", locale));
        messages.put("order.action.pick", messageService.getMessage("order.action.pick", locale));
        messages.put("order.action.ship", messageService.getMessage("order.action.ship", locale));
        messages.put("order.action.deliver", messageService.getMessage("order.action.deliver", locale));
        messages.put("order.details", messageService.getMessage("order.details", locale));
        
        // Inventory Rotation Matrix
        messages.put("inventory.rotation.matrix", messageService.getMessage("inventory.rotation.matrix", locale));
        messages.put("inventory.rotation.matrix.analysis", messageService.getMessage("inventory.rotation.matrix.analysis", locale));
        
        // Additional UI messages
        messages.put("ui.detail", messageService.getMessage("ui.detail", locale));
        messages.put("ui.no.data", messageService.getMessage("ui.no.data", locale));
        
        // Book levels
        messages.put("book.level.beginner", messageService.getMessage("book.level.beginner", locale));
        messages.put("book.level.intermediate", messageService.getMessage("book.level.intermediate", locale));
        messages.put("book.level.advanced", messageService.getMessage("book.level.advanced", locale));
        
        // Inventory Rotation Matrix Quadrants
        messages.put("inventory.rotation.quadrant.star", messageService.getMessage("inventory.rotation.quadrant.star", locale));
        messages.put("inventory.rotation.quadrant.star.description", messageService.getMessage("inventory.rotation.quadrant.star.description", locale));
        messages.put("inventory.rotation.quadrant.question", messageService.getMessage("inventory.rotation.quadrant.question", locale));
        messages.put("inventory.rotation.quadrant.question.description", messageService.getMessage("inventory.rotation.quadrant.question.description", locale));
        messages.put("inventory.rotation.quadrant.cash.cow", messageService.getMessage("inventory.rotation.quadrant.cash.cow", locale));
        messages.put("inventory.rotation.quadrant.cash.cow.description", messageService.getMessage("inventory.rotation.quadrant.cash.cow.description", locale));
        messages.put("inventory.rotation.quadrant.dog", messageService.getMessage("inventory.rotation.quadrant.dog", locale));
        messages.put("inventory.rotation.quadrant.dog.description", messageService.getMessage("inventory.rotation.quadrant.dog.description", locale));
        
        // Inventory Rotation Tooltip
        messages.put("inventory.rotation.tooltip.turnover", messageService.getMessage("inventory.rotation.tooltip.turnover", locale));
        messages.put("inventory.rotation.tooltip.last.sale", messageService.getMessage("inventory.rotation.tooltip.last.sale", locale));
        messages.put("inventory.rotation.tooltip.days.ago", messageService.getMessage("inventory.rotation.tooltip.days.ago", locale));
        messages.put("inventory.rotation.tooltip.stock", messageService.getMessage("inventory.rotation.tooltip.stock", locale));
        messages.put("inventory.rotation.tooltip.books", messageService.getMessage("inventory.rotation.tooltip.books", locale));
        messages.put("inventory.rotation.tooltip.category", messageService.getMessage("inventory.rotation.tooltip.category", locale));
        
        return messages;
    }
}