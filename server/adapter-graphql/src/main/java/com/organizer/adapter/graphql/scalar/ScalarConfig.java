package com.organizer.adapter.graphql.scalar;

import graphql.schema.idl.RuntimeWiring;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;
import org.springframework.stereotype.Component;

@Component
class ScalarConfig implements RuntimeWiringConfigurer {

  @Override
  public void configure(RuntimeWiring.Builder builder) {
    builder.scalar(DateScalar.INSTANCE).scalar(DateTimeScalar.INSTANCE);
  }
}
