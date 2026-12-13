package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.ContactRequestEntity;
import com.org.argentinacompartepage.entities.enums.ContactPurpose;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class IndexController {

    // Featured testimonies and news for the landing sections come from GlobalModelAdvice.

    @GetMapping("/")
    public String index(Model model) {
        if (!model.containsAttribute("contactRequest")) {
            model.addAttribute("contactRequest", new ContactRequestEntity());
        }
        model.addAttribute("finalidades", ContactPurpose.values());
        return "index";
    }
}
