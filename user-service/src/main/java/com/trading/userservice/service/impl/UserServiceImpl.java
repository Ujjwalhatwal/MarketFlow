package com.trading.userservice.service.impl;

import com.trading.userservice.dto.AuthResponse;
import com.trading.userservice.dto.LoginRequest;
import com.trading.userservice.dto.RegisterRequest;
import com.trading.userservice.dto.UserResponse;
import com.trading.userservice.entity.User;
import com.trading.userservice.repository.UserRepository;
import com.trading.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;
    private final KafkaTemplate<String , Object> kafkaTemplate;

    private final static String USER_REGISTERED_TOPIC = "user.registered";

    @Override
    public AuthResponse registerUser(RegisterRequest request) {
        log.info("Registering user with email: {}", request.getEmail());

        if(userRepository.existsByEmail(request.getEmail())){
            throw new RuntimeException(
                    String.format("User with email %s already exists", request.getEmail())
            );
        }
        User user = new User();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setWalletBalance(
                request.getInitialDeposit() != null ?
                        request.getInitialDeposit() : BigDecimal.valueOf(10000)
        );

        User savedUser = userRepository.save(user);
        log.info("User registered successfully with id: {}", savedUser.getId());

        // Publish user registered event to Kafka
        Map<String, Object> userRegisteredEvent = new HashMap<>();
        userRegisteredEvent.put("userId", savedUser.getId());
        userRegisteredEvent.put("email", savedUser.getEmail());
        userRegisteredEvent.put("firstName", savedUser.getFirstName());
        userRegisteredEvent.put("lastName", savedUser.getLastName());
        userRegisteredEvent.put("walletBalance", savedUser.getWalletBalance());

        kafkaTemplate.send(USER_REGISTERED_TOPIC,savedUser.getId(), userRegisteredEvent);

        String token = authService.generateAccessToken(savedUser.getId(), savedUser.getEmail());
        String refreshToken =  authService.generateRefreshToken(savedUser.getId());

        return buildAuthResponse(savedUser, token, refreshToken);
    }


    private AuthResponse buildAuthResponse(User savedUser, String token, String refreshToken) {
        AuthResponse response = new AuthResponse();
        response.setUserId(savedUser.getId());
        response.setEmail(savedUser.getEmail());
        response.setFirstName(savedUser.getFirstName());
        response.setLastName(savedUser.getLastName());
        response.setWalletBalance(savedUser.getWalletBalance());
        response.setCreatedAt(savedUser.getCreatedAt());
        response.setAccessToken(token);
        response.setRefreshToken(refreshToken);
        return response;
    }

    @Override
    public AuthResponse loginUser(LoginRequest request) {
        log.info("Login attempt with email: {}", request.getEmail());
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("User Not Found with email: " + request.getEmail()));

        if(!passwordEncoder.matches(request.getPassword(), user.getPassword())){
            throw new RuntimeException("Invalid password");
        }

        log.info("User logged in successfully with id: {}", user.getId());

        String token = authService.generateAccessToken(user.getId(), user.getEmail());
        String refreshToken = authService.generateRefreshToken(user.getId());

        return buildAuthResponse(user, token, refreshToken);
    }

    @Override
    public UserResponse getUserById(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User Not Found with id: " + userId));
        log.info("Retrieved user with id: {}", userId);
        return buildUserResponse(user);
    }

    private UserResponse buildUserResponse(User user) {
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setEmail(user.getEmail());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setWalletBalance(user.getWalletBalance());
        response.setStatus(user.getStatus());
        response.setCreatedAt(user.getCreatedAt());
        return response;
    }

    @Override
    public UserResponse addFunds(String userId, BigDecimal amount) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User Not Found with id: " + userId));
        user.setWalletBalance(user.getWalletBalance().add(amount));
        User updatedUser = userRepository.save(user);
        log.info("Added {} to user {}. New balance: {}", amount, userId, updatedUser.getWalletBalance());
        return buildUserResponse(updatedUser);
    }

    @Override
    public UserResponse deductFunds(String userId, BigDecimal amount) {
       User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User Not Found with id: " + userId));
        if(user.getWalletBalance().compareTo(amount) < 0){
            throw new RuntimeException("Insufficient funds");
        }
        user.setWalletBalance(user.getWalletBalance().subtract(amount));
        User updatedUser = userRepository.save(user);
        log.info("Deducted {} from user {}. New balance: {}", amount, userId, updatedUser.getWalletBalance());
        return buildUserResponse(updatedUser);
    }

    @Override
    public UserResponse creditFunds(String userId, BigDecimal amount) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User Not Found with id: " + userId));
        user.setWalletBalance(user.getWalletBalance().add(amount));
        User updatedUser = userRepository.save(user);
        log.info("Credited {} to user {}. New balance: {}", amount, userId, updatedUser.getWalletBalance());
        return buildUserResponse(updatedUser);
    }
}
