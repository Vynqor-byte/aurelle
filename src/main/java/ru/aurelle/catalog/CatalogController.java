package ru.aurelle.catalog;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.aurelle.account.AccountService;
import ru.aurelle.account.Customer;
import ru.aurelle.checkout.Bag;
import ru.aurelle.checkout.Money;

import java.io.IOException;
import java.util.*;

@Controller
public class CatalogController {
    private final ProductRepository products;
    private final ReviewRepository reviews;
    private final Bag bag;
    private final AccountService accounts;
    private final PhotoLibrary photos;

    public CatalogController(ProductRepository products, ReviewRepository reviews, Bag bag,
                             AccountService accounts, PhotoLibrary photos) {
        this.products = products;
        this.reviews = reviews;
        this.bag = bag;
        this.accounts = accounts;
        this.photos = photos;
    }

    @GetMapping("/")
    String home(Model model) {
        List<Product> available = products.findByVisibleTrueOrderById().stream()
                .filter(p -> p.getTotalStock() > 0).toList();
        model.addAttribute("selection", available.stream().filter(Product::isNovelty).toList());
        // Показываем только те изделия с общего снимка, которые ещё можно купить.
        model.addAttribute("pearlSet", available.stream()
                .filter(p -> "Жемчужный свет".equals(p.getCollectionName()))
                .filter(p -> "earrings-4".equals(p.getPhoto()) || "necklaces-3".equals(p.getPhoto()))
                .limit(2).toList());
        return "home";
    }

    @GetMapping("/catalog")
    String catalog(@ModelAttribute("filter") CatalogFilter filter, Model model) {
        List<Product> all = products.findByVisibleTrueOrderById();
        List<Product> result = filter.apply(all, (Money) model.getAttribute("money"));
        Map<Long, String> looks = new HashMap<>();
        for (Product p : result) looks.put(p.getId(), photos.extraUrl(p.getPhoto(), "look"));
        model.addAttribute("looks", looks);
        model.addAttribute("products", result);
        model.addAttribute("collections", all.stream().map(Product::getCollectionName).distinct().sorted().toList());
        return "catalog";
    }

    public record Suggestion(long id, String title, String photo, String price) {}

    @GetMapping("/suggest")
    @ResponseBody
    List<Suggestion> suggest(@RequestParam String q, Model model) {
        Money money = (Money) model.getAttribute("money");
        return products.findByVisibleTrueOrderById().stream().filter(p -> CatalogFilter.matches(p, q))
                .limit(5).map(p -> new Suggestion(p.getId(), p.getTitle(), p.getPhoto(),
                        money.format(p.getSalePrice()))).toList();
    }

    @GetMapping("/products/{id}")
    String product(@PathVariable long id, Model model, @RequestAttribute(required = false) Customer viewer) {
        Product item = visible(id);
        var comments = reviews.findByProductIdOrderByCreatedAtDesc(id);
        model.addAttribute("p", item);
        model.addAttribute("look", photos.extraUrl(item.getPhoto(), "look"));
        model.addAttribute("box", photos.extraUrl(item.getPhoto(), "box"));
        model.addAttribute("comments", comments);
        model.addAttribute("average", comments.stream().mapToInt(Review::getRating).average().orElse(0));
        if (viewer != null) {
            model.addAttribute("mine", comments.stream().filter(r -> r.getAuthor().getId().equals(viewer.getId()))
                    .findFirst().orElse(null));
        }
        model.addAttribute("related", products.findByVisibleTrueOrderById().stream()
                .filter(p -> p.getId() != id && p.getCollectionName().equals(item.getCollectionName()))
                .limit(4).toList());
        return "product";
    }

    @PostMapping("/reviews/{id}")
    String review(@PathVariable long id, @RequestParam int rating, @RequestParam String body,
                  @RequestAttribute Customer viewer, RedirectAttributes flash) {
        visible(id);
        if (rating < 1 || rating > 5 || body.isBlank() || body.length() > 1000) {
            flash.addFlashAttribute("errorMessage", "Выберите оценку и добавьте текст до 1000 символов.");
        } else {
            Review review = reviews.findByProductIdAndAuthorId(id, viewer.getId())
                    .orElseGet(() -> new Review(id, viewer));
            review.update(rating, body);
            reviews.save(review);
            flash.addFlashAttribute("message", "Ваш отзыв сохранён");
        }
        return "redirect:/products/" + id + "#reviews";
    }

    @GetMapping("/favorites")
    String favorites(@RequestAttribute(required = false) Customer viewer, Model model) {
        Set<Long> selected = viewer == null ? bag.favorites() : viewer.getFavorites();
        model.addAttribute("products", products.findAllById(selected).stream().filter(Product::isVisible).toList());
        return "favorites";
    }

    @PostMapping("/favorites/{id}")
    @ResponseBody
    Map<String,Object> favorite(@PathVariable long id, @RequestAttribute(required = false) Customer viewer) {
        visible(id);
        var set = viewer == null ? bag.toggleFavorite(id) : accounts.toggleFavorite(viewer.getEmail(), id);
        return Map.of("selected", set.contains(id), "count", set.isEmpty() ? 0 : products.visibleIds(set).size());
    }

    @PostMapping("/currency")
    void currency(@RequestParam String code, @RequestParam String from, HttpServletResponse response) throws IOException {
        bag.setCurrency(code);
        // Переходим только на локальные страницы. Числовые фильтры привязаны к прежней валюте.
        if (!from.matches("/[a-zA-Z0-9/-]*(\\?[^\\r\\n]*)?") || from.startsWith("//")) from = "/";
        if (from.startsWith("/catalog?")) {
            from = from.replaceAll("([?&])(min|max)=[^&]*", "$1").replaceAll("&+", "&").replace("?&", "?");
        }
        response.sendRedirect(from);
    }

    @GetMapping({"/about", "/contacts", "/delivery", "/sizes"})
    String info() { return "info"; }

    private Product visible(long id) {
        return products.findByIdAndVisibleTrue(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
