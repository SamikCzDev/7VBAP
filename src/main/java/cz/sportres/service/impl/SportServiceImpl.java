package cz.sportres.service.impl;

import cz.sportres.domain.Sport;
import cz.sportres.dto.SportRequest;
import cz.sportres.dto.SportResponse;
import cz.sportres.exception.ConflictException;
import cz.sportres.exception.ResourceNotFoundException;
import cz.sportres.mapper.SportMapper;
import cz.sportres.repository.SportRepository;
import cz.sportres.repository.VenueRepository;
import cz.sportres.service.SportService;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SportServiceImpl implements SportService {

    private final SportRepository sportRepository;
    private final VenueRepository venueRepository;
    private final SportMapper sportMapper;

    public SportServiceImpl(SportRepository sportRepository, VenueRepository venueRepository,
                            SportMapper sportMapper) {
        this.sportRepository = sportRepository;
        this.venueRepository = venueRepository;
        this.sportMapper = sportMapper;
    }

    @Override
    public List<SportResponse> findAll() {
        return sportRepository.findAll(Sort.by("name")).stream().map(sportMapper::toResponse).toList();
    }

    @Override
    public SportResponse findById(Long id) {
        return sportMapper.toResponse(getSport(id));
    }

    @Override
    @Transactional
    public SportResponse create(SportRequest request) {
        String name = request.name().trim();
        if (sportRepository.existsByNameIgnoreCase(name)) {
            throw duplicateName(name);
        }
        return sportMapper.toResponse(sportRepository.save(new Sport(name)));
    }

    @Override
    @Transactional
    public SportResponse update(Long id, SportRequest request) {
        Sport sport = getSport(id);
        String name = request.name().trim();
        if (sportRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw duplicateName(name);
        }
        sport.setName(name);
        return sportMapper.toResponse(sport);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Sport sport = getSport(id);
        if (venueRepository.existsBySportsId(id)) {
            throw new ConflictException("Sport '" + sport.getName() + "' cannot be deleted, it is assigned to a venue");
        }
        sportRepository.delete(sport);
    }

    private Sport getSport(Long id) {
        return sportRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Sport", id));
    }

    private static ConflictException duplicateName(String name) {
        return new ConflictException("Sport named '" + name + "' already exists");
    }
}
