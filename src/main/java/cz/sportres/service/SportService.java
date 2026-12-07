package cz.sportres.service;

import cz.sportres.dto.SportRequest;
import cz.sportres.dto.SportResponse;
import java.util.List;

public interface SportService {

    List<SportResponse> findAll();

    SportResponse findById(Long id);

    SportResponse create(SportRequest request);

    SportResponse update(Long id, SportRequest request);

    void delete(Long id);
}
