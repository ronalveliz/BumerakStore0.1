package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.dto.response.UserResponse;
import com.BumerakStore.Backend.service.StoreAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final StoreAccessService accessService;

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMyProfile() {
        User user = accessService.getCurrentUser();
        return ResponseEntity.ok(new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getNombre(),
                user.getRol().name()
        ));
    }
}