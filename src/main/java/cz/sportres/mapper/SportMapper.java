package cz.sportres.mapper;

import cz.sportres.domain.Sport;
import cz.sportres.dto.SportResponse;
import org.springframework.stereotype.Component;

@Component
public class SportMapper {

    public SportResponse toResponse(Sport sport) {
        return new SportResponse(sport.getId(), sport.getName());
    }
}
