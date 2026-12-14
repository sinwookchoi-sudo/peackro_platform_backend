package com.peackro.platform.auth;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.SignatureException;
import java.util.Arrays;
import java.util.Optional;
import org.web3j.crypto.Keys;
import org.web3j.crypto.Sign;
import org.web3j.utils.Numeric;

/** 메타마스크 personal_sign (EIP-191) 서명에서 지갑 주소를 복원한다. */
final class SignatureVerifier {

    private SignatureVerifier() {}

    /** @return 서명한 지갑 주소 (소문자, 0x 포함). 서명이 잘못됐으면 비어 있다. */
    static Optional<String> recoverAddress(String message, String signatureHex) {
        byte[] sig = Numeric.hexStringToByteArray(signatureHex);
        if (sig.length != 65) return Optional.empty();
        byte v = sig[64];
        if (v < 27) v += 27; // 일부 지갑은 0/1 을 준다
        var data = new Sign.SignatureData(v, Arrays.copyOfRange(sig, 0, 32), Arrays.copyOfRange(sig, 32, 64));
        try {
            BigInteger publicKey = Sign.signedPrefixedMessageToKey(message.getBytes(StandardCharsets.UTF_8), data);
            return Optional.of("0x" + Keys.getAddress(publicKey).toLowerCase());
        } catch (SignatureException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
