package ru.aurelle;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@SpringBootApplication
public class AurelleApplication {
    public static void main(String[] args) {
        SpringApplication.run(AurelleApplication.class, args);
    }

    @EventListener
    void showAddress(ApplicationReadyEvent event) {
        String port = event.getApplicationContext().getEnvironment().getProperty("local.server.port");
        if (port != null) System.out.println("AURELLE  |  http://127.0.0.1:" + port + "/");
    }
}
