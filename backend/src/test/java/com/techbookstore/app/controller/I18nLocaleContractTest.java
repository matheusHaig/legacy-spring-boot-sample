package com.techbookstore.app.controller;

import com.techbookstore.app.config.WebMvcConfig;
import com.techbookstore.app.service.MessageService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class I18nLocaleContractTest {
    @Test
    void languageCookieAndChangeParameterFollowConfiguredResolver() throws Exception {
        var config = new WebMvcConfig();
        var resolver = config.localeResolver();
        var messages = new MessageService(config.messageSource());
        var mvc = MockMvcBuilders.standaloneSetup(new I18nController(messages, resolver))
            .setLocaleResolver(resolver).addInterceptors(config.localeChangeInterceptor()).build();

        mvc.perform(get("/api/v1/i18n/messages").cookie(new Cookie("language", "en"))
                .header("Accept-Language", "ja"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$['app.title']").value(messages.getMessage("app.title", java.util.Locale.ENGLISH)));

        mvc.perform(get("/api/v1/i18n/messages").cookie(new Cookie("language", "ja")).param("lang", "en"))
            .andExpect(status().isOk()).andExpect(cookie().value("language", "en"))
            .andExpect(jsonPath("$['app.title']").value(messages.getMessage("app.title", java.util.Locale.ENGLISH)));
    }
}
