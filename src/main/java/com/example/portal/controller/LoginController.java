package com.example.portal.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    @GetMapping("/login/student")
    public String studentLogin() {
        return "student-login";
    }

    @GetMapping("/login/instructor")
    public String instructorLogin() {
        return "instructor-login";
    }

    @GetMapping("/login/admin")
    public String adminLogin() {
        return "admin-login";
    }
}
