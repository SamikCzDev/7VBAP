package cz.sportres.filter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;

/** Converts a textual filter value to the type of the entity attribute. */
final class FilterValueConverter {

    private static final Map<Class<?>, Function<String, Object>> CONVERTERS = Map.of(
            String.class, value -> value,
            Integer.class, Integer::valueOf,
            Long.class, Long::valueOf,
            BigDecimal.class, BigDecimal::new,
            Boolean.class, FilterValueConverter::toBoolean,
            LocalDate.class, LocalDate::parse,
            LocalTime.class, LocalTime::parse,
            LocalDateTime.class, LocalDateTime::parse);

    private FilterValueConverter() {
    }

    static Object convert(String value, FilterField field) {
        try {
            if (field.type().isEnum()) {
                return toEnum(value, field.type());
            }
            Function<String, Object> converter = CONVERTERS.get(field.type());
            if (converter == null) {
                throw new IllegalStateException("Unsupported field type " + field.type().getName());
            }
            return converter.apply(value);
        } catch (IllegalArgumentException | java.time.DateTimeException exception) {
            throw new InvalidFilterException("Value '" + value + "' is not valid for field '"
                    + field.name() + "' (" + describe(field.type()) + ")");
        }
    }

    private static Object toBoolean(String value) {
        if (value.equalsIgnoreCase("true")) {
            return Boolean.TRUE;
        }
        if (value.equalsIgnoreCase("false")) {
            return Boolean.FALSE;
        }
        throw new IllegalArgumentException(value);
    }

    private static Object toEnum(String value, Class<?> enumType) {
        return Arrays.stream(enumType.getEnumConstants())
                .filter(constant -> ((Enum<?>) constant).name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(value));
    }

    private static String describe(Class<?> type) {
        if (type.isEnum()) {
            return "allowed values: " + Arrays.toString(type.getEnumConstants());
        }
        return "expected type: " + type.getSimpleName();
    }
}
