package ru.aurelle.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import ru.aurelle.account.Customer;
import ru.aurelle.catalog.Category;
import ru.aurelle.catalog.Metal;
import ru.aurelle.catalog.ProductRepository;
import ru.aurelle.checkout.Bag;
import ru.aurelle.checkout.Money;

import java.math.BigDecimal;

@ControllerAdvice(annotations = Controller.class)
public class PageData {
    private final Bag bag;
    private final BigDecimal rate;
    private final ProductRepository products;

    public PageData(Bag bag, ProductRepository products, @Value("${shop.usd-rate}") BigDecimal rate) {
        if (rate.signum() <= 0 || rate.scale() > 4 || rate.precision() - rate.scale() > 8) {
            throw new IllegalArgumentException("Проверьте shop.usd-rate");
        }
        this.bag = bag;
        this.products = products;
        this.rate = rate;
    }

    @ModelAttribute
    void common(Model model, HttpServletRequest request) {
        Customer viewer = (Customer) request.getAttribute("viewer");
        String path = request.getRequestURI();
        String query = request.getQueryString();
        model.addAttribute("viewer", viewer);
        model.addAttribute("categories", Category.values());
        model.addAttribute("metals", Metal.values());
        model.addAttribute("money", new Money(bag.getCurrency(), rate));
        model.addAttribute("bagCount", bag.count());
        var selected = viewer == null ? bag.favorites() : viewer.getFavorites();
        model.addAttribute("liked", selected.isEmpty() ? selected : products.visibleIds(selected));
        model.addAttribute("path", path);
        model.addAttribute("here", path + (query == null ? "" : "?" + query));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    String tooLarge(RedirectAttributes flash) {
        flash.addFlashAttribute("errorMessage", "Размер каждого фото не должен превышать 5 МБ.");
        return "redirect:/admin";
    }

    @ExceptionHandler(ShopException.class)
    String invalid(ShopException error, HttpServletRequest request, RedirectAttributes flash) {
        flash.addFlashAttribute("errorMessage", error.getMessage());
        String path = request.getRequestURI();
        if (path.startsWith("/admin/")) return "redirect:/admin";
        if (path.startsWith("/account/")) return "redirect:/account";
        if (path.equals("/register")) return "redirect:/register";
        if (path.equals("/checkout")) return "redirect:/checkout";
        return "redirect:/cart";
    }
}
