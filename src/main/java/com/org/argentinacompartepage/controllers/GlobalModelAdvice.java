package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.models.services.NewsService;
import com.org.argentinacompartepage.models.services.TestimonyService;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Adds the featured testimonies and news that the landing page sections need.
 *
 * Only the controllers that can render index.html get these attributes. Applying the advice to
 * every controller ran two database queries on each admin request and on every error page, so a
 * database outage would also have broken the page that is supposed to explain the error.
 */
@ControllerAdvice(assignableTypes = {IndexController.class, ContactController.class})
public class GlobalModelAdvice {

    private final TestimonyService testimonyService;
    private final NewsService newsService;

    public GlobalModelAdvice(TestimonyService testimonyService, NewsService newsService) {
        this.testimonyService = testimonyService;
        this.newsService = newsService;
    }

    @ModelAttribute
    public void addGlobalAttributes(Model model) {
        model.addAttribute("testimonios", testimonyService.listFeaturedActive());
        model.addAttribute("noticias", newsService.listFeaturedPublished());
    }
}
