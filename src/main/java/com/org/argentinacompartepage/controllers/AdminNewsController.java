package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.controllers.support.PageLinks;
import com.org.argentinacompartepage.controllers.support.PageSlicer;
import com.org.argentinacompartepage.entities.NewsEntity;
import com.org.argentinacompartepage.entities.UserEntity;
import com.org.argentinacompartepage.entities.enums.NewsStatus;
import com.org.argentinacompartepage.models.services.ImageUploadService;
import com.org.argentinacompartepage.models.services.NewsService;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/admin/news")
public class AdminNewsController {

    private final NewsService newsService;
    private final UserService userService;
    private final ImageUploadService imageUploadService;

    public AdminNewsController(NewsService newsService,
                               UserService userService,
                               ImageUploadService imageUploadService) {
        this.newsService = newsService;
        this.userService = userService;
        this.imageUploadService = imageUploadService;
    }

    /** The image URL is set from the upload and ids/timestamps by JPA, never from the request. */
    @InitBinder("news")
    void restrictNewsBinding(WebDataBinder binder) {
        binder.setDisallowedFields("id", "imagenUrl", "createdAt", "updatedAt");
    }

    @GetMapping
    public String listNews(
            @RequestParam(required = false) String titulo,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) NewsStatus estado,
            @RequestParam(required = false) String autor,
            @RequestParam(required = false) Long id,
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {
        List<NewsEntity> newsList = newsService.filterNews(titulo, categoria, estado, autor, id);
        Page<NewsEntity> newsPage = PageSlicer.slice(newsList, page, PageSlicer.ADMIN_PAGE_SIZE);
        List<UserEntity> authors = userService.ListAll();

        long publishedCount = newsList.stream()
                .filter(n -> n.getEstado() == NewsStatus.PUBLICADO)
                .count();
        long featuredCount = newsList.stream()
                .filter(n -> Boolean.TRUE.equals(n.getDestacada()))
                .count();
        long scheduledCount = newsList.stream()
                .filter(n -> n.getProgramadaPara() != null && n.getProgramadaPara().isAfter(LocalDateTime.now()))
                .count();

        model.addAttribute("activeMenu", "news");
        model.addAttribute("newsList", newsPage.getContent());
        model.addAttribute("page", newsPage);
        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("titulo", titulo);
        filters.put("categoria", categoria);
        filters.put("estado", estado);
        filters.put("autor", autor);
        filters.put("id", id);
        model.addAttribute("pageUrl", PageLinks.prefix("/admin/news", filters));
        model.addAttribute("authors", authors);
        model.addAttribute("statuses", NewsStatus.values());
        model.addAttribute("categories", extractCategories(newsService.ListAll()));
        model.addAttribute("titulo", titulo);
        model.addAttribute("categoria", categoria);
        model.addAttribute("estado", estado);
        model.addAttribute("autor", autor);
        model.addAttribute("id", id);
        model.addAttribute("totalNews", newsList.size());
        model.addAttribute("publishedCount", publishedCount);
        model.addAttribute("featuredCount", featuredCount);
        model.addAttribute("scheduledCount", scheduledCount);
        return "news/listNews";
    }

    @GetMapping("/new")
    public String newNews(Model model) {
        prepareFormModel(model, new NewsEntity());
        model.addAttribute("formMode", "create");
        return "news/newNews";
    }

