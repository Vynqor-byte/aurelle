package ru.aurelle.web;

import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.aurelle.account.AccountService;
import ru.aurelle.account.CustomerRepository;
import ru.aurelle.catalog.*;
import ru.aurelle.checkout.*;

import java.util.Map;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final ProductRepository products;
    private final CatalogService catalog;
    private final StockReport report;
    private final OrderService orderService;
    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final AccountService accounts;

    public AdminController(ProductRepository products, CatalogService catalog, OrderService orderService,
                           OrderRepository orders, CustomerRepository customers, AccountService accounts, StockReport report) {
        this.report = report;
        this.products = products;
        this.catalog = catalog;
        this.orderService = orderService;
        this.orders = orders;
        this.customers = customers;
        this.accounts = accounts;
    }

    @GetMapping
    String admin(@RequestParam(defaultValue = "products") String tab, Model model) {
        model.addAttribute("tab", tab);
        switch (tab) {
            case "inventory" -> {
                var rows = report.rows();
                model.addAttribute("rows", rows);
                model.addAttribute("units", rows.stream().mapToLong(StockReport.Row::units).sum());
            }
            case "orders" -> model.addAttribute("orders", orders.findAllByOrderByIdDesc());
            case "users" -> model.addAttribute("customers", customers.findAll(Sort.by("id")));
            default -> model.addAttribute("items", products.findAll(Sort.by("id").descending()));
        }
        return "admin";
    }

    @GetMapping("/product")
    String edit(@RequestParam(required = false) Long id, Model model) {
        Product product = id == null ? new Product() : products.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("p", product);
        var photos = new java.util.ArrayList<>(catalog.photos());
        if (id != null && !photos.contains(product.getPhoto())) photos.addFirst(product.getPhoto());
        model.addAttribute("photos", photos);
        return "editor";
    }

    @PostMapping("/product")
    String save(@Valid ProductForm form, BindingResult errors, @RequestParam(required = false) Long id,
                @RequestParam(defaultValue = "") String photo, @RequestParam Map<String,String> params,
                @RequestParam MultipartFile mainImage, @RequestParam MultipartFile detailImage,
                @RequestParam(required = false) MultipartFile lookImage,
                @RequestParam(required = false) MultipartFile boxImage,
                RedirectAttributes flash) {
        if (errors.hasErrors()) throw new ShopException("Проверьте поля карточки, цену и скидку.");
        var images = new PhotoLibrary.Upload(mainImage, detailImage, lookImage, boxImage);
        catalog.save(id, form, photo, params, images);
        flash.addFlashAttribute("message", "Карточка сохранена");
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}")
    String toggle(@PathVariable long id, RedirectAttributes flash) {
        accounts.toggleAccess(id);
        flash.addFlashAttribute("message", "Доступ обновлён");
        return "redirect:/admin?tab=users";
    }

    @PostMapping("/orders/{id}")
    String status(@PathVariable long id, @RequestParam OrderStatus status, RedirectAttributes flash) {
        orderService.changeStatus(id, status, null);
        flash.addFlashAttribute("message", "Статус заказа обновлён");
        return "redirect:/admin?tab=orders";
    }
}
