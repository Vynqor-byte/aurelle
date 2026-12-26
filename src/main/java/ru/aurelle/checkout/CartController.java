package ru.aurelle.checkout;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.WebUtils;
import ru.aurelle.account.Customer;
import ru.aurelle.catalog.ProductRepository;
import ru.aurelle.web.ShopException;

@Controller
public class CartController {
    private final Bag bag;
    private final ProductRepository products;
    private final OrderService orders;

    public CartController(Bag bag, ProductRepository products, OrderService orders) {
        this.bag = bag;
        this.products = products;
        this.orders = orders;
    }

    @GetMapping({"/cart", "/checkout"})
    String cart(Model model) {
        boolean checkout = "/checkout".equals(model.getAttribute("path"));
        Basket basket = orders.preview(bag.snapshot(), (Money) model.getAttribute("money"));
        if (checkout && !basket.ready()) return "redirect:/cart";
        model.addAttribute("basket", basket);
        return "cart";
    }

    @PostMapping("/cart/add")
    String add(@RequestParam long id, @RequestParam String size, HttpSession session, RedirectAttributes flash) {
        synchronized (WebUtils.getSessionMutex(session)) {
            var product = products.findByIdAndVisibleTrue(id)
                    .orElseThrow(() -> new ShopException("Товар снят с продажи."));
            bag.add(product, size);
        }
        flash.addFlashAttribute("message", "Украшение добавлено в корзину");
        return "redirect:/cart";
    }

    @PostMapping("/cart/change")
    String change(@RequestParam long id, @RequestParam String size, @RequestParam int quantity, HttpSession session) {
        synchronized (WebUtils.getSessionMutex(session)) {
            var key = new Bag.Variant(id, size);
            if (bag.snapshot().containsKey(key)) {
                bag.change(products.findById(id).orElseThrow(), key, quantity);
            }
        }
        return "redirect:/cart";
    }

    @PostMapping("/checkout")
    String checkout(@Valid CheckoutForm form, BindingResult errors, @RequestAttribute Customer viewer,
                    HttpSession session, Model model, RedirectAttributes flash) {
        synchronized (WebUtils.getSessionMutex(session)) {
            if (bag.count() == 0) return "redirect:/cart";
            try {
                if (errors.hasErrors()) throw new ShopException("Проверьте имя, телефон и адрес доставки.");
                ShopOrder order = orders.place(viewer.getId(), bag.snapshot(), (Money) model.getAttribute("money"), form);
                bag.clear();
                flash.addFlashAttribute("message", "Спасибо! Заказ №" + order.getId() + " принят.");
                return "redirect:/account";
            } catch (ShopException error) {
                flash.addFlashAttribute("errorMessage", error.getMessage());
                flash.addFlashAttribute("form", form);
                return "redirect:/checkout";
            }
        }
    }
}
