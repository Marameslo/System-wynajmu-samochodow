package com.example.demo.servise;

import com.example.demo.Models.UserModel;
import com.example.demo.dto.AuthResponse;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.JwtUtils; 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserServise {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils; 

    public String registerUser(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("User with this email already exists!");
        }

        UserModel user = new UserModel();
        user.setName(request.getName());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");

        userRepository.save(user);
        return "User successfully registered";
    }

    // Authenticate a user and generate a JWT token upon successful login
    public AuthResponse loginUser(LoginRequest request) {
        UserModel user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found!"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid password!");
        }

        String role = user.getRole();
        if (role == null || role.isBlank()) {
            role = "USER";
        } else if (role.startsWith("ROLE_")) {
            role = role.substring("ROLE_".length());
        }
        String token = jwtUtils.generateToken(user.getEmail(), role);
        return new AuthResponse(token, role);
            
    }


}