package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.controllers.support.PageLinks;
import com.org.argentinacompartepage.models.services.TestimonyService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/**
 * Public testimonies page: every active testimony, not only the featured ones on the landing.
 */
@Controller
public class TestimonyController {

    static final int PAGE_SIZE = 9;

    private final TestimonyService testimonyService;

    public TestimonyController(TestimonyService testimonyService) {
        this.testimonyService = testimonyService;
    }

    @GetMapping("/testimonios")
    public String listarTestimonios(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("pagina", testimonyService.listActivePage(page, PAGE_SIZE));
        model.addAttribute("urlPaginas", PageLinks.prefix("/testimonios", Map.of()));
        return "testimonios/listado";
    }
}
