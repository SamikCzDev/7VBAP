package cz.sportres.service.impl;

import cz.sportres.domain.AppUser;
import cz.sportres.domain.Role;
import cz.sportres.dto.AuthResponse;
import cz.sportres.dto.LoginRequest;
import cz.sportres.dto.RegisterRequest;
import cz.sportres.exception.ConflictException;
import cz.sportres.exception.InvalidCredentialsException;
import cz.sportres.mapper.UserMapper;
import cz.sportres.repository.UserRepository;
import cz.sportres.security.IssuedToken;
import cz.sportres.security.JwtTokenService;
import cz.sportres.service.AuthService;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokenService;
    private final UserMapper userMapper;

    public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           JwtTokenService tokenService, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("A user with e-mail " + email + " already exists");
        }
        AppUser user = userRepository.save(new AppUser(
                email, passwordEncoder.encode(request.password()), request.fullName().trim(), Role.USER));
        return toAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        AppUser user = userRepository.findByEmail(normalizeEmail(request.email()))
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return toAuthResponse(user);
    }

    private AuthResponse toAuthResponse(AppUser user) {
        IssuedToken token = tokenService.issue(user);
        return new AuthResponse(token.value(), TOKEN_TYPE, token.expiresAt(), userMapper.toResponse(user));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
