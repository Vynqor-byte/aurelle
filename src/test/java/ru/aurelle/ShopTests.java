package ru.aurelle;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.core.io.ClassPathResource;
import ru.aurelle.catalog.StockReport;

import static org.assertj.core.api.Assertions.assertThat;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(properties = "shop.local-dir=")
@AutoConfigureMockMvc
class ShopTests {
    @Autowired JdbcTemplate db;
    @Autowired StockReport report;

    @Test
    void inventoryGroupsSizesAndModelsSeparately() {
        var rows = report.rows();
        assertThat(rows).hasSize(6);
        assertThat(rows.stream().mapToLong(StockReport.Row::models).sum()).isEqualTo(36);
        assertThat(rows.stream().mapToLong(StockReport.Row::variants).sum()).isEqualTo(114);
        assertThat(rows.stream().mapToLong(StockReport.Row::units).sum()).isEqualTo(627);
    }

    @Test
    void initialDatasetMatchesCatalog() {
        assertThat(db.queryForObject("select count(*) from products", Integer.class)).isEqualTo(36);
        assertThat(db.queryForObject("select count(*) from stock", Integer.class)).isEqualTo(114);
        assertThat(db.queryForObject("select count(distinct category) from products", Integer.class)).isEqualTo(6);
        for (String photo : db.queryForList("select photo from products", String.class)) {
            for (String suffix : new String[]{".png", "-detail.png", "-look.jpg", "-box.jpg"}) {
                var image = new ClassPathResource("static/images/" + photo + suffix);
                assertThat(image.exists()).as(image.getPath()).isTrue();
            }
        }
    }

    @Test
    void localDatabaseIsPostgres() {
        assertThat(db.queryForObject("select version()", String.class)).startsWith("PostgreSQL 17");
        assertThat(db.queryForObject("show listen_addresses", String.class)).isEqualTo("127.0.0.1");
        assertThat(db.queryForList("select distinct auth_method from pg_hba_file_rules where type = 'host'",
                String.class)).containsOnly("scram-sha-256");
    }
}
