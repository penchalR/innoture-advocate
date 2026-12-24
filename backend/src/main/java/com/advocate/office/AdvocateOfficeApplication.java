package com.advocate.office;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// DEF-015: Authentication is JWT-based; disable unintended default in-memory user/password generation.
@SpringBootApplication(exclude = { UserDetailsServiceAutoConfiguration.class })
public class AdvocateOfficeApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdvocateOfficeApplication.class, args);
    }
}
