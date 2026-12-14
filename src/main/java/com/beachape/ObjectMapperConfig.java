package com.beachape;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_ABSENT;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.quarkus.jackson.JsonMapperBuilderCustomizer;
import jakarta.inject.Singleton;
import java.util.Optional;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.datatype.guava.GuavaModule;

/// Mirrors a real-world ObjectMapper configuration (similar to uiam's ObjectMapperConfigurator).
///
/// `java.time` support is built into Jackson 3 databind, so there is no `JavaTimeModule` to register.
@Singleton
public class ObjectMapperConfig implements JsonMapperBuilderCustomizer {
    @Override
    public void customize(JsonMapper.Builder builder) {
        builder
                .addModule(new GuavaModule())
                .changeDefaultPropertyInclusion(ignored -> JsonInclude.Value.construct(NON_ABSENT, NON_ABSENT))
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
                .withConfigOverride(
                        Optional.class,
                        override -> override.setNullHandling(JsonSetter.Value.forValueNulls(Nulls.AS_EMPTY)));
    }
}
