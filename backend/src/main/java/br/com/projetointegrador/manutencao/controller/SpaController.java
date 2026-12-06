package br.com.projetointegrador.manutencao.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {
    @GetMapping({"/computadores", "/manutencoes"})
    public String forwardAngularRoutes() {
        return "forward:/index.html";
    }
}
