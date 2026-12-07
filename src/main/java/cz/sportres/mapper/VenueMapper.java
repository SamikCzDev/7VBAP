package cz.sportres.mapper;

import cz.sportres.domain.Venue;
import cz.sportres.dto.SportResponse;
import cz.sportres.dto.VenueResponse;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class VenueMapper {

    private final SportMapper sportMapper;

    public VenueMapper(SportMapper sportMapper) {
        this.sportMapper = sportMapper;
    }

    public VenueResponse toResponse(Venue venue) {
        List<SportResponse> sports = venue.getSports().stream()
                .map(sportMapper::toResponse)
                .sorted(Comparator.comparing(SportResponse::name))
                .toList();
        return new VenueResponse(venue.getId(), venue.getName(), venue.getAddress(), venue.getCity(),
                venue.getSurface(), venue.isIndoor(), venue.getCapacity(), venue.getHourlyPrice(),
                venue.getOpensAt(), venue.getClosesAt(), sports);
    }
}
