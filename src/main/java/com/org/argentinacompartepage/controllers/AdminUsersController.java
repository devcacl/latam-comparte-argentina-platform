package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.UserEntity;
import com.org.argentinacompartepage.entities.enums.RoleName;
import com.org.argentinacompartepage.models.services.UserService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/users")
public class AdminUsersController {

    private final UserService userService;

    public AdminUsersController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String listUsers(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) RoleName rol,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) Long id,
            Model model
    ) {
        List<UserEntity> users = userService.filterUsers(nombre, email, rol, activo, id);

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
        model.addAttribute("users", users);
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
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        model.addAttribute("activeMenu", "users");

        if (user.getEmail() != null && userService.findByEmail(user.getEmail()).isPresent()) {
            result.rejectValue("email", "email.duplicate", "Ya existe un usuario registrado con ese correo");
        }

        if (result.hasErrors()) {
            prepareFormModel(model, user);
            model.addAttribute("formMode", "create");
            return "users/newUser";
        }

        try {
            userService.save(user);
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
        storedUser.setPasswordHash(formUser.getPasswordHash());
        storedUser.setRol(formUser.getRol());
        storedUser.setActivo(Boolean.TRUE.equals(formUser.getActivo()));

        try {
            userService.save(storedUser);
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

    @GetMapping("/delete/{id}")
    public String deleteUser(@PathVariable("id") Long id,
                             RedirectAttributes redirectAttributes) {
        try {
            userService.delete(id);
            redirectAttributes.addFlashAttribute("mensajeExito", "Usuario eliminado correctamente.");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("mensajeError",
                    "El usuario no se puede eliminar porque esta relacionado con otros registros.");
        }
        return "redirect:/admin/users";
    }

    private void prepareFormModel(Model model, UserEntity user) {
        model.addAttribute("activeMenu", "users");
        model.addAttribute("user", user);
        model.addAttribute("roles", RoleName.values());
    }
}
