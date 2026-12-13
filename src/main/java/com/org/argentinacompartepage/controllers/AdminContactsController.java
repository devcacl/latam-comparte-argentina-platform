package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.controllers.support.PageLinks;
import com.org.argentinacompartepage.controllers.support.PageSlicer;
import com.org.argentinacompartepage.entities.ContactRequestEntity;
import com.org.argentinacompartepage.entities.enums.ContactPurpose;
import com.org.argentinacompartepage.models.services.ContactRequestService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/contacts")
public class AdminContactsController {

    private final ContactRequestService contactRequestService;

    public AdminContactsController(ContactRequestService contactRequestService) {
        this.contactRequestService = contactRequestService;
    }

    @InitBinder("contact")
    void restrictContactBinding(WebDataBinder binder) {
        binder.setDisallowedFields("id", "fechaCreacion", "updatedAt");
    }

    @GetMapping
    public String listContacts(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String correo,
            @RequestParam(required = false) ContactPurpose finalidad,
            @RequestParam(required = false) Boolean leido,
            @RequestParam(required = false) Boolean atendido,
            @RequestParam(required = false) Long id,
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {
        List<ContactRequestEntity> contacts = contactRequestService.filterContactRequests(
                nombre, correo, finalidad, leido, atendido, id
        );
        Page<ContactRequestEntity> contactPage = PageSlicer.slice(contacts, page, PageSlicer.ADMIN_PAGE_SIZE);

        long unreadCount = contacts.stream().filter(c -> !Boolean.TRUE.equals(c.getLeido())).count();
        long pendingCount = contacts.stream().filter(c -> !Boolean.TRUE.equals(c.getAtendido())).count();
        long attendedCount = contacts.stream().filter(c -> Boolean.TRUE.equals(c.getAtendido())).count();

        model.addAttribute("activeMenu", "contacts");
        model.addAttribute("contacts", contactPage.getContent());
        model.addAttribute("page", contactPage);
        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("nombre", nombre);
        filters.put("correo", correo);
        filters.put("finalidad", finalidad);
        filters.put("leido", leido);
        filters.put("atendido", atendido);
        filters.put("id", id);
        model.addAttribute("pageUrl", PageLinks.prefix("/admin/contacts", filters));
        model.addAttribute("purposes", ContactPurpose.values());
        model.addAttribute("nombre", nombre);
        model.addAttribute("correo", correo);
        model.addAttribute("finalidad", finalidad);
        model.addAttribute("leido", leido);
        model.addAttribute("atendido", atendido);
        model.addAttribute("id", id);
        model.addAttribute("totalContacts", contacts.size());
        model.addAttribute("unreadCount", unreadCount);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("attendedCount", attendedCount);
        return "contacts/listContacts";
    }

    @GetMapping("/new")
    public String newContact(Model model) {
        prepareFormModel(model, new ContactRequestEntity());
        model.addAttribute("formMode", "create");
        return "contacts/newContact";
    }

    @PostMapping("/new")
    public String saveContact(
            @Valid @ModelAttribute("contact") ContactRequestEntity contact,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        model.addAttribute("activeMenu", "contacts");

        if (result.hasErrors()) {
            prepareFormModel(model, contact);
            model.addAttribute("formMode", "create");
            return "contacts/newContact";
        }

        try {
            contactRequestService.save(contact);
        } catch (DataIntegrityViolationException e) {
            prepareFormModel(model, contact);
            model.addAttribute("formMode", "create");
            model.addAttribute("ErrorFormulario",
                    "No se pudo guardar la solicitud. Revisa los datos e intenta nuevamente.");
            return "contacts/newContact";
        } catch (RuntimeException e) {
            prepareFormModel(model, contact);
            model.addAttribute("formMode", "create");
            model.addAttribute("ErrorFormulario",
                    "Ocurrio un problema al guardar la solicitud. Ajusta la informacion y vuelve a intentarlo.");
            return "contacts/newContact";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", "Solicitud creada correctamente.");
        return "redirect:/admin/contacts";
    }

    /** Opening a request counts as reading it, so it is marked as read automatically. */
    @GetMapping("/{id}")
    public String showContact(@PathVariable("id") Long id,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        ContactRequestEntity contact;
        try {
            contact = contactRequestService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "La solicitud indicada no existe.");
            return "redirect:/admin/contacts";
        }
        if (!Boolean.TRUE.equals(contact.getLeido())) {
            contact.setLeido(true);
            contactRequestService.save(contact);
        }
        model.addAttribute("activeMenu", "contacts");
        model.addAttribute("contact", contact);
        return "contacts/detailContact";
    }

    @PostMapping("/{id}/leido")
    public String toggleRead(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        ContactRequestEntity contact;
        try {
            contact = contactRequestService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "La solicitud indicada no existe.");
            return "redirect:/admin/contacts";
        }
        contact.setLeido(!Boolean.TRUE.equals(contact.getLeido()));
        contactRequestService.save(contact);
        if (Boolean.TRUE.equals(contact.getLeido())) {
            redirectAttributes.addFlashAttribute("mensajeExito", "Solicitud marcada como leida.");
            return "redirect:/admin/contacts/" + id;
        }
        // Going back to the list: reopening the detail would mark it as read again.
        redirectAttributes.addFlashAttribute("mensajeExito", "Solicitud marcada como no leida.");
        return "redirect:/admin/contacts";
    }

