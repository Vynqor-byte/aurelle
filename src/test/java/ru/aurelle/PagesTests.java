package ru.aurelle;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(properties = "shop.local-dir=")
@AutoConfigureMockMvc
class PagesTests {
    @Autowired MockMvc mvc;

    @Test
    void publicPages() throws Exception {
        mvc.perform(get("/products/1")).andExpect(status().isOk())
                .andExpect(content().string(containsString("src=\"/images/rings-1-look.jpg\"")))
                .andExpect(content().string(containsString("src=\"/images/rings-1-box.jpg\"")));
        mvc.perform(get("/catalog?category=RINGS")).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-look=\"/images/rings-6-look.jpg\"")));
        for (String path : List.of("/", "/catalog", "/catalog?category=RINGS", "/catalog?sale=true",
                "/favorites", "/products/19", "/products/8", "/about", "/sizes", "/delivery",
                "/contacts", "/login", "/register", "/cart", "/suggest?q=gold")) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    void adminPages() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/login").session(session).with(csrf())
                .param("username", "admin@aurelle.test").param("password", "DemoAdmin!26"))
                .andExpect(redirectedUrl("/account"));
        for (String path : List.of("/account", "/admin", "/admin?tab=users", "/admin?tab=inventory", "/admin?tab=orders",
                "/admin/product", "/admin/product?id=1", "/products/1")) {
            mvc.perform(get(path).session(session)).andExpect(status().isOk());
        }
    }
}
