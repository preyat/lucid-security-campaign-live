package com.cvc.diagnostics.vin;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class VinValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {"SYNEV1AA1RA900101", "SYNEV1AB2RA900102", "SYNEV2CA8SA900203", "SYNEV2CB9SA900204"})
    void acceptsValidSyntheticVins(String vin) {
        assertThat(VinValidator.isValid(vin)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "SYNEV1AA2RA900101", // wrong check digit
        "SYNEV1AA1RA90010",  // 16 characters
        "SYNEV1AO1RA900101", // contains O
        "synev1aa1ra900101"  // lowercase
    })
    void rejectsInvalidVins(String vin) {
        assertThat(VinValidator.isValid(vin)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    void rejectsMissingVin(String vin) {
        assertThat(VinValidator.isValid(vin)).isFalse();
    }
}
