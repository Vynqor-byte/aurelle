package ru.aurelle.account;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.aurelle.checkout.OrderRepository;
import ru.aurelle.checkout.OrderService;
import ru.aurelle.checkout.OrderStatus;
import ru.aurelle.web.ShopException;

@Controller
public class AccountController {
    private final AccountService accounts;
    private final OrderRepository orders;
    private final OrderService orderService;

    public AccountController(AccountService accounts, OrderRepository orders, OrderService orderService) {
        this.accounts = accounts;
        this.orders = orders;
        this.orderService = orderService;
    }

    @GetMapping({"/login", "/register"})
    String login(@RequestAttribute(required = false) Customer viewer) {
        return viewer == null ? "login" : "redirect:/account";
    }

    public record Registration(@NotBlank @Size(max = 70) String name,
                               @NotBlank @Email @Size(max = 160) String email,
                               @NotBlank @Size(min = 8, max = 72) String password) {}

    @PostMapping("/register")
    String register(@Valid Registration form, BindingResult errors, RedirectAttributes flash) {
        if (errors.hasErrors()) throw new ShopException("Проверьте имя, почту и пароль (от 8 символов).");
        try {
            accounts.register(form.name(), form.email(), form.password());
        } catch (DataIntegrityViolationException e) {
            throw new ShopException("Этот адрес уже занят.");
        }
        flash.addFlashAttribute("message", "Профиль создан. Войдите с новым паролем.");
        return "redirect:/login";
    }

    @GetMapping("/account")
    String profile(@RequestAttribute Customer viewer, Model model) {
        model.addAttribute("orders", orders.findByCustomerIdOrderByIdDesc(viewer.getId()));
        return "account";
    }

    @PostMapping("/account/name")
    String rename(@RequestAttribute Customer viewer, @RequestParam String name, RedirectAttributes flash) {
        accounts.changeName(viewer.getEmail(), name);
        flash.addFlashAttribute("message", "Имя сохранено");
        return "redirect:/account";
    }

    @PostMapping("/account/orders/{id}/cancel")
    String cancel(@RequestAttribute Customer viewer, @PathVariable long id, RedirectAttributes flash) {
        orderService.changeStatus(id, OrderStatus.CANCELLED, viewer.getId());
        flash.addFlashAttribute("message", "Заказ отменён. Учебный платёж аннулирован.");
        return "redirect:/account";
    }
}
