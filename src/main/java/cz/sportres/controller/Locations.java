package cz.sportres.controller;

import java.net.URI;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Builds the Location header of 201 Created responses. */
final class Locations {

    private Locations() {
    }

    /** Address of the newly created resource: the current request URL followed by its id. */
    static URI ofCreated(Long id) {
        return ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(id).toUri();
    }
}
