package com.hisabkitab.backend.user.interfaces;

import com.hisabkitab.backend.shared.response.ApiResponse;
import com.hisabkitab.backend.user.application.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
@RestController
@RequiredArgsConstructor
@RequestMapping("/users")
public class UserController {
    final  private AuthService authService;
    @GetMapping("/search/users")
    public ResponseEntity<ApiResponse<List<MembershipSearchResponse>>> getAllUsersBySearch(@RequestParam String text, @RequestParam(required = false) Long organizationId) {
        return ResponseEntity.ok(authService.searchMembers(organizationId,text));
    }
}
