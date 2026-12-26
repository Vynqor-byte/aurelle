package ru.aurelle.account;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.aurelle.web.ShopException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

@Service
public class AccountService implements ApplicationRunner {
    private final CustomerRepository customers;
    private final PasswordEncoder passwords;
    @Value("${shop.admin-password}") private String adminPassword;
    @Value("${shop.demo-password}") private String demoPassword;

    public AccountService(CustomerRepository customers, PasswordEncoder passwords) {
        this.customers = customers;
        this.passwords = passwords;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (customers.count() == 0) {
            customers.save(new Customer("admin@aurelle.test", "Администратор", passwords.encode(adminPassword), true));
            customers.save(new Customer("demo@aurelle.test", "Александра", passwords.encode(demoPassword), false));
        }
    }

    @Transactional
    public void register(String name, String email, String password) {
        String login = email.strip().toLowerCase(Locale.ROOT);
        if (customers.findByEmail(login).isPresent()) {
            throw new ShopException("Этот адрес уже зарегистрирован. Войдите в личный кабинет.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ShopException("Пароль слишком длинный. Допустимо до 72 байт в UTF-8.");
        }
        customers.save(new Customer(login, name.strip(), passwords.encode(password), false));
    }

    @Transactional
    public void mergeFavorites(String email, Set<Long> items) {
        customers.findByEmail(email).orElseThrow().getFavorites().addAll(items);
    }

    @Transactional
    public Set<Long> toggleFavorite(String email, long productId) {
        Set<Long> favorites = customers.findByEmail(email).orElseThrow().getFavorites();
        if (!favorites.remove(productId)) favorites.add(productId);
        return Set.copyOf(favorites);
    }

    @Transactional
    public void changeName(String email, String name) {
        if (name.isBlank() || name.length() > 70) throw new ShopException("Проверьте имя.");
        customers.findByEmail(email).orElseThrow().setName(name.strip());
    }

    @Transactional
    public void toggleAccess(long id) {
        Customer user = customers.findById(id).orElseThrow(() -> new ShopException("Пользователь не найден."));
        if (user.isAdmin()) throw new ShopException("Нельзя заблокировать администратора.");
        user.setEnabled(!user.isEnabled());
    }
}
