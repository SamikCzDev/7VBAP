package cz.sportres.filter;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/**
 * Translates a textual filter into a JPA {@link Specification}. Field names, operators and
 * values are checked while the specification is built, so an invalid filter fails before any
 * query is executed.
 */
@Component
public class FilterSpecificationFactory {

    private static final char LIKE_ESCAPE = '\\';

    public <T> Specification<T> create(String filter, FilterableFields fields) {
        if (filter == null || filter.isBlank()) {
            return (root, query, builder) -> builder.conjunction();
        }
        return toSpecification(FilterParser.parse(filter), fields);
    }

    private <T> Specification<T> toSpecification(FilterNode node, FilterableFields fields) {
        return switch (node) {
            case FilterNode.And and -> this.<T>toSpecification(and.left(), fields)
                    .and(toSpecification(and.right(), fields));
            case FilterNode.Or or -> this.<T>toSpecification(or.left(), fields)
                    .or(toSpecification(or.right(), fields));
            case FilterNode.Comparison comparison -> toSpecification(comparison, fields);
        };
    }

    private <T> Specification<T> toSpecification(FilterNode.Comparison comparison, FilterableFields fields) {
        FilterField field = fields.get(comparison.field());
        FilterOperator operator = comparison.operator();
        requireCompatible(field, operator);
        List<Object> values = comparison.values().stream()
                .map(value -> FilterValueConverter.convert(value, field))
                .toList();

        if (field.collection()) {
            return (root, query, builder) -> collectionContains(root, query, builder, field, values.getFirst());
        }
        return (root, query, builder) -> compare(resolve(root, field.path()), operator, values, builder);
    }

    private static void requireCompatible(FilterField field, FilterOperator operator) {
        boolean compatible;
        if (field.collection() || operator == FilterOperator.CV) {
            compatible = field.collection() && operator == FilterOperator.CV;
        } else if (operator.isTextSearch()) {
            compatible = field.type() == String.class;
        } else if (operator.isOrdering()) {
            compatible = field.type() != Boolean.class && !field.type().isEnum();
        } else {
            compatible = true;
        }
        if (!compatible) {
            throw new InvalidFilterException(
                    "Operator '" + operator.symbol() + "' cannot be used with field '" + field.name() + "'");
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Predicate compare(Path<?> path, FilterOperator operator, List<Object> values,
                                     CriteriaBuilder builder) {
        Object value = values.getFirst();
        Expression<Comparable> comparablePath = (Expression<Comparable>) path;
        return switch (operator) {
            case EQ -> builder.equal(path, value);
            case NE -> builder.notEqual(path, value);
            case GT -> builder.greaterThan(comparablePath, (Comparable) value);
            case GE -> builder.greaterThanOrEqualTo(comparablePath, (Comparable) value);
            case LT -> builder.lessThan(comparablePath, (Comparable) value);
            case LE -> builder.lessThanOrEqualTo(comparablePath, (Comparable) value);
            case IN -> path.in(values);
            case CT -> like(path, "%" + escapeLike(value) + "%", builder);
            case SW -> like(path, escapeLike(value) + "%", builder);
            case CV -> throw new IllegalStateException("The cv operator is evaluated against a collection");
        };
    }

    /** An {@code EXISTS} subquery: it does not duplicate result rows and works inside OR as well. */
    private static <T> Predicate collectionContains(Root<T> root, CriteriaQuery<?> query,
                                                    CriteriaBuilder builder, FilterField field, Object value) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<T> correlatedRoot = subquery.correlate(root);
        From<?, ?> elements = correlatedRoot.join(field.path().getFirst());
        Path<?> attribute = resolve(elements, field.path().subList(1, field.path().size()));
        subquery.select(builder.literal(1)).where(builder.equal(attribute, value));
        return builder.exists(subquery);
    }

    private static Path<?> resolve(Path<?> start, List<String> path) {
        Path<?> current = start;
        for (String attribute : path) {
            current = current.get(attribute);
        }
        return current;
    }

    @SuppressWarnings("unchecked")
    private static Predicate like(Path<?> path, String pattern, CriteriaBuilder builder) {
        return builder.like(builder.lower((Path<String>) path), pattern.toLowerCase(), LIKE_ESCAPE);
    }

    private static String escapeLike(Object value) {
        return value.toString()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
