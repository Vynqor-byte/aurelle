package ru.aurelle;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.aurelle.account.CustomerRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(properties = "shop.local-dir=")
@AutoConfigureMockMvc
class AccessTests {
    @Autowired MockMvc mvc;
    @Autowired CustomerRepository customers;

    @Test
    void privatePagesAndCsrf() throws Exception {
        mvc.perform(get("/checkout")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/cart/add").param("id","1").param("size","17"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/products/999999")).andExpect(status().isNotFound());
        var session = new MockHttpSession();
        mvc.perform(post("/login").session(session).with(csrf())
                .param("username","demo@aurelle.test").param("password","DemoUser!26"));
        mvc.perform(get("/admin").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/1").session(session).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/account").session(session)).andExpect(status().isOk());
    }

    @Test
    @Transactional
    void registrationCannotGrantAdminRoleAndPasswordIsHashed() throws Exception {
        var session = new MockHttpSession();
        mvc.perform(post("/favorites/1").session(session).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/register").session(session).with(csrf()).param("email", "Guest@example.test")
                .param("name", "Мария").param("password", "GuestPass1").param("admin", "true"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post("/login").session(session).with(csrf())
                .param("username","guest@example.test").param("password","GuestPass1"))
                .andExpect(redirectedUrl("/account"));
        var user = customers.findByEmail("guest@example.test").orElseThrow();
        assertThat(user.isAdmin()).isFalse();
        assertThat(user.getPasswordHash()).startsWith("$2").doesNotContain("GuestPass1");
        assertThat(user.getFavorites()).containsExactly(1L);
    }

    @Test
    void currencySwitchStaysOnSite() throws Exception {
        mvc.perform(post("/currency").with(csrf()).param("from", "//example.test").param("code", "USD"))
                .andExpect(redirectedUrl("/"));
    }
}
