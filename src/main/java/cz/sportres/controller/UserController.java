package cz.sportres.controller;

import cz.sportres.config.OpenApiConfig;
import cz.sportres.dto.PageResponse;
import cz.sportres.dto.UserResponse;
import cz.sportres.security.CurrentUserProvider;
import cz.sportres.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Uživatelé")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class UserController {

    private final UserService userService;
    private final CurrentUserProvider currentUserProvider;

    public UserController(UserService userService, CurrentUserProvider currentUserProvider) {
        this.userService = userService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/me")
    @Operation(summary = "Profil přihlášeného uživatele")
    public UserResponse me() {
        return userService.findById(currentUserProvider.get().id());
    }

    @GetMapping
    @Operation(summary = "Stránkovaný seznam uživatelů (jen ADMIN)")
    public PageResponse<UserResponse> list(@ParameterObject @PageableDefault(sort = "email") Pageable pageable) {
        return PageResponse.from(userService.findAll(pageable));
    }
}
