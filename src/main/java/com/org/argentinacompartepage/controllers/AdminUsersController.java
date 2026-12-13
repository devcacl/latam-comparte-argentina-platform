package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.controllers.support.PageLinks;
import com.org.argentinacompartepage.controllers.support.PageSlicer;
import com.org.argentinacompartepage.entities.UserEntity;
import com.org.argentinacompartepage.entities.enums.RoleName;
import com.org.argentinacompartepage.models.services.UserService;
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

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/users")
public class AdminUsersController {

    private final UserService userService;

    /** BCrypt only uses the first 72 bytes, so longer passwords would be silently truncated. */
    static final int PASSWORD_MIN_LENGTH = 8;
    static final int PASSWORD_MAX_LENGTH = 72;

    public AdminUsersController(UserService userService) {
        this.userService = userService;
    }

    /**
     * The hash and the technical fields are never taken from the request: the
     * password arrives as the separate "rawPassword" parameter and is hashed by the service.
     */
    @InitBinder("user")
    void restrictUserBinding(WebDataBinder binder) {
        binder.setDisallowedFields("id", "passwordHash", "createdAt", "updatedAt");
    }

    @GetMapping
    public String listUsers(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) RoleName rol,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) Long id,
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {
        List<UserEntity> users = userService.filterUsers(nombre, email, rol, activo, id);
        Page<UserEntity> userPage = PageSlicer.slice(users, page, PageSlicer.ADMIN_PAGE_SIZE);

        long activeCount = users.stream()
                .filter(user -> Boolean.TRUE.equals(user.getActivo()))
                .count();
        long adminCount = users.stream()
                .filter(user -> user.getRol() == RoleName.ADMIN)
                .count();
        long editorCount = users.stream()
                .filter(user -> user.getRol() == RoleName.EDITOR)
                .count();

        model.addAttribute("activeMenu", "users");
        model.addAttribute("users", userPage.getContent());
        model.addAttribute("page", userPage);
        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("nombre", nombre);
        filters.put("email", email);
        filters.put("rol", rol);
        filters.put("activo", activo);
        filters.put("id", id);
        model.addAttribute("pageUrl", PageLinks.prefix("/admin/users", filters));
        model.addAttribute("roles", RoleName.values());
        model.addAttribute("nombre", nombre);
        model.addAttribute("email", email);
        model.addAttribute("rol", rol);
        model.addAttribute("activo", activo);
        model.addAttribute("id", id);
        model.addAttribute("totalUsers", users.size());
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("adminCount", adminCount);
        model.addAttribute("editorCount", editorCount);
        return "users/listUsers";
    }

    @GetMapping("/new")
    public String newUser(Model model) {
        prepareFormModel(model, new UserEntity());
        model.addAttribute("formMode", "create");
        return "users/newUser";
    }

    @PostMapping("/new")
    public String saveUser(
            @Valid @ModelAttribute("user") UserEntity user,
            BindingResult result,
            @RequestParam(name = "rawPassword", required = false) String rawPassword,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        model.addAttribute("activeMenu", "users");

        validatePassword(rawPassword, true, result);

        if (user.getEmail() != null && userService.findByEmail(user.getEmail()).isPresent()) {
            result.rejectValue("email", "email.duplicate", "Ya existe un usuario registrado con ese correo");
        }

        if (result.hasErrors()) {
            prepareFormModel(model, user);
            model.addAttribute("formMode", "create");
            return "users/newUser";
        }

        try {
            userService.save(user, rawPassword);
        } catch (DataIntegrityViolationException e) {
            prepareFormModel(model, user);
            model.addAttribute("formMode", "create");
            model.addAttribute("ErrorFormulario",
                    "No se pudo guardar el usuario. Verifica que el correo sea unico e intenta nuevamente.");
            return "users/newUser";
        } catch (RuntimeException e) {
            prepareFormModel(model, user);
            model.addAttribute("formMode", "create");
            model.addAttribute("ErrorFormulario",
                    "Ocurrio un problema al guardar el usuario. Ajusta la informacion y vuelve a intentarlo.");
            return "users/newUser";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", "Usuario creado correctamente.");
        return "redirect:/admin/users";
    }

    @GetMapping("/{id}")
    public String showUser(@PathVariable("id") Long id,
                           Principal principal,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        UserEntity user;
        try {
            user = userService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "El usuario solicitado no existe.");
            return "redirect:/admin/users";
        }
        model.addAttribute("activeMenu", "users");
        model.addAttribute("user", user);
        model.addAttribute("isCurrentUser", isCurrentUser(user, principal));
        return "users/detailUser";
    }

    @PostMapping("/{id}/activo")
    public String toggleActive(@PathVariable("id") Long id,
                               Principal principal,
                               RedirectAttributes redirectAttributes) {
        UserEntity user;
        try {
            user = userService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "El usuario solicitado no existe.");
            return "redirect:/admin/users";
        }
        if (isCurrentUser(user, principal)) {
            redirectAttributes.addFlashAttribute("mensajeError", "No puedes desactivar tu propia cuenta.");
            return "redirect:/admin/users/" + id;
        }
        user.setActivo(!Boolean.TRUE.equals(user.getActivo()));
        userService.save(user);
        redirectAttributes.addFlashAttribute("mensajeExito", Boolean.TRUE.equals(user.getActivo())
                ? "Usuario activado: ya puede ingresar al panel."
                : "Usuario desactivado: ya no puede ingresar al panel.");
        return "redirect:/admin/users/" + id;
    }

    @GetMapping("/edit/{id}")
    public String editUser(@PathVariable("id") Long id,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        try {
            prepareFormModel(model, userService.findById(id));
            model.addAttribute("formMode", "edit");
            return "users/newUser";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "El usuario solicitado no existe.");
            return "redirect:/admin/users";
        }
    }

    @PostMapping("/edit/{id}")
    public String updateUser(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("user") UserEntity formUser,
            BindingResult result,
            @RequestParam(name = "rawPassword", required = false) String rawPassword,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        model.addAttribute("activeMenu", "users");

        UserEntity storedUser;
        try {
            storedUser = userService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "El usuario solicitado no existe.");
            return "redirect:/admin/users";
        }

        formUser.setId(id);
        validatePassword(rawPassword, false, result);

        if (isCurrentUser(storedUser, principal)) {
            if (!Boolean.TRUE.equals(formUser.getActivo())) {
                result.rejectValue("activo", "self.deactivate", "No puedes desactivar tu propia cuenta");
            }
            if (formUser.getRol() != RoleName.ADMIN) {
                result.rejectValue("rol", "self.demote", "No puedes quitarte el rol de administrador");
            }
        }

        if (formUser.getEmail() != null) {
            userService.findByEmail(formUser.getEmail())
                    .filter(existingUser -> !existingUser.getId().equals(id))
                    .ifPresent(existingUser -> result.rejectValue(
                            "email",
                            "email.duplicate",
                            "Ya existe un usuario registrado con ese correo"
                    ));
        }

        if (result.hasErrors()) {
            prepareFormModel(model, formUser);
            model.addAttribute("formMode", "edit");
            return "users/newUser";
        }

        storedUser.setNombre(formUser.getNombre());
        storedUser.setEmail(formUser.getEmail());
        storedUser.setRol(formUser.getRol());
        storedUser.setActivo(Boolean.TRUE.equals(formUser.getActivo()));

        try {
            userService.save(storedUser, rawPassword);
        } catch (DataIntegrityViolationException e) {
            prepareFormModel(model, formUser);
            model.addAttribute("formMode", "edit");
            model.addAttribute("ErrorFormulario",
                    "No se pudo actualizar el usuario. Verifica que el correo sea unico e intenta nuevamente.");
            return "users/newUser";
        } catch (RuntimeException e) {
            prepareFormModel(model, formUser);
            model.addAttribute("formMode", "edit");
            model.addAttribute("ErrorFormulario",
                    "Ocurrio un problema al actualizar el usuario. Ajusta la informacion y vuelve a intentarlo.");
            return "users/newUser";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", "Usuario actualizado correctamente.");
        return "redirect:/admin/users";
    }

    @PostMapping("/delete/{id}")
    public String deleteUser(@PathVariable("id") Long id,
                             Principal principal,
                             RedirectAttributes redirectAttributes) {
        UserEntity user;
        try {
            user = userService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "El usuario solicitado no existe.");
            return "redirect:/admin/users";
        }
        if (isCurrentUser(user, principal)) {
            redirectAttributes.addFlashAttribute("mensajeError", "No puedes eliminar tu propia cuenta.");
            return "redirect:/admin/users";
        }
        try {
            userService.delete(id);
            redirectAttributes.addFlashAttribute("mensajeExito", "Usuario eliminado correctamente.");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("mensajeError",
                    "El usuario no se puede eliminar porque esta relacionado con otros registros.");
        }
        return "redirect:/admin/users";
    }

    private void validatePassword(String rawPassword, boolean required, BindingResult result) {
        boolean blank = rawPassword == null || rawPassword.isBlank();
        if (blank) {
            if (required) {
                result.rejectValue("passwordHash", "password.required", "Debes definir una clave de acceso");
            }
            return;
        }
        if (rawPassword.length() < PASSWORD_MIN_LENGTH || rawPassword.length() > PASSWORD_MAX_LENGTH) {
            result.rejectValue("passwordHash", "password.length",
                    "La clave debe tener entre " + PASSWORD_MIN_LENGTH + " y " + PASSWORD_MAX_LENGTH + " caracteres");
        }
    }

    private boolean isCurrentUser(UserEntity user, Principal principal) {
        return principal != null && user.getEmail() != null && user.getEmail().equalsIgnoreCase(principal.getName());
    }

    private void prepareFormModel(Model model, UserEntity user) {
        model.addAttribute("activeMenu", "users");
        model.addAttribute("user", user);
        model.addAttribute("roles", RoleName.values());
    }
}
