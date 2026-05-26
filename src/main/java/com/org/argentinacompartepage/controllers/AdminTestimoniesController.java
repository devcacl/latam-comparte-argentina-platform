package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.TestimonyEntity;
import com.org.argentinacompartepage.models.services.TestimonyService;
import jakarta.validation.Valid;
import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.mime.MultipartEntityBuilder;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.json.JSONObject;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/admin/testimonies")
public class AdminTestimoniesController {

    private final TestimonyService testimonyService;

    public AdminTestimoniesController(TestimonyService testimonyService) {
        this.testimonyService = testimonyService;
    }

    @GetMapping
    public String listTestimonies(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) Boolean destacado,
            @RequestParam(required = false) Long id,
            Model model
    ) {
        List<TestimonyEntity> testimonies = testimonyService.filterTestimonies(nombre, email, activo, destacado, id);

        long activeCount = testimonies.stream().filter(t -> Boolean.TRUE.equals(t.getActivo())).count();
        long featuredCount = testimonies.stream().filter(t -> Boolean.TRUE.equals(t.getDestacado())).count();
        long visibleCount = testimonies.stream()
                .filter(t -> Boolean.TRUE.equals(t.getActivo()) && Boolean.TRUE.equals(t.getDestacado()))
                .count();

        model.addAttribute("activeMenu", "testimonies");
        model.addAttribute("testimonies", testimonies);
        model.addAttribute("nombre", nombre);
        model.addAttribute("email", email);
        model.addAttribute("activo", activo);
        model.addAttribute("destacado", destacado);
        model.addAttribute("id", id);
        model.addAttribute("totalTestimonies", testimonies.size());
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("featuredCount", featuredCount);
        model.addAttribute("visibleCount", visibleCount);
        return "testimonies/listTestimonies";
    }

    @GetMapping("/new")
    public String newTestimony(Model model) {
        prepareFormModel(model, new TestimonyEntity());
        model.addAttribute("formMode", "create");
        return "testimonies/newTestimony";
    }

    @PostMapping("/new")
    public String saveTestimony(
            @Valid @ModelAttribute("testimony") TestimonyEntity testimony,
            BindingResult result,
            @RequestParam("foto") MultipartFile foto,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        model.addAttribute("activeMenu", "testimonies");

        if (foto == null || foto.isEmpty()) {
            result.rejectValue("fotoUrl", "foto.required", "Debes subir una imagen para el testimonio");
        }

        if (result.hasErrors()) {
            prepareFormModel(model, testimony);
            model.addAttribute("formMode", "create");
            return "testimonies/newTestimony";
        }

        String imageUrl;
        try {
            imageUrl = saveImage(foto);
        } catch (IOException e) {
            prepareFormModel(model, testimony);
            model.addAttribute("formMode", "create");
            model.addAttribute("ErrorImagen", e.getMessage());
            return "testimonies/newTestimony";
        }

        if (imageUrl == null || imageUrl.isBlank()) {
            prepareFormModel(model, testimony);
            model.addAttribute("formMode", "create");
            model.addAttribute("ErrorImagen", "La imagen no se pudo subir");
            return "testimonies/newTestimony";
        }

        testimony.setFotoUrl(imageUrl);

        try {
            testimonyService.save(testimony);
        } catch (DataIntegrityViolationException e) {
            prepareFormModel(model, testimony);
            model.addAttribute("formMode", "create");
            model.addAttribute("ErrorFormulario",
                    "No se pudo guardar el testimonio. Revisa los datos y vuelve a intentarlo.");
            return "testimonies/newTestimony";
        } catch (RuntimeException e) {
            prepareFormModel(model, testimony);
            model.addAttribute("formMode", "create");
            model.addAttribute("ErrorFormulario",
                    "Ocurrio un problema al guardar el testimonio. Ajusta la informacion e intenta nuevamente.");
            return "testimonies/newTestimony";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", "Testimonio creado correctamente.");
        return "redirect:/admin/testimonies";
    }

    @GetMapping("/edit/{id}")
    public String editTestimony(@PathVariable("id") Long id,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        try {
            prepareFormModel(model, testimonyService.findById(id));
            model.addAttribute("formMode", "edit");
            return "testimonies/newTestimony";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "El testimonio solicitado no existe.");
            return "redirect:/admin/testimonies";
        }
    }

    @PostMapping("/edit/{id}")
    public String updateTestimony(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("testimony") TestimonyEntity formTestimony,
            BindingResult result,
            @RequestParam("foto") MultipartFile foto,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        model.addAttribute("activeMenu", "testimonies");

        TestimonyEntity storedTestimony;
        try {
            storedTestimony = testimonyService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "El testimonio solicitado no existe.");
            return "redirect:/admin/testimonies";
        }

        formTestimony.setId(id);
        formTestimony.setFotoUrl(storedTestimony.getFotoUrl());

        if (result.hasErrors()) {
            prepareFormModel(model, formTestimony);
            model.addAttribute("formMode", "edit");
            return "testimonies/newTestimony";
        }

        if (foto != null && !foto.isEmpty()) {
            try {
                formTestimony.setFotoUrl(saveImage(foto));
            } catch (IOException e) {
                prepareFormModel(model, formTestimony);
                model.addAttribute("formMode", "edit");
                model.addAttribute("ErrorImagen", e.getMessage());
                return "testimonies/newTestimony";
            }
        }

        storedTestimony.setNombre(formTestimony.getNombre());
        storedTestimony.setEmail(formTestimony.getEmail());
        storedTestimony.setFotoUrl(formTestimony.getFotoUrl());
        storedTestimony.setContenido(formTestimony.getContenido());
        storedTestimony.setInstagramUrl(formTestimony.getInstagramUrl());
        storedTestimony.setFacebookUrl(formTestimony.getFacebookUrl());
        storedTestimony.setActivo(Boolean.TRUE.equals(formTestimony.getActivo()));
        storedTestimony.setDestacado(Boolean.TRUE.equals(formTestimony.getDestacado()));

        try {
            testimonyService.save(storedTestimony);
        } catch (DataIntegrityViolationException e) {
            prepareFormModel(model, formTestimony);
            model.addAttribute("formMode", "edit");
            model.addAttribute("ErrorFormulario",
                    "No se pudo actualizar el testimonio. Revisa los datos y vuelve a intentarlo.");
            return "testimonies/newTestimony";
        } catch (RuntimeException e) {
            prepareFormModel(model, formTestimony);
            model.addAttribute("formMode", "edit");
            model.addAttribute("ErrorFormulario",
                    "Ocurrio un problema al actualizar el testimonio. Ajusta la informacion e intenta nuevamente.");
            return "testimonies/newTestimony";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", "Testimonio actualizado correctamente.");
        return "redirect:/admin/testimonies";
    }

    @GetMapping("/delete/{id}")
    public String deleteTestimony(@PathVariable("id") Long id,
                                  RedirectAttributes redirectAttributes) {
        try {
            testimonyService.delete(id);
            redirectAttributes.addFlashAttribute("mensajeExito", "Testimonio eliminado correctamente.");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("mensajeError",
                    "El testimonio no se puede eliminar porque esta relacionado con otros registros.");
        }
        return "redirect:/admin/testimonies";
    }

    private void prepareFormModel(Model model, TestimonyEntity testimony) {
        model.addAttribute("activeMenu", "testimonies");
        model.addAttribute("testimony", testimony);
    }

    private String saveImage(MultipartFile imagen) throws IOException {
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost httpPost = new HttpPost("https://api.imgbb.com/1/upload");
            MultipartEntityBuilder builder = MultipartEntityBuilder.create();
            builder.addTextBody("key", "164a1ccdd91e86daad0aa9adb5261a61", ContentType.TEXT_PLAIN);
            builder.addBinaryBody("image", imagen.getInputStream(), ContentType.DEFAULT_BINARY, imagen.getOriginalFilename());

            HttpEntity multipart = builder.build();
            httpPost.setEntity(multipart);

            HttpResponse response = httpClient.execute(httpPost);
            HttpEntity responseEntity = response.getEntity();
            String responseString = responseEntity != null ? EntityUtils.toString(responseEntity) : "";

            if (response.getStatusLine().getStatusCode() != 200) {
                throw new IOException("Image upload failed. Status: "
                        + response.getStatusLine().getStatusCode() + ". Response: " + responseString);
            }

            JSONObject jsonResponse = new JSONObject(responseString);
            if (!jsonResponse.optBoolean("success")) {
                throw new IOException("Image upload failed. Response: " + responseString);
            }

            JSONObject data = jsonResponse.getJSONObject("data");
            return data.getString("url");
        }
    }
}
