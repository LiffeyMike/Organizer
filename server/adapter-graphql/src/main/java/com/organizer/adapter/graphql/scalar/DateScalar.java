package com.organizer.adapter.graphql.scalar;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.schema.Coercing;
import graphql.schema.CoercingParseLiteralException;
import graphql.schema.CoercingParseValueException;
import graphql.schema.CoercingSerializeException;
import graphql.schema.GraphQLScalarType;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** ISO-8601 calendar date, e.g. "2026-01-01" */
final class DateScalar {

  static final GraphQLScalarType INSTANCE =
      GraphQLScalarType.newScalar()
          .name("Date")
          .description("ISO-8601 calendar date, e.g. 2026-12-01")
          .coercing(new DateCoercing())
          .build();

  private DateScalar() {}

  private static final class DateCoercing implements Coercing<LocalDate, String> {

    @Override
    public String serialize(Object value, GraphQLContext context, Locale locale) {
      if (value instanceof LocalDate date) {
        return date.toString();
      }
      throw new CoercingSerializeException("Expected a LocalDate but got a " + value.getClass());
    }

    @Override
    public LocalDate parseValue(Object input, GraphQLContext context, Locale locale) {
      try {
        return LocalDate.parse(input.toString());
      } catch (DateTimeParseException e) {
        throw new CoercingParseValueException("Expected a date like 2026-01-01 but got: " + input);
      }
    }

    @Override
    public LocalDate parseLiteral(
        Value<?> input, CoercedVariables variables, GraphQLContext context, Locale locale) {
      if (input instanceof StringValue string) {
        try {
          return LocalDate.parse(string.getValue());
        } catch (DateTimeParseException e) {
          //  fallthrough
        }
      }
      throw new CoercingParseLiteralException("Expected a date like 2026-01-01");
    }
  }
}
