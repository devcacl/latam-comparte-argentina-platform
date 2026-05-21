package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.enums.NewsStatus;
import com.org.argentinacompartepage.models.services.NewsService;
import com.org.argentinacompartepage.models.services.TestimonyService;
import com.org.argentinacompartepage.models.services.ContactRequestService;
import com.org.argentinacompartepage.entities.NewsEntity;
import com.org.argentinacompartepage.entities.TestimonyEntity;
import com.org.argentinacompartepage.entities.ContactRequestEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    private final NewsService newsService;
    private final TestimonyService testimonyService;
    private final ContactRequestService contactRequestService;

    public AdminDashboardController(NewsService newsService, TestimonyService testimonyService, ContactRequestService contactRequestService) {
        this.newsService = newsService;
        this.testimonyService = testimonyService;
        this.contactRequestService = contactRequestService;
    }

    @GetMapping
    public String dashboard(Model model) {
        List<NewsEntity> allNews = newsService.ListAll();
        List<TestimonyEntity> allTestimonies = testimonyService.ListAll();
        List<ContactRequestEntity> allContacts = contactRequestService.ListAll();

        long totalNews = allNews.size();
        long totalTestimonies = allTestimonies.size();
        long totalContacts = allContacts.size();

        long activeNews = allNews.stream()
                .filter(n -> n.getEstado() == NewsStatus.PUBLICADO)
                .count();
        long activeTestimonies = allTestimonies.stream()
                .filter(t -> Boolean.TRUE.equals(t.getActivo()))
                .count();

        long featuredTestimonies = testimonyService.listFeaturedActive().size();

        // Últimos 6 meses (etiquetas y conteos reales)
        YearMonth now = YearMonth.now();
        List<String> months = new ArrayList<>();
        List<Long> newsCounts = new ArrayList<>();
        List<Long> testimonyCounts = new ArrayList<>();
        Locale spanish = new Locale("es", "ES");
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = now.minusMonths(i);
            months.add(ym.getMonth().getDisplayName(TextStyle.SHORT, spanish));
            long nCount = allNews.stream()
                    .filter(n -> n.getCreatedAt() != null && YearMonth.from(n.getCreatedAt()).equals(ym))
                    .count();
            long tCount = allTestimonies.stream()
                    .filter(t -> t.getFechaCreacion() != null && YearMonth.from(t.getFechaCreacion()).equals(ym))
                    .count();
            newsCounts.add(nCount);
            testimonyCounts.add(tCount);
        }

        model.addAttribute("activeMenu", "dashboard");
        model.addAttribute("totalNews", totalNews);
        model.addAttribute("totalTestimonies", totalTestimonies);
        model.addAttribute("totalContacts", totalContacts);
        model.addAttribute("activeNews", activeNews);
        model.addAttribute("activeTestimonies", activeTestimonies);
        model.addAttribute("featuredTestimonies", featuredTestimonies);

        model.addAttribute("months", months);
        model.addAttribute("newsActivityData", newsCounts);
        model.addAttribute("testimonyActivityData", testimonyCounts);
        model.addAttribute("distributionData", Arrays.asList(totalNews, totalTestimonies, totalContacts));

        return "admin/dashboard";
    }
}
