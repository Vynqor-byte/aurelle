package ru.aurelle.catalog;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class StockReport {
    public record Row(Category category, long models, long variants, long soldOut, long units) {}

    private final JdbcTemplate db;
    private final String sql;

    public StockReport(JdbcTemplate db, @Value("classpath:reports/inventory.sql") Resource query) throws IOException {
        this.db = db;
        this.sql = query.getContentAsString(StandardCharsets.UTF_8);
    }

    public List<Row> rows() {
        return db.query(sql, (rs, i) -> new Row(Category.valueOf(rs.getString("category")),
                rs.getLong("models"), rs.getLong("variants"), rs.getLong("sold_out"), rs.getLong("units")));
    }
}
