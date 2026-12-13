package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.controllers.support.PageLinks;
import com.org.argentinacompartepage.entities.NewsEntity;
import com.org.argentinacompartepage.models.services.NewsService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Public news pages. Only published news whose scheduled date has passed are shown;
 * drafts and future items answer 404 so their existence is not revealed.
 */
@Controller
public class NewsController {

    static final int PAGE_SIZE = 9;
    private static final int RELATED_NEWS = 4;

    private final NewsService newsService;

    public NewsController(NewsService newsService) {
        this.newsService = newsService;
    }

    @GetMapping("/noticias")
    public String listarNoticias(@RequestParam(required = false) String q,
                                 @RequestParam(required = false) String categoria,
                                 @RequestParam(defaultValue = "0") int page,
                                 Model model) {
        Page<NewsEntity> pagina = newsService.searchVisible(q, categoria, page, PAGE_SIZE);

        model.addAttribute("pagina", pagina);
        model.addAttribute("q", q);
        model.addAttribute("categoria", categoria);
        model.addAttribute("categorias", newsService.visibleCategories());

        Map<String, Object> filtros = new LinkedHashMap<>();
        filtros.put("q", q);
        filtros.put("categoria", categoria);
        model.addAttribute("urlPaginas", PageLinks.prefix("/noticias", filtros));
        return "noticias/listado";
    }

    @GetMapping("/noticias/{id}")
    public String verNoticia(@PathVariable Long id, Model model) {
        NewsEntity noticia = newsService.findVisibleById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Noticia no encontrada"));

        model.addAttribute("noticia", noticia);
        model.addAttribute("otrasNoticias", newsService.latestVisible(RELATED_NEWS, id));
        return "newDetail/noticia-detalle";
    }
}
