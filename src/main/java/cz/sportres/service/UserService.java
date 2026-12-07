package cz.sportres.service;

import cz.sportres.dto.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {

    UserResponse findById(Long id);

    Page<UserResponse> findAll(Pageable pageable);
}
