package com.advocate.office.config;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@Profile("gcp")
public class WebRoutes {
    static final String[] PUBLIC_PATHS = {
        "/", "/index.html", "/favicon.ico", "/assets/**", "/_expo/**",
        "/login", "/calendar", "/cases", "/diary/**", "/more", "/clients",
        "/tasks", "/admin/**", "/case/**", "/client/**", "/day/**", "/hearing/**", "/summary/**"
    };

    @GetMapping({"/", "/login", "/calendar", "/cases", "/diary/**", "/more", "/clients",
            "/tasks", "/admin/**", "/case/**", "/client/**", "/day/**", "/hearing/**", "/summary/**"})
    public String index() {
        return "forward:/index.html";
    }
}
