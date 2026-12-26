package ru.aurelle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockMultipartFile;
import ru.aurelle.catalog.PhotoLibrary;
import ru.aurelle.catalog.PhotoLibrary.Upload;
import ru.aurelle.web.ShopException;

import java.io.IOException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;

class PhotoTests {
    @TempDir Path temp;

    @Test
    void galleryUsesGeneratedNamesAndValidatesContents() throws IOException {
        PhotoLibrary library = new PhotoLibrary(temp.toString());
        var photo = new MockMultipartFile("main","jewel.png","image/png",
                new ClassPathResource("static/images/rings-2.png").getContentAsByteArray());
        var invalid = new MockMultipartFile("detail","detail.png","image/png","example".getBytes());
        assertThatThrownBy(() -> library.upload(new Upload(photo, invalid, null, null))).isInstanceOf(ShopException.class);
        assertThatThrownBy(() -> library.upload(new Upload(photo, photo, invalid, null))).isInstanceOf(ShopException.class);
        assertThatThrownBy(() -> library.upload(new Upload(null, null, photo, photo))).isInstanceOf(ShopException.class);
        String pair = library.upload(new Upload(photo, photo, null, null));
        assertThat(library.extraUrl(pair, "look")).isNull();
        assertThat(library.extraUrl(pair, "box")).isNull();
        String key = pair.substring("custom/".length());
        assertThat(temp.resolve("photos").resolve(key + ".png")).isRegularFile();
        assertThat(temp.resolve("photos").resolve(key + "-detail.png")).isRegularFile();
        String full = library.upload(new Upload(photo, photo, photo, photo));
        assertThat(library.extraUrl(full, "look")).isEqualTo("/images/" + full + "-look.png");
        assertThat(library.extraUrl(full, "box")).isEqualTo("/images/" + full + "-box.png");
        assertThat(library.extraUrl("rings-1", "look")).isEqualTo("/images/rings-1-look.jpg");
    }
}
