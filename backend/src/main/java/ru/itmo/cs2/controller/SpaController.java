package ru.itmo.cs2.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

    @GetMapping({"/login", "/register", "/tournaments", "/tournaments/**", "/teams", "/teams/**",
            "/requests", "/players", "/players/**", "/profile"})
    public String index() {
        return "forward:/index.html";
    }
}
