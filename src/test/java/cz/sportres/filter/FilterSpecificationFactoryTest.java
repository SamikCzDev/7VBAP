package cz.sportres.filter;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cz.sportres.domain.SurfaceType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Ověřuje kontroly, které proběhnou už při sestavení specifikace (bez databáze). */
class FilterSpecificationFactoryTest {

    private static final FilterableFields FIELDS = FilterableFields.builder()
            .field("name", String.class)
            .field("price", BigDecimal.class)
            .field("indoor", Boolean.class)
            .field("surface", SurfaceType.class)
            .collection("sports", "sports.name", String.class)
            .build();

    private final FilterSpecificationFactory factory = new FilterSpecificationFactory();

    @ParameterizedTest
    @ValueSource(strings = {
            "name eq 'Hala'",
            "price ge 100.50 AND price lt 900",
            "indoor eq true",
            "surface in (CLAY, 'GRASS')",
            "surface eq clay",
            "name ct 'hal' OR name sw 'Ten'",
            "sports cv 'Tenis'"
    })
    void acceptsValidFilter(String filter) {
        assertThatCode(() -> factory.create(filter, FIELDS)).doesNotThrowAnyException();
    }

    @Test
    void blankFilterMeansNoRestriction() {
        assertThatCode(() -> factory.create(null, FIELDS)).doesNotThrowAnyException();
        assertThatCode(() -> factory.create("  ", FIELDS)).doesNotThrowAnyException();
    }

    @Test
    void rejectsFieldOutsideWhitelist() {
        assertThatThrownBy(() -> factory.create("passwordHash eq 'x'", FIELDS))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("Neznámé pole 'passwordHash'");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "price gt 'abc'",
            "indoor eq 'yes'",
            "surface eq 'LAVA'"
    })
    void rejectsValueOfWrongType(String filter) {
        assertThatThrownBy(() -> factory.create(filter, FIELDS))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("není platná pro pole");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "price ct '1'",
            "indoor gt true",
            "surface lt CLAY",
            "name cv 'x'",
            "sports eq 'Tenis'"
    })
    void rejectsOperatorIncompatibleWithField(String filter) {
        assertThatThrownBy(() -> factory.create(filter, FIELDS))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("nelze použít s polem");
    }
}
