# quarkus-jackson-reflection-free-bug

Regression suite for the build-time generated, reflection-free Jackson (de)serialisers in Quarkus REST, enabled with `quarkus.rest.jackson.optimization.enable-reflection-free-serializers=true`.

Every test asserts the behaviour of reflection-based Jackson, so a passing test means the corresponding bug is fixed (or, see the [coverage caveat](#coverage-caveat), that the generated code is no longer on that path).  [`application.properties`](src/main/resources/application.properties) sets the flag explicitly, so results do not depend on the version default.

## Current status

No known failing bug on Quarkus 4.0.2 (Jackson 3).  All 26 tests pass locally and in CI on `main` after [#82](https://github.com/lloydmeta/quarkus-jackson-reflection-free-bug/pull/82).

On 4.0.2 only 9 of the 26 tests touch a DTO that has a generated (de)serialiser; the other 17 run through reflection-based Jackson.  See the [coverage caveat](#coverage-caveat).

## Default value of the flag

The repo sets the flag to `true`, but the upstream default has changed several times.  Values below are the `@WithDefault` of `enableReflectionFreeSerializers()` in [`JacksonOptimizationConfig`](https://github.com/quarkusio/quarkus/blob/4.0.2/extensions/resteasy-reactive/rest-jackson/deployment/src/main/java/io/quarkus/resteasy/reactive/jackson/deployment/processor/JacksonOptimizationConfig.java), read at each listed tag.  Releases before 3.35.0 were not checked.

| Versions | Default | Change | Tags checked |
|----------|---------|--------|--------------|
| 3.35.0 | `true` | [#53161](https://github.com/quarkusio/quarkus/pull/53161) | 3.35.0 |
| 3.35.1 to 3.36.x | `false` | [#53822](https://github.com/quarkusio/quarkus/pull/53822) (revert, milestone 3.35.1) | 3.35.1, 3.36.3 |
| 3.37.0 to 3.38.x | `true` | [#54347](https://github.com/quarkusio/quarkus/pull/54347) (milestone 3.37.0.CR1) | 3.37.0, 3.37.2, 3.38.0, 3.38.3 |
| 3.39.0 to 3.40.x | `false` | [#56072](https://github.com/quarkusio/quarkus/pull/56072) (revert on the 3.39 branch, milestone 3.39.0) | 3.39.0, 3.40.0, 3.40.1 |
| 4.0.x | `false` | [#57794](https://github.com/quarkusio/quarkus/pull/57794) (revert on `main`, milestone 4.0.0.Beta3) | 4.0.0, 4.0.2 |

## Historical bugs

All five issues below are closed upstream.  "Fixed in" is the upstream milestone of the fixing PR(s).

| Issue | Symptom | Fixed by | Fixed in |
|-------|---------|----------|----------|
| [#53408](https://github.com/quarkusio/quarkus/issues/53408) | Non-standard collections lose generic type parameters (`ClassCastException`): #53414 fixed `LinkedList` and `LinkedHashSet`, the Guava cases moved to #53556; `FAIL_ON_UNKNOWN_PROPERTIES` ignored | [#53414](https://github.com/quarkusio/quarkus/pull/53414) | 3.34.3 |
| [#53556](https://github.com/quarkusio/quarkus/issues/53556) | Abstract/interface collection and map types (`SortedSet`, `Deque`, `SortedMap`, Guava `ImmutableSet`/`ImmutableList`) replaced by `HashSet`/`ArrayList`/`HashMap` (`ClassCastException`) | [#53559](https://github.com/quarkusio/quarkus/pull/53559) | 3.34.4 |
| [#53588](https://github.com/quarkusio/quarkus/issues/53588) | `PropertyNamingStrategy` and `@JsonNaming` ignored; `Optional<T>` loses `T`; explicit `null` cannot override a non-null default; 2-parameter `@JsonAnySetter` ignored | [#53594](https://github.com/quarkusio/quarkus/pull/53594) (3.34.4), [#53624](https://github.com/quarkusio/quarkus/pull/53624), [#53628](https://github.com/quarkusio/quarkus/pull/53628), [#53655](https://github.com/quarkusio/quarkus/pull/53655) (3.34.6), [#53668](https://github.com/quarkusio/quarkus/pull/53668) (3.35.0) | 3.34.6 (the issue has no milestone; see the note below the table) |
| [#53765](https://github.com/quarkusio/quarkus/issues/53765) | `@JsonTypeInfo` discriminator missing from generated serialisers; `@JsonUnwrapped` nested instead of flattened when the inner type has a generated serialiser | [#53829](https://github.com/quarkusio/quarkus/pull/53829), plus [#53863](https://github.com/quarkusio/quarkus/pull/53863) (cross-referenced on the issue) | 3.35.1 |
| [#55255](https://github.com/quarkusio/quarkus/issues/55255) | Unknown field rejected with a plain `JsonMappingException` instead of `UnrecognizedPropertyException`, bypassing a custom `ExceptionMapper<MismatchedInputException>` (generic `400` instead of the mapper's `422`) | [#55279](https://github.com/quarkusio/quarkus/pull/55279) | 3.37.2 |

For #53588, the maintainer's [closing comment](https://github.com/quarkusio/quarkus/issues/53588) lists #53594, #53624, #53655 and #53668; #53628 is cross-referenced on the issue but not in that comment.  3.34.6 is the latest milestone of the PRs other than #53668, and this repo's CI passed with the Quarkus BOM at 3.34.6 ([#9](https://github.com/lloydmeta/quarkus-jackson-reflection-free-bug/pull/9), Gradle plugin still at 3.34.3).  #53668 ("Support @JsonView, @JsonValue, @JsonIgnoreProperties and @JsonAnySetter annotations in generated Jackson serializers") has milestone 3.35.0.

For #55255, this repo's CI went green on the bump to 3.37.2 ([#37](https://github.com/lloydmeta/quarkus-jackson-reflection-free-bug/pull/37)), which also changed `greeting_shouldRejectUnknownFields` to expect `422` instead of `400`, since the unknown field now reaches the custom mapper.  Note that the same bump also stopped Quarkus generating a deserialiser for the record used by that test (see below), so this repo's test no longer reaches generated code.  The fix itself is in the generated deserialiser: #55279 changes it to throw `UnrecognizedPropertyException.from(...)` instead of `new JsonMappingException(...)`.

## Tests

`Generated code on 4.0.2` says whether `build/quarkus-app/quarkus/generated-bytecode.jar` contains a generated class for the DTO the test reads or writes.  POST endpoints return a hand-built `String`, so only the request body goes through Jackson; GET endpoints return a DTO, so only serialisation does.

| Test | What it checks | Issue | Generated code on 4.0.2 |
|------|----------------|-------|-------------------------|
| `batch_stdList_shouldDeserializePolymorphicItems` | `List<Item>` control case | - | No (record) |
| `invalidate_stdSet_shouldDeserializeJsonValueWrappers` | `Set<Token>` control case | - | No (record) |
| `batch_linkedList_shouldDeserializePolymorphicItems` | `LinkedList<Item>` keeps element type | #53408 | No (record) |
| `invalidate_linkedHashSet_shouldDeserializeJsonValueWrappers` | `LinkedHashSet<Token>` keeps element type | #53408 | No (record) |
| `invalidate_sortedSet_shouldDeserializeJsonValueWrappers` | `SortedSet<Token>` | #53556 | No (record) |
| `batch_deque_shouldDeserializePolymorphicItems` | `Deque<Item>` | #53556 | No (record) |
| `batch_sortedMap_shouldDeserializePolymorphicItems` | `SortedMap<String, Item>` | #53556 | No (record) |
| `batch_guavaImmutableList_shouldDeserializePolymorphicItems` | Guava `ImmutableList<Item>` | #53556 | No (record) |
| `invalidate_guavaImmutableSet_shouldDeserializeJsonValueWrappers` | Guava `ImmutableSet<Token>` | #53556 | No (record) |
| `greeting_shouldRejectUnknownFields` | Unknown field rejected (`422`) | #53408 | No (record) |
| `unknownField_shouldReachCustomMismatchedInputExceptionMapper` | Unknown field reaches the custom `ExceptionMapper<MismatchedInputException>` | #55255 | No (record) |
| `naming_mapperSnakeCase_shouldDeserialise` | Mapper-level `SNAKE_CASE` on read | #53588 | No (record) |
| `naming_annotationUpperSnake_shouldDeserialise` | `@JsonNaming(UpperSnakeCaseStrategy)` on read | #53588 | No (record) |
| `optional_shouldPreserveGenericType` | `Optional<Item>` keeps `Item` | #53588 | No (record) |
| `optional_explicitNull_shouldBeEmpty` | `Nulls.AS_EMPTY` override turns `null` into `Optional.empty()` | none found | No (record) |
| `instant_shouldDeserialise` | `Instant` sanity check | - | No (record) |
| `enum_withJsonValue_shouldDeserialise` | `@JsonValue`/`@JsonCreator` enum sanity check | - | No (record) |
| `anySetter_shouldCaptureUnknownFields` | 2-parameter `@JsonAnySetter` captures extras | #53588 | Yes, `AnySetterRequest$quarkusjacksondeserializer` |
| `nullField_shouldOverrideDefault` | Explicit `null` overrides a non-null default | #53588 | Yes, `DefaultValueRequest$quarkusjacksondeserializer` |
| `naming_mapperSnakeCase_shouldSerialise` | Mapper-level `SNAKE_CASE` on write | #53588 | Yes, `MapperSnakeCaseRequest$quarkusjacksonserializer` |
| `naming_annotationUpperSnake_shouldSerialise` | `@JsonNaming(UpperSnakeCaseStrategy)` on write | #53588 | Yes, `AnnotationNamingRequest$quarkusjacksonserializer` |
| `optional_empty_shouldBeOmittedFromResponse` | `NON_ABSENT` omits `Optional.empty()` | none found | Yes, `OptionalStringRequest$quarkusjacksonserializer` |
| `unwrapped_simple_shouldFlattenFields` | `@JsonUnwrapped` flattens `Address` into `PersonWithAddress` | #53765 | Yes, `PersonWithAddress$quarkusjacksonserializer` and `Address$quarkusjacksonserializer` |
| `polymorphicItem_shouldIncludeTypeDiscriminator` | `@JsonTypeInfo` discriminator written for `Item.TypeA` | #53765 | Yes, `PolymorphicItemResponse$...` and `Item$TypeA$quarkusjacksonserializer` |
| `unwrapped_successResult_shouldFlattenFieldsWithDiscriminator` | Discriminator plus `@JsonUnwrapped` (`Detail`) | #53765 | Yes, `UnwrappedResultsResponse$...`, `UnwrappedResult$Success$...`, `Detail$quarkusjacksonserializer` |
| `unwrapped_failedResult_shouldFlattenFieldsWithDiscriminator` | Discriminator plus `@JsonUnwrapped` (`ErrorInfo`) | #53765 | Yes, `UnwrappedResultsResponse$...`, `UnwrappedResult$Failed$...`, `ErrorInfo$quarkusjacksonserializer` |

"none found": `optional_explicitNull_shouldBeEmpty` and `optional_empty_shouldBeOmittedFromResponse` were added in the same commit as the #53588 tests ([135baec](https://github.com/lloydmeta/quarkus-jackson-reflection-free-bug/commit/135baec)), but the #53588 issue text does not mention them, and the CI logs from that time have expired.

## Coverage caveat

### What is generated on 4.0.2

With the flag on, `./gradlew quarkusBuild` on 4.0.2 produces exactly these classes in `build/quarkus-app/quarkus/generated-bytecode.jar`:

* deserialisers: `AnySetterRequest$quarkusjacksondeserializer`, `DefaultValueRequest$quarkusjacksondeserializer`
* serialisers: `Address`, `AnnotationNamingRequest`, `Detail`, `ErrorInfo`, `Item$TypeA`, `MapperSnakeCaseRequest`, `OptionalStringRequest`, `PersonWithAddress`, `PolymorphicItemResponse`, `UnwrappedResult$Failed`, `UnwrappedResult$Success`, `UnwrappedResultsResponse` (each `$quarkusjacksonserializer`)
* `SerializedStrings$quarkusjacksonserializer`, which only holds `SerializedString` constants for property names (checked with `javap`), not a DTO serialiser

With the flag off, the jar contains no `$quarkusjackson*` classes.

No deserialiser is generated for any record DTO.  This matches the 4.0.2 [`JacksonDeserializerFactory.shouldGenerateCodeFor`](https://github.com/quarkusio/quarkus/blob/4.0.2/extensions/resteasy-reactive/rest-jackson/deployment/src/main/java/io/quarkus/resteasy/reactive/jackson/deployment/processor/JacksonDeserializerFactory.java), which requires a no-args constructor and `canBeUpdatedInPlace(classInfo)` (every property writable through a public field or setter).  The only mutable request classes here are `AnySetterRequest` and `DefaultValueRequest`.

### When this changed

Building this repo's history with `quarkusBuild`:

* at 3.37.1 (commit [5226067](https://github.com/lloydmeta/quarkus-jackson-reflection-free-bug/commit/5226067)), a deserialiser is generated for every request DTO, records included (`GreetingRequest`, `BatchRequest`, `SortedMapRequest`, and so on)
* at 3.37.2 (commit [b34af06](https://github.com/lloydmeta/quarkus-jackson-reflection-free-bug/commit/b34af06)), only `AnySetterRequest` and `DefaultValueRequest` get one; the serialiser list is the same as on 4.0.2

The upstream change is [#55309](https://github.com/quarkusio/quarkus/pull/55309) ("Opt-out Kotlin classes from generation of reflection-free Jackson serializers", milestone 3.37.2, backported to the 3.37 branch in [#55332](https://github.com/quarkusio/quarkus/pull/55332)).  At 3.37.1, `JacksonCodeGenerator.create(Collection<ClassInfo>)` queued every class it was given with `toBeGenerated.addAll(classInfos)`, so `shouldGenerateCodeFor` only filtered the nested types reached from them.  #55309 makes each of those classes pass `shouldGenerateCodeFor` first, and the deserialiser override of that method already required `classInfo.hasNoArgsConstructor()`, which these records do not have.  4.0.2 keeps that check in `createFromTypes`.  It is not #55279, which only changes the exception thrown for unknown fields.

### Consequences

* The 17 tests marked "No" run through reflection-based Jackson on 4.0.2, so they cannot detect a regression in generated deserialisers.  This includes every collection test (#53408, #53556), both unknown-field tests (#53408, #55255) and the `Optional<T>` test.
* The whole suite also passes with the flag off (`QUARKUS_REST_JACKSON_OPTIMIZATION_ENABLE_REFLECTION_FREE_SERIALIZERS=false ./gradlew clean test`: 26/26).  As a check that environment overrides reach the `@QuarkusTest` build, `QUARKUS_JACKSON_FAIL_ON_UNKNOWN_PROPERTIES=false` makes the two unknown-field tests fail as expected.
* Inference, not verified: the 17 record-based tests become meaningful again only if Quarkus starts generating deserialisers for records or other constructor-bound DTOs.  Covering the generated deserialiser for these cases would need mutable (no-args constructor plus setters) variants of the DTOs.
* Inference, not verified: the 9 tests marked "Yes" are assumed to go through the listed generated classes at runtime.  Their presence in the jar was checked; which serialiser Jackson actually picked per request was not traced, and the class list comes from `quarkusBuild`, not from the `@QuarkusTest` build.

To list the generated classes:

```bash
./gradlew quarkusBuild
unzip -l build/quarkus-app/quarkus/generated-bytecode.jar | grep quarkusjackson
```

## Running

```bash
QUARKUS_HTTP_TEST_PORT=0 ./gradlew clean test
```

`QUARKUS_HTTP_TEST_PORT=0` picks a random port, which avoids clashes with anything already on 8081.

## Requirements

* Java 25
* Quarkus 4.0.2 (Jackson 3, `tools.jackson.*`)
* Gradle 9.9.3 (wrapper included)
