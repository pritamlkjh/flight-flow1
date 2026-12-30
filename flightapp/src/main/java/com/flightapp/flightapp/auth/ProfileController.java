package com.flightapp.flightapp.auth;

import com.flightapp.flightapp.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ProfileController {
    private final AuthService authService;

    @GetMapping("/profile/me")
    public AuthDtos.UserDto me(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.getProfile(principal.id());
    }

    @GetMapping("/preferences")
    public AuthDtos.PreferencesDto getPreferences(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.getPreferences(principal.id());
    }

    @PutMapping("/preferences")
    public AuthDtos.PreferencesDto updatePreferences(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody AuthDtos.PreferencesRequest req
    ) {
        return authService.savePreferences(principal.id(), req);
    }

    @GetMapping("/travelers")
    public List<SavedTraveler> listTravelers(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.getSavedTravelers(principal.id());
    }

    @PostMapping("/travelers")
    @ResponseStatus(HttpStatus.CREATED)
    public SavedTraveler addTraveler(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody AuthDtos.SavedTravelerRequest req
    ) {
        return authService.addSavedTraveler(principal.id(), req);
    }

    @DeleteMapping("/travelers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTraveler(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        authService.deleteSavedTraveler(principal.id(), id);
    }
}
