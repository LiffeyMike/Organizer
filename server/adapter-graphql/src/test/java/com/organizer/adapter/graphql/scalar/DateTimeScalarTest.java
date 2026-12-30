package com.organizer.adapter.graphql.scalar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.IntValue;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.schema.Coercing;
import graphql.schema.CoercingParseLiteralException;
import graphql.schema.CoercingParseValueException;
import java.time.Instant;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class DateTimeScalarTest {

  private static final Instant TIMESTAMP = Instant.parse("2026-01-01T09:00:00Z");
  private static final String TEXT = "2026-01-01T09:00:00Z";

  private final Coercing<?, ?> coercing = DateTimeScalar.INSTANCE.getCoercing();

  @Test
  void serializeRoundTrips() {
    Object serialized = serialize(TIMESTAMP);

    assertThat(serialized).isEqualTo(TEXT);
    assertThat(parseValue(serialized)).isEqualTo(TIMESTAMP);
  }

  @Test
  void parseValueRejectsAMalformedTimestamp() {
    assertThatThrownBy(() -> parseValue("notatimestamp"))
        .isInstanceOf(CoercingParseValueException.class);
  }

  @Test
  void parseLiteralRejectsANonString() {
    assertThatThrownBy(() -> parseLiteral(IntValue.of(20260101)))
        .isInstanceOf(CoercingParseLiteralException.class);
  }

  @Test
  void parseLiteralReadsAValidTimestamp() {
    assertThat(parseLiteral(new StringValue(TEXT))).isEqualTo(TIMESTAMP);
  }

  @Test
  void parseValueConvertsAnOffsetToUTC() {
    assertThat(parseValue("2026-01-01T10:00:00+01:00")).isEqualTo(TIMESTAMP);
  }

  private Object serialize(Object value) {
    return coercing.serialize(value, GraphQLContext.getDefault(), Locale.ROOT);
  }

  private Object parseValue(Object input) {
    return coercing.parseValue(input, GraphQLContext.getDefault(), Locale.ROOT);
  }

  private Object parseLiteral(Value<?> input) {
    return coercing.parseLiteral(
        input, CoercedVariables.emptyVariables(), GraphQLContext.getDefault(), Locale.ROOT);
  }
}
