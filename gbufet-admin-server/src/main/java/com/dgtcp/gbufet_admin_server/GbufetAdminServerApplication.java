package com.dgtcp.gbufet_admin_server;

import de.codecentric.boot.admin.server.config.EnableAdminServer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableAdminServer
public class GbufetAdminServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(GbufetAdminServerApplication.class, args);
    }
}
