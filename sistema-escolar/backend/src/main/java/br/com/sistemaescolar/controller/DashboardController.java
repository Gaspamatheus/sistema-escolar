package br.com.sistemaescolar.controller;

import br.com.sistemaescolar.dto.DashboardDto;
import br.com.sistemaescolar.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public DashboardDto.Admin admin() {
        return dashboardService.admin();
    }

    @GetMapping("/diretora")
    @PreAuthorize("hasRole('DIRETORA')")
    public DashboardDto.Diretora diretora() {
        return dashboardService.diretora();
    }

    @GetMapping("/professor")
    @PreAuthorize("hasRole('PROFESSOR')")
    public DashboardDto.Professor professor() {
        return dashboardService.professor();
    }
}
