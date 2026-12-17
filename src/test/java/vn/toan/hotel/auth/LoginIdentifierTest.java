package vn.toan.hotel.auth;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginIdentifierTest {

    @Test
    void emailIsTrimmedAndLowercased() {
        LoginIdentifier id = LoginIdentifier.parse("  Nguyen.Van@Example.COM \t");

        assertThat(id.email()).isTrue();
        assertThat(id.value()).isEqualTo("nguyen.van@example.com");
    }

    @Test
    void phoneWhitespaceIsRemoved() {
        LoginIdentifier id = LoginIdentifier.parse(" 0901 234 567 ");

        assertThat(id.email()).isFalse();
        assertThat(id.value()).isEqualTo("0901234567");
    }

    @Test
    void plus84PrefixBecomesLeadingZero() {
        assertThat(LoginIdentifier.parse("+84 901 234 567").value()).isEqualTo("0901234567");
        assertThat(LoginIdentifier.parse("+84901234567").value()).isEqualTo("0901234567");
    }

    @Test
    void alreadyNormalizedPhoneIsUnchanged() {
        assertThat(LoginIdentifier.parse("0901234567").value()).isEqualTo("0901234567");
    }

    @Test
    void plus84InsideThePhoneIsNotTouched() {
        assertThat(LoginIdentifier.parse("0901+84567").value()).isEqualTo("0901+84567");
    }
}
