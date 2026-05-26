package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.ContactRequestEntity;
import com.org.argentinacompartepage.entities.enums.ContactPurpose;
import com.org.argentinacompartepage.models.services.ContactRequestService;
import com.org.argentinacompartepage.models.services.NewsService;
import com.org.argentinacompartepage.models.services.TestimonyService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/contacto")
public class ContactController {

    @Autowired
    private TestimonyService testimonyService;

    @Autowired
    private NewsService newsService;

    @Autowired
    private ContactRequestService contactRequestService;

    @GetMapping("/view")
    public String showCreateForm(Model model) {
        model.addAttribute("testimonios", testimonyService.listFeaturedActive());
        if (!model.containsAttribute("contactRequest")) {
            model.addAttribute("contactRequest", new ContactRequestEntity());
        }
        model.addAttribute("finalidades", ContactPurpose.values());
        return "contacto/pageContacto";
    }

    @PostMapping("/enviar")
    public String submitContactForm(
            @Valid @ModelAttribute("contactRequest") ContactRequestEntity contactRequest,
            BindingResult result,
            @RequestParam(required = false, defaultValue = "contacto") String origen,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        if (result.hasErrors()) {
            model.addAttribute("testimonios", testimonyService.listFeaturedActive());
            model.addAttribute("noticias", newsService.listFeaturedPublished());
            model.addAttribute("finalidades", ContactPurpose.values());
            if ("index".equals(origen)) {
                model.addAttribute("contactFormError", true);
                return "index";
            }
            return "contacto/pageContacto";
        }

        contactRequest.setLeido(false);
        contactRequest.setAtendido(false);
        contactRequestService.save(contactRequest);
        redirectAttributes.addFlashAttribute("successMessage", "Tu solicitud fue enviada correctamente.");
        if ("index".equals(origen)) {
            return "redirect:/#contacto";
        }
        return "redirect:/contacto/view";
    }
}