    @PostMapping("/{id}/atendido")
    public String toggleAttended(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        ContactRequestEntity contact;
        try {
            contact = contactRequestService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "La solicitud indicada no existe.");
            return "redirect:/admin/contacts";
        }
        boolean attended = !Boolean.TRUE.equals(contact.getAtendido());
        contact.setAtendido(attended);
        if (attended) {
            contact.setLeido(true);
        }
        contactRequestService.save(contact);
        redirectAttributes.addFlashAttribute("mensajeExito", attended
                ? "Solicitud marcada como atendida."
                : "La solicitud volvio a pendientes.");
        return "redirect:/admin/contacts/" + id;
    }

    @GetMapping("/edit/{id}")
    public String editContact(@PathVariable("id") Long id,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        try {
            prepareFormModel(model, contactRequestService.findById(id));
            model.addAttribute("formMode", "edit");
            return "contacts/newContact";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "La solicitud indicada no existe.");
            return "redirect:/admin/contacts";
        }
    }

    @PostMapping("/edit/{id}")
    public String updateContact(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("contact") ContactRequestEntity formContact,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        model.addAttribute("activeMenu", "contacts");

        ContactRequestEntity storedContact;
        try {
            storedContact = contactRequestService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "La solicitud indicada no existe.");
            return "redirect:/admin/contacts";
        }

        formContact.setId(id);

        if (result.hasErrors()) {
            prepareFormModel(model, formContact);
            model.addAttribute("formMode", "edit");
            return "contacts/newContact";
        }

        storedContact.setNombre(formContact.getNombre());
        storedContact.setCorreo(formContact.getCorreo());
        storedContact.setTelefono(formContact.getTelefono());
        storedContact.setFinalidad(formContact.getFinalidad());
        storedContact.setMensaje(formContact.getMensaje());
        storedContact.setLeido(Boolean.TRUE.equals(formContact.getLeido()));
        storedContact.setAtendido(Boolean.TRUE.equals(formContact.getAtendido()));

        try {
            contactRequestService.save(storedContact);
        } catch (DataIntegrityViolationException e) {
            prepareFormModel(model, formContact);
            model.addAttribute("formMode", "edit");
            model.addAttribute("ErrorFormulario",
                    "No se pudo actualizar la solicitud. Revisa los datos e intenta nuevamente.");
            return "contacts/newContact";
        } catch (RuntimeException e) {
            prepareFormModel(model, formContact);
            model.addAttribute("formMode", "edit");
            model.addAttribute("ErrorFormulario",
                    "Ocurrio un problema al actualizar la solicitud. Ajusta la informacion y vuelve a intentarlo.");
            return "contacts/newContact";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", "Solicitud actualizada correctamente.");
        return "redirect:/admin/contacts";
    }

    @PostMapping("/delete/{id}")
    public String deleteContact(@PathVariable("id") Long id,
                                RedirectAttributes redirectAttributes) {
        try {
            contactRequestService.delete(id);
            redirectAttributes.addFlashAttribute("mensajeExito", "Solicitud eliminada correctamente.");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("mensajeError",
                    "La solicitud no se puede eliminar porque esta relacionada con otros registros.");
        }
        return "redirect:/admin/contacts";
    }

    private void prepareFormModel(Model model, ContactRequestEntity contact) {
        model.addAttribute("activeMenu", "contacts");
        model.addAttribute("contact", contact);
        model.addAttribute("purposes", ContactPurpose.values());
    }
}
