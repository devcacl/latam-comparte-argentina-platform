package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.models.services.NewsService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class NewsController {

    private final NewsService newsService;

    public NewsController(NewsService newsService) {
        this.newsService = newsService;
    }

    @GetMapping("/noticias/{id}")
    public String verNoticia(@PathVariable Long id, Model model) {
        model.addAttribute("noticia", newsService.findById(id));
        model.addAttribute("otrasNoticias", newsService.listPublished());
        return "newDetail/noticia-detalle";
    }
}