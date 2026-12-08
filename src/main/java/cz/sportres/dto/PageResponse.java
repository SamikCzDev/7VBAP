package cz.sportres.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/** A page of results with a stable JSON structure independent of the Spring Data internals. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
