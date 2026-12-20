package com.advocate.office.domain.dashboard;

import com.advocate.office.common.AuthContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final AuthContext authContext;

    public DashboardController(DashboardService dashboardService, AuthContext authContext) {
        this.dashboardService = dashboardService;
        this.authContext = authContext;
    }

    @GetMapping
    public DashboardService.Dashboard dashboard() {
        return dashboardService.dashboard(authContext.currentUser().officeId());
    }
}
