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
import java.time.LocalDate;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class DateScalarTest {

  private static final LocalDate DATE = LocalDate.of(2026, 1, 1);
  private static final String TEXT = "2026-01-01";

  private final Coercing<?, ?> coercing = DateScalar.INSTANCE.getCoercing();

  @Test
  void serializeRoundTrips() {
    Object serialized = serialize(DATE);

    assertThat(serialized).isEqualTo(TEXT);
    assertThat(parseValue(serialized)).isEqualTo(DATE);
  }

  @Test
  void parseValueRejectsAMalformedDate() {
    assertThatThrownBy(() -> parseValue("baddata")).isInstanceOf(CoercingParseValueException.class);
  }

  @Test
  void parseLiteralRejectsANonString() {
    assertThatThrownBy(() -> parseLiteral(IntValue.of(20260101)))
        .isInstanceOf(CoercingParseLiteralException.class);
  }

  @Test
  void parseLiteralReadsAValidDate() {
    assertThat(parseLiteral(new StringValue(TEXT))).isEqualTo(DATE);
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
