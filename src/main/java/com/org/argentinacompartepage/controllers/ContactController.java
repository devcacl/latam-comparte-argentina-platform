package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.ContactRequestEntity;
import com.org.argentinacompartepage.entities.enums.ContactPurpose;
import com.org.argentinacompartepage.models.services.ContactRequestService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Public contact form, shown on its own page and at the bottom of the landing page.
 */
@Controller
@RequestMapping("/contacto")
public class ContactController {

    static final String SENT_FLAG = "contactoEnviado";

    private final ContactRequestService contactRequestService;

    public ContactController(ContactRequestService contactRequestService) {
        this.contactRequestService = contactRequestService;
    }

    /**
     * Visitors only fill in their own data. The id and the internal tracking fields must
     * never come from the request: otherwise a crafted POST with "id=5" would overwrite
     * request number 5, or a visitor could mark their own request as already handled.
     */
    @InitBinder("contactRequest")
    void restrictPublicBinding(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "correo", "telefono", "finalidad", "mensaje");
    }

    @GetMapping("/view")
    public String showCreateForm(Model model) {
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

        // Post/Redirect/Get: refreshing the confirmation page does not send the form twice.
        redirectAttributes.addFlashAttribute(SENT_FLAG, true);
        redirectAttributes.addFlashAttribute("nombreContacto", contactRequest.getNombre());
        return "redirect:/contacto/gracias";
    }

    @GetMapping("/gracias")
    public String confirmation(Model model) {
        // Only reachable right after sending the form; a direct visit goes to the form.
        if (!model.containsAttribute(SENT_FLAG)) {
            return "redirect:/contacto/view";
        }
        return "contacto/gracias";
    }
}
