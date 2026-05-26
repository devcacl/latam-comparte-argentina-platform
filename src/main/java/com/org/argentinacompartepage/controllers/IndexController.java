package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.ContactRequestEntity;
import com.org.argentinacompartepage.entities.enums.ContactPurpose;
import com.org.argentinacompartepage.models.services.TestimonyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class IndexController {

    @Autowired
    private TestimonyService testimonyService;

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("testimonios", testimonyService.listFeaturedActive());
        if (!model.containsAttribute("contactRequest")) {
            model.addAttribute("contactRequest", new ContactRequestEntity());
        }
        model.addAttribute("finalidades", ContactPurpose.values());
        return "index";
    }
}
