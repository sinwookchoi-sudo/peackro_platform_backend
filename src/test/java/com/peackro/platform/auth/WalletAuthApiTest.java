package com.peackro.platform.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.web3j.crypto.ECKeyPair;
import org.web3j.crypto.Keys;
import org.web3j.crypto.Sign;
import org.web3j.utils.Numeric;

@SpringBootTest(properties = "app.wallet.auth-required=true")
@AutoConfigureMockMvc
class WalletAuthApiTest {

    static final String ORIGIN = "http://localhost:5173";

    @Autowired MockMvc mvc;

    /** 메타마스크 personal_sign 과 같은 방식(EIP-191)으로 서명한다. */
    static String sign(String message, ECKeyPair key, boolean zeroBasedV) {
        Sign.SignatureData s = Sign.signPrefixedMessage(message.getBytes(StandardCharsets.UTF_8), key);
        byte v = zeroBasedV ? (byte) (s.getV()[0] - 27) : s.getV()[0];
        byte[] out = new byte[65];
        System.arraycopy(s.getR(), 0, out, 0, 32);
        System.arraycopy(s.getS(), 0, out, 32, 32);
        out[64] = v;
        return Numeric.toHexString(out);
    }

    static String address(ECKeyPair key) {
        return "0x" + Keys.getAddress(key);
    }

    String challenge(String address) throws Exception {
        String body = mvc.perform(post("/api/auth/challenge").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"address\":\"" + address + "\",\"origin\":\"" + ORIGIN + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.message");
    }

    String verify(String message, String signature, int expectedStatus) throws Exception {
        return mvc.perform(post("/api/auth/verify").contentType(MediaType.APPLICATION_JSON)
                        .content(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(
                                java.util.Map.of("message", message, "signature", signature))))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void configShowsSepoliaAndSalt() throws Exception {
        mvc.perform(get("/api/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authRequired").value(true))
                .andExpect(jsonPath("$.chainId").value(11155111))
                .andExpect(jsonPath("$.chainIdHex").value("0xaa36a7"))
                .andExpect(jsonPath("$.chainName").value("Sepolia"))
                .andExpect(jsonPath("$.tokenSymbol").value("SALT"));
    }

    @Test
    void apisRequireLogin() throws Exception {
        mvc.perform(get("/api/deals")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("메타마스크 지갑으로 로그인하세요."));
        mvc.perform(get("/api/deals").header("Authorization", "Bearer nope")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void signInWithEthereumThenCallApisAndLogout() throws Exception {
        ECKeyPair key = Keys.createEcKeyPair();
        String message = challenge(address(key));
        assertThat(message)
                .startsWith("localhost:5173 wants you to sign in with your Ethereum account:\n" + Keys.toChecksumAddress(address(key)))
                .contains("URI: http://localhost:5173", "Version: 1", "Chain ID: 11155111", "Nonce: ", "Expiration Time: ");

        String body = verify(message, sign(message, key, false), 200);
        String token = JsonPath.read(body, "$.token");
        assertThat((String) JsonPath.read(body, "$.address")).isEqualTo(Keys.toChecksumAddress(address(key)));

        mvc.perform(get("/api/deals").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.address").value(Keys.toChecksumAddress(address(key))))
                .andExpect(jsonPath("$.chainId").value(11155111));

        // 같은 메시지 재사용 불가
        verify(message, sign(message, key, false), 401);

        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token)).andExpect(status().isNoContent());
        mvc.perform(get("/api/deals").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
    }

    @Test
    void acceptsZeroBasedRecoveryId() throws Exception {
        ECKeyPair key = Keys.createEcKeyPair();
        String message = challenge(address(key));
        verify(message, sign(message, key, true), 200);
    }

    @Test
    void rejectsSignatureFromAnotherWallet() throws Exception {
        ECKeyPair owner = Keys.createEcKeyPair();
        ECKeyPair attacker = Keys.createEcKeyPair();
        String message = challenge(address(owner));
        String body = verify(message, sign(message, attacker, false), 401);
        assertThat(body).contains("서명한 지갑이 요청한 지갑과 다릅니다.");
    }

    @Test
    void rejectsTamperedMessage() throws Exception {
        ECKeyPair key = Keys.createEcKeyPair();
        String message = challenge(address(key)).replace("Chain ID: 11155111", "Chain ID: 1");
        verify(message, sign(message, key, false), 401);
    }

    @Test
    void rejectsUnknownOriginAndBadAddress() throws Exception {
        mvc.perform(post("/api/auth/challenge").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"address\":\"" + address(Keys.createEcKeyPair()) + "\",\"origin\":\"https://evil.example\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/challenge").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"address\":\"0x123\",\"origin\":\"" + ORIGIN + "\"}"))
                .andExpect(status().isBadRequest());
    }
}
