package pe.cinee.security;

import org.junit.jupiter.api.Test;
import pe.cinee.admin.PasswordSecurity;

import static org.junit.jupiter.api.Assertions.*;

class PasswordSecurityTest {

    @Test
    void encodeAndVerify_validPassword_succeeds() {
        char[] raw = "CineeAdmin#2026".toCharArray();
        PasswordSecurity.Encoded encoded = PasswordSecurity.encode(raw);

        assertNotNull(encoded.saltHex());
        assertNotNull(encoded.hashHex());
        assertEquals(32, encoded.saltHex().length());
        assertEquals(64, encoded.hashHex().length());
        assertTrue(PasswordSecurity.verify("CineeAdmin#2026".toCharArray(), encoded.saltHex(), encoded.hashHex()));
    }

    @Test
    void encode_samePasswordTwice_generatesUniqueSalts() {
        PasswordSecurity.Encoded e1 = PasswordSecurity.encode("ClaveSegura123".toCharArray());
        PasswordSecurity.Encoded e2 = PasswordSecurity.encode("ClaveSegura123".toCharArray());

        assertNotEquals(e1.saltHex(), e2.saltHex());
        assertNotEquals(e1.hashHex(), e2.hashHex());
    }

    @Test
    void verify_wrongPasswordOrCorruptHex_returnsFalse() {
        PasswordSecurity.Encoded encoded = PasswordSecurity.encode("ClaveCorrecta99".toCharArray());

        assertFalse(PasswordSecurity.verify("ClaveIncorrecta".toCharArray(), encoded.saltHex(), encoded.hashHex()));
        assertFalse(PasswordSecurity.verify("ClaveCorrecta99".toCharArray(), "INVALID_HEX", encoded.hashHex()));
    }
}
