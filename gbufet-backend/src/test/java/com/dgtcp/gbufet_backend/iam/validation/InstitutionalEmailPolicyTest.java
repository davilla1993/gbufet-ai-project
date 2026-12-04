package com.dgtcp.gbufet_backend.iam.validation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class InstitutionalEmailPolicyTest {

    @ParameterizedTest
    @ValueSource(strings = {"jean.dupont@tresorpublic.gouv.tg", "J.Dupont@TresorPublic.GOUV.TG"})
    void accepteLeDomaineDuTresor(String email) {
        assertThat(InstitutionalEmailPolicy.isInstitutional(email)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "jean@gmail.com",
            "jean@tresorpublic.gouv.tg.evil.com",
            "jean@faux-tresorpublic.gouv.tg",
            "jean@sub.tresorpublic.gouv.tg",
            "@tresorpublic.gouv.tg",
            "jean dupont@tresorpublic.gouv.tg",
            "a@b@tresorpublic.gouv.tg",
            "jean@tresorpublicXgouv.tg"
    })
    void refuseToutAutreDomaine(String email) {
        assertThat(InstitutionalEmailPolicy.isInstitutional(email)).isFalse();
    }
}
