package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.models.services.NewsService;
import com.org.argentinacompartepage.models.services.TestimonyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAdvice {

    @Autowired
    private TestimonyService testimonyService;

    @Autowired
    private NewsService newsService;

    @ModelAttribute
    public void addGlobalAttributes(Model model) {
        model.addAttribute("testimonios", testimonyService.listFeaturedActive());
        model.addAttribute("noticias", newsService.listFeaturedPublished());
    }
}