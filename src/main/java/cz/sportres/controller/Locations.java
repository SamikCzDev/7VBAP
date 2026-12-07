package cz.sportres.controller;

import java.net.URI;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Sestavuje hlavičku Location pro odpovědi 201 Created. */
final class Locations {

    private Locations() {
    }

    /** Adresa nově vytvořeného záznamu: URL aktuálního požadavku doplněná o jeho id. */
    static URI ofCreated(Long id) {
        return ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(id).toUri();
    }
}
