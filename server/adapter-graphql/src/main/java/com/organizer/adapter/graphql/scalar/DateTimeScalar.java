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
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Locale;

final class DateTimeScalar {

  static final GraphQLScalarType INSTANCE =
      GraphQLScalarType.newScalar()
          .name("DateTime")
          .description(
              "ISO-8601 date and time with an offset, returned in UTC, e.g. 2026-01-01T09:00:00Z")
          .coercing(new DateTimeCoercing())
          .build();

  private DateTimeScalar() {}

  private static final class DateTimeCoercing implements Coercing<Instant, String> {

    @Override
    public String serialize(Object value, GraphQLContext context, Locale locale) {
      if (value instanceof Instant timestamp) {
        return timestamp.toString();
      }
      throw new CoercingSerializeException("Expected a timestamp, got a " + value.getClass());
    }

    @Override
    public Instant parseValue(Object input, GraphQLContext context, Locale locale) {
      try {
        return Instant.parse(input.toString());
      } catch (DateTimeParseException e) {
        throw new CoercingParseValueException(
            "Expected a timestamp like 2026-01-01T09:00:00Z, but got " + input.toString());
      }
    }

    @Override
    public Instant parseLiteral(
        Value<?> input, CoercedVariables variables, GraphQLContext context, Locale locale) {
      if (input instanceof StringValue string) {
        try {
          return Instant.parse(string.getValue());
        } catch (DateTimeParseException e) {
          // fallthrough
        }
      }
      throw new CoercingParseLiteralException("Expected a timestamp like 2026-01-01T09:00:00Z");
    }
  }
}