    @PostMapping("/new")
    public String saveNews(
            @Valid @ModelAttribute("news") NewsEntity news,
            BindingResult result,
            @RequestParam(required = false) Long autorId,
            @RequestParam("imagen") MultipartFile imagen,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        model.addAttribute("activeMenu", "news");

        // Resolver autor
        if (autorId != null) {
            UserEntity autorEntity = userService.findById(autorId);
            news.setAutor(autorEntity.getNombre());
        } else {
            // @NotBlank fue removido de la entidad, validamos aqui manualmente
            result.rejectValue("autor", "autor.required", "Debes asignar un autor a la noticia");
        }
        // Si autorId es null, @NotBlank en la entidad ya genera el error de validacion
        // "autor" -> no es necesario un rejectValue manual

        // Fecha de publicacion automatica
        if (news.getEstado() == NewsStatus.PUBLICADO && news.getFechaPublicacion() == null) {
            news.setFechaPublicacion(LocalDateTime.now());
        }

        // Validar presencia de imagen
        if (imagen == null || imagen.isEmpty()) {
            result.rejectValue("imagenUrl", "imagen.required", "Debes subir una imagen para la noticia");
        }

        if (result.hasErrors()) {
            prepareFormModel(model, news);
            model.addAttribute("formMode", "create");
            model.addAttribute("selectedAutorId", autorId);
            return "news/newNews";
        }

        // Subir imagen
        String imageUrl;
        try {
            imageUrl = imageUploadService.upload(imagen);
        } catch (IOException e) {
            prepareFormModel(model, news);
            model.addAttribute("formMode", "create");
            model.addAttribute("selectedAutorId", autorId);
            model.addAttribute("ErrorImagen", e.getMessage());
            return "news/newNews";
        }

        if (imageUrl == null || imageUrl.isBlank()) {
            prepareFormModel(model, news);
            model.addAttribute("formMode", "create");
            model.addAttribute("selectedAutorId", autorId);
            model.addAttribute("ErrorImagen", "La imagen no se pudo subir");
            return "news/newNews";
        }

        news.setImagenUrl(imageUrl);

        try {
            newsService.save(news);
        } catch (DataIntegrityViolationException e) {
            prepareFormModel(model, news);
            model.addAttribute("formMode", "create");
            model.addAttribute("selectedAutorId", autorId);
            model.addAttribute("ErrorFormulario",
                    "No se pudo guardar la noticia. Revisa la longitud de los campos e intenta nuevamente.");
            return "news/newNews";
        } catch (RuntimeException e) {
            prepareFormModel(model, news);
            model.addAttribute("formMode", "create");
            model.addAttribute("selectedAutorId", autorId);
            model.addAttribute("ErrorFormulario",
                    "Ocurrio un problema al guardar la noticia. Ajusta el contenido y vuelve a intentarlo.");
            return "news/newNews";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", "Noticia creada correctamente.");
        return "redirect:/admin/news";
    }

    @GetMapping("/{id}")
    public String showNews(@PathVariable("id") Long id,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("news", newsService.findById(id));
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "La noticia solicitada no existe.");
            return "redirect:/admin/news";
        }
        model.addAttribute("activeMenu", "news");
        model.addAttribute("now", LocalDateTime.now());
        return "news/detailNews";
    }

    /** Publishes a draft or moves a published item back to draft. */
    @PostMapping("/{id}/estado")
    public String toggleStatus(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        NewsEntity news;
        try {
            news = newsService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "La noticia solicitada no existe.");
            return "redirect:/admin/news";
        }
        if (news.getEstado() == NewsStatus.PUBLICADO) {
            news.setEstado(NewsStatus.BORRADOR);
            redirectAttributes.addFlashAttribute("mensajeExito", "La noticia volvio a borrador y ya no se muestra en el sitio.");
        } else {
            news.setEstado(NewsStatus.PUBLICADO);
            if (news.getFechaPublicacion() == null) {
                news.setFechaPublicacion(LocalDateTime.now());
            }
            redirectAttributes.addFlashAttribute("mensajeExito", "Noticia publicada correctamente.");
        }
        newsService.save(news);
        return "redirect:/admin/news/" + id;
    }

    @PostMapping("/{id}/destacada")
    public String toggleFeatured(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        NewsEntity news;
        try {
            news = newsService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "La noticia solicitada no existe.");
            return "redirect:/admin/news";
        }
        news.setDestacada(!Boolean.TRUE.equals(news.getDestacada()));
        newsService.save(news);
        redirectAttributes.addFlashAttribute("mensajeExito", Boolean.TRUE.equals(news.getDestacada())
                ? "La noticia ahora aparece destacada en el inicio."
                : "La noticia dejo de estar destacada.");
        return "redirect:/admin/news/" + id;
    }

    @GetMapping("/edit/{id}")
    public String editNews(@PathVariable("id") Long id,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        try {
            NewsEntity news = newsService.findById(id);
            prepareFormModel(model, news);
            model.addAttribute("formMode", "edit");
            model.addAttribute("selectedAutorId", resolveAuthorId(news.getAutor()));
            return "news/newNews";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "La noticia solicitada no existe.");
            return "redirect:/admin/news";
        }
    }

    @PostMapping("/edit/{id}")
    public String updateNews(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("news") NewsEntity formNews,
            BindingResult result,
            @RequestParam(required = false) Long autorId,
            @RequestParam("imagen") MultipartFile imagen,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        model.addAttribute("activeMenu", "news");

        NewsEntity storedNews;
        try {
            storedNews = newsService.findById(id);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("mensajeError", "La noticia solicitada no existe.");
            return "redirect:/admin/news";
        }

        if (autorId != null) {
            UserEntity autorEntity = userService.findById(autorId);
            formNews.setAutor(autorEntity.getNombre());
        } else {
            result.rejectValue("autor", "autor.required", "Debes asignar un autor a la noticia");
        }

        if (formNews.getEstado() == NewsStatus.PUBLICADO && formNews.getFechaPublicacion() == null) {
            formNews.setFechaPublicacion(LocalDateTime.now());
        }

        formNews.setImagenUrl(storedNews.getImagenUrl());

        if (result.hasErrors()) {
            formNews.setId(id);
            prepareFormModel(model, formNews);
            model.addAttribute("formMode", "edit");
            model.addAttribute("selectedAutorId", autorId);
            return "news/newNews";
        }

        if (imagen != null && !imagen.isEmpty()) {
            try {
                formNews.setImagenUrl(imageUploadService.upload(imagen));
            } catch (IOException e) {
                formNews.setId(id);
                prepareFormModel(model, formNews);
                model.addAttribute("formMode", "edit");
                model.addAttribute("selectedAutorId", autorId);
                model.addAttribute("ErrorImagen", e.getMessage());
                return "news/newNews";
            }
        }

        storedNews.setAutor(formNews.getAutor());
        storedNews.setTitulo(formNews.getTitulo());
        storedNews.setResumen(formNews.getResumen());
        storedNews.setContenido(formNews.getContenido());
        storedNews.setImagenUrl(formNews.getImagenUrl());
        storedNews.setEstado(formNews.getEstado());
        storedNews.setCategoria(formNews.getCategoria());
        storedNews.setDestacada(Boolean.TRUE.equals(formNews.getDestacada()));
        storedNews.setFechaPublicacion(formNews.getFechaPublicacion());
        storedNews.setProgramadaPara(formNews.getProgramadaPara());

        try {
            newsService.save(storedNews);
        } catch (DataIntegrityViolationException e) {
            formNews.setId(id);
            prepareFormModel(model, formNews);
            model.addAttribute("formMode", "edit");
            model.addAttribute("selectedAutorId", autorId);
            model.addAttribute("ErrorFormulario",
                    "No se pudo actualizar la noticia. Revisa la longitud de los campos e intenta nuevamente.");
            return "news/newNews";
        } catch (RuntimeException e) {
            formNews.setId(id);
            prepareFormModel(model, formNews);
            model.addAttribute("formMode", "edit");
            model.addAttribute("selectedAutorId", autorId);
            model.addAttribute("ErrorFormulario",
                    "Ocurrio un problema al actualizar la noticia. Ajusta el contenido y vuelve a intentarlo.");
            return "news/newNews";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", "Noticia actualizada correctamente.");
        return "redirect:/admin/news";
    }

    @PostMapping("/delete/{id}")
    public String deleteNews(@PathVariable("id") Long id,
                             RedirectAttributes redirectAttributes) {
        try {
            newsService.delete(id);
            redirectAttributes.addFlashAttribute("mensajeExito", "Noticia eliminada correctamente.");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("mensajeError",
                    "La noticia no se puede eliminar porque esta relacionada con otros registros.");
        }
        return "redirect:/admin/news";
    }

    private void prepareFormModel(Model model, NewsEntity news) {
        List<UserEntity> authors = userService.ListAll();
        model.addAttribute("activeMenu", "news");
        model.addAttribute("news", news);
        model.addAttribute("statuses", NewsStatus.values());
        model.addAttribute("authors", authors);
        model.addAttribute("categories", extractCategories(newsService.ListAll()));
        model.addAttribute("selectedAutorId", resolveAuthorId(news.getAutor()));
    }

    private Long resolveAuthorId(String authorName) {
        if (authorName == null || authorName.isBlank()) {
            return null;
        }
        return userService.ListAll().stream()
                .filter(author -> authorName.equals(author.getNombre()))
                .map(UserEntity::getId)
                .findFirst()
                .orElse(null);
    }

    private Set<String> extractCategories(List<NewsEntity> newsList) {
        Set<String> categories = new LinkedHashSet<>();
        categories.add("Comunidad");
        categories.add("Eventos");
        categories.add("Formacion");
        categories.add("Impacto");
        for (NewsEntity news : newsList) {
            if (news.getCategoria() != null && !news.getCategoria().isBlank()) {
                categories.add(news.getCategoria());
            }
        }
        return categories;
    }
}
