package ru.aurelle.catalog;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.aurelle.web.ShopException;

import java.util.*;

@Service
public class CatalogService {
    private final ProductRepository products;
    private final List<String> photos;
    private final PhotoLibrary library;

    public CatalogService(ProductRepository products, PhotoLibrary library) {
        this.library = library;
        this.products = products;
        photos = Arrays.stream(Category.values())
                .flatMap(category -> java.util.stream.IntStream.rangeClosed(1, 6)
                        .mapToObj(n -> category.name().toLowerCase(Locale.ROOT) + "-" + n)).toList();
    }

    public List<String> photos() { return photos; }

    @Transactional
    public void save(Long id, ProductForm form, String photo, Map<String,String> params,
                     PhotoLibrary.Upload images) {
        Product item = id == null ? new Product() : products.lockById(id)
                .orElseThrow(() -> new ShopException("Товар не найден."));
        if (id != null && item.getVersion() != form.version()) {
            throw new ShopException("Остатки или данные изменились. Откройте карточку заново.");
        }
        // Категория определяет набор размеров. Он должен оставаться доступным при возврате заказа.
        if (id != null && item.getCategory() != form.category()) {
            throw new ShopException("Для другой категории создайте новый товар.");
        }
        Map<String,Integer> stock = new HashMap<>();
        for (String size : form.category().getSizes()) {
            String value = params.get("stock-" + size);
            if (value == null || !value.matches("[0-9]{1,6}")) {
                throw new ShopException("Остаток по каждому размеру должен быть от 0 до 999999.");
            }
            stock.put(size, Integer.parseInt(value));
        }
        if (images.hasFiles()) {
            photo = library.upload(images);
        } else if (photo.isBlank() || (!photos.contains(photo) && !photo.equals(item.getPhoto()))) {
            throw new ShopException("Выберите фотографию из каталога или загрузите два снимка.");
        }
        item.edit(form, photo, stock);
        products.save(item);
    }
}
