package cz.sportres.service;

import cz.sportres.dto.AuthResponse;
import cz.sportres.dto.LoginRequest;
import cz.sportres.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
