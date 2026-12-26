package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.dto.request.ChangePasswordRequest;
import com.BumerakStore.Backend.dto.response.UserResponse;
import com.BumerakStore.Backend.service.AuthService;
import com.BumerakStore.Backend.service.StoreAccessService;
import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final StoreAccessService accessService;
    private final AuthService authService;

    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(Principal principal, @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(principal.getName(), request);
        return ResponseEntity.noContent().build();
    }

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
