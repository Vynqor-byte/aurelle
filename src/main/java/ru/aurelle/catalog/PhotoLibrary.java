package ru.aurelle.catalog;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import ru.aurelle.web.ShopException;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

@Component
public class PhotoLibrary implements WebMvcConfigurer {
    private final Path photos;

    public PhotoLibrary(@Value("${shop.local-dir}") String directory) throws IOException {
        photos = directory.isBlank() ? Files.createTempDirectory("aurelle-photos")
                : Path.of(directory, "photos").toAbsolutePath().normalize();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = photos.toUri().toString();
        registry.addResourceHandler("/images/custom/**")
                .addResourceLocations(location.endsWith("/") ? location : location + "/");
    }

    // У старых пользовательских карточек может быть только пара снимков.
    public String extraUrl(String photo, String view) {
        if (!photo.startsWith("custom/")) return "/images/" + photo + "-" + view + ".jpg";
        String file = photo.substring("custom/".length()) + "-" + view + ".png";
        return Files.isRegularFile(photos.resolve(file)) ? "/images/custom/" + file : null;
    }

    public record Upload(MultipartFile main, MultipartFile detail, MultipartFile look, MultipartFile box) {
        public boolean hasFiles() {
            return present(main) || present(detail) || present(look) || present(box);
        }
    }

    private static boolean present(MultipartFile file) {
        return file != null && !file.isEmpty();
    }

    public String upload(Upload images) {
        if (!present(images.main()) || !present(images.detail())) {
            throw new ShopException("Загрузите основное фото и детали.");
        }
        String key = UUID.randomUUID().toString();
        try {
            BufferedImage first = decode(images.main());
            BufferedImage second = decode(images.detail());
            BufferedImage look = present(images.look()) ? decode(images.look()) : null;
            BufferedImage box = present(images.box()) ? decode(images.box()) : null;
            Files.createDirectories(photos);
            ImageIO.write(first, "png", photos.resolve(key + ".png").toFile());
            ImageIO.write(second, "png", photos.resolve(key + "-detail.png").toFile());
            if (look != null) ImageIO.write(look, "png", photos.resolve(key + "-look.png").toFile());
            if (box != null) ImageIO.write(box, "png", photos.resolve(key + "-box.png").toFile());
            return "custom/" + key;
        } catch (IOException e) {
            throw new ShopException("Не удалось сохранить снимки. Проверьте формат и доступ к папке photos.");
        }
    }

    private BufferedImage decode(MultipartFile file) throws IOException {
        try (var stream = file.getInputStream(); var input = new MemoryCacheImageInputStream(stream)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new ShopException("Проверьте формат фото. Допустимы PNG и JPEG.");
            var reader = readers.next();
            try {
                reader.setInput(input);
                int width = reader.getWidth(0);
                if (!Set.of("PNG", "JPEG").contains(reader.getFormatName().toUpperCase())
                        || width != reader.getHeight(0) || width < 300 || width > 2400) {
                    throw new ShopException("Нужны квадратные снимки PNG или JPEG со стороной от 300 до 2400 пикселей.");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }
}
