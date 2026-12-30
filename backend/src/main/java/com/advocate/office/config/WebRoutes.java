package com.advocate.office.config;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@Profile("gcp")
public class WebRoutes {
    static final String[] PUBLIC_PATHS = {
        "/", "/index.html", "/favicon.ico", "/assets/**", "/_expo/**",
        "/login", "/register", "/accept-invite", "/forgot-password", "/select-office",
        "/overview", "/overview/**", "/calendar", "/cases", "/diary/**", "/more", "/clients",
        "/tasks", "/admin/**", "/case/**", "/client/**", "/day/**", "/hearing/**", "/summary/**"
    };

    @GetMapping({"/", "/login", "/register", "/accept-invite", "/forgot-password", "/select-office",
            "/calendar", "/cases", "/diary/**", "/more", "/clients",
            "/tasks", "/admin/**", "/case/**", "/client/**", "/day/**", "/hearing/**", "/summary/**"})
    public String index() {
        return "forward:/index.html";
    }

    @GetMapping({"/overview", "/overview/"})
    public String overview() {
        return "forward:/overview/index.html";
    }
}
