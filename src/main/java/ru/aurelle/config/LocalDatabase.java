package ru.aurelle.config;

import com.zaxxer.hikari.HikariDataSource;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Configuration
@Profile("!external")
public class LocalDatabase {
    @Bean(destroyMethod = "close")
    EmbeddedPostgres postgres(@Value("${shop.local-dir}") String directory) throws IOException {
        var builder = EmbeddedPostgres.builder()
                .setServerConfig("listen_addresses", "127.0.0.1")
                .setLocaleConfig("locale", "C");
        Path password;
        if (directory.isBlank()) {
            password = Files.createTempFile("aurelle-", ".pw");
            Files.writeString(password, UUID.randomUUID().toString());
            password.toFile().deleteOnExit();
        } else {
            Path data = Path.of(directory, "postgres").toAbsolutePath().normalize();
            Files.createDirectories(data);
            password = data.resolveSibling("database.pw");
            if (Files.notExists(password)) {
                Files.writeString(password, UUID.randomUUID().toString(), StandardOpenOption.CREATE_NEW);
            }
            builder.setCleanDataDirectory(false).setDataDirectory(data)
                    .setDataDirectoryCustomizer(folder -> stopOrphan(folder.toPath()))
                    .setServerConfig("fsync", "on").setServerConfig("synchronous_commit", "on");
        }

        // Параметры initdb. Секрет создаётся один раз и остаётся вне репозитория.
        return builder.setLocaleConfig("auth-host", "scram-sha-256")
                .setLocaleConfig("pwfile", password.toString())
                .setConnectConfig("password", Files.readString(password).strip())
                .start();
    }

    // Zonky вызывает этот метод только после исключительной блокировки каталога базы.
    // После принудительной остановки JVM дочерний postgres.exe иногда продолжает работать.
    private void stopOrphan(Path data) {
        Path pidFile = data.resolve("postmaster.pid");
        if (!Files.isRegularFile(pidFile)) return;
        try {
            // Служебный файл пишет нативный PostgreSQL. В русской Windows путь может быть в CP1251.
            Charset encoding = Charset.forName(System.getProperty("native.encoding", "UTF-8"));
            var lines = Files.readAllLines(pidFile, encoding);
            if (lines.size() < 2 || !Files.isSameFile(data, Path.of(lines.get(1)))) return;
            var executable = ProcessHandle.of(Long.parseLong(lines.getFirst().strip()))
                    .flatMap(handle -> handle.info().command()).map(Path::of);
            if (executable.isEmpty()) return;
            Path server = executable.get();
            Path home = Path.of(System.getProperty("java.io.tmpdir"), "embedded-pg").toAbsolutePath().normalize();
            if (!server.startsWith(home) || !server.endsWith(Path.of("bin", "postgres.exe"))) return;
            Process stop = new ProcessBuilder(server.resolveSibling("pg_ctl.exe").toString(),
                    "stop", "-D", data.toString(), "-m", "fast", "-w", "-t", "20").inheritIO().start();
            if (stop.waitFor() != 0) throw new IOException("Не удалось остановить предыдущий сервер AURELLE.");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    @Bean
    HikariDataSource dataSource(EmbeddedPostgres postgres) {
        HikariDataSource pool = new HikariDataSource();
        System.out.println("PostgreSQL  |  127.0.0.1:" + postgres.getPort());
        pool.setDataSource(postgres.getPostgresDatabase());
        pool.setMaximumPoolSize(6);
        return pool;
    }
}
