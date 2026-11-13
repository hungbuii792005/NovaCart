package com.ecommerce.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ValidEnumValidatorTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void acceptsKnownEnumValue() {
        assertThat(validator.validate(new EnumHolder("ACTIVE"))).isEmpty();
    }

    @Test
    void rejectsUnknownEnumValue() {
        assertThat(validator.validate(new EnumHolder("DELETED"))).hasSize(1);
    }

    @Test
    void acceptsNullAndLeavesRequiredCheckToNotNull() {
        assertThat(validator.validate(new EnumHolder(null))).isEmpty();
    }

    private record EnumHolder(@ValidEnum(enumClass = SampleStatus.class) String status) {
    }
}
