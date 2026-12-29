package org.dromara.common.encrypt.filter;

import org.dromara.common.encrypt.annotation.ApiEncrypt;
import jakarta.servlet.http.HttpServletResponse;
import org.dromara.common.encrypt.properties.ApiDecryptProperties;
import org.dromara.common.encrypt.utils.EncryptUtils;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CryptoFilterTest {
    private final RequestMappingHandlerMapping mapping = mock(RequestMappingHandlerMapping.class);
    private final ApiDecryptProperties properties = new ApiDecryptProperties();
    private final String publicKey;
    private final CryptoFilter filter;

    CryptoFilterTest() {
        var keys = EncryptUtils.generateSm2Key();
        publicKey = keys.get(EncryptUtils.PUBLIC_KEY);
        properties.setPrivateKey(keys.get(EncryptUtils.PRIVATE_KEY));
        filter = new CryptoFilter(properties, mapping);
    }

    @ApiEncrypt
    public void secured() {
    }

    public void ordinary() {
    }

    private MockHttpServletRequest request(String method) throws Exception {
        var request = new MockHttpServletRequest("POST", "/test");
        var handler = new HandlerMethod(this, getClass().getMethod(method));
        when(mapping.getHandler(request)).thenReturn(new HandlerExecutionChain(handler));
        return request;
    }

    @Test
    void bypassesOrdinaryAndUnmappedRequests() throws Exception {
        for (var request : new MockHttpServletRequest[]{request("ordinary"), new MockHttpServletRequest("POST", "/missing")}) {
            request.addHeader("encrypt-key", "invalid");
            var chain = new MockFilterChain();
            filter.doFilter(request, new MockHttpServletResponse(), chain);
            assertSame(request, chain.getRequest());
        }
    }

    @Test
    void rejectsExpiredEnvelopeBeforeReadingBody() throws Exception {
        var request = spy(request("secured"));
        when(mapping.getHandler(request)).thenReturn(new HandlerExecutionChain(
            new HandlerMethod(this, getClass().getMethod("secured"))));
        String envelope = "1000000000000" + ("." + "0".repeat(32)).repeat(3)
            + "." + "0".repeat(24) + "." + "0".repeat(32);
        request.addHeader("encrypt-key", EncryptUtils.encryptBySm2(envelope, publicKey));
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(400, response.getStatus());
        assertTrue(response.getContentAsString().contains("请求已过期"));
        verify(request, never()).getInputStream();
    }

    @ApiEncrypt(response = true)
    public void withResponse() {
    }

    private MockHttpServletRequest encryptedRequest(String handler, String method, byte[] body) throws Exception {
        var request = request(handler);
        request.setMethod(method);
        String timestamp = Long.toString(System.currentTimeMillis());
        String nonce = UUID.randomUUID().toString().replace("-", "");
        String aad = String.join("\n", "request", timestamp, nonce, method, "/test");
        byte[] key = HexFormat.of().parseHex(nonce);
        byte[] cipher = EncryptUtils.encryptBySm4Gcm(body, key, new byte[12], aad.getBytes(UTF_8));
        String envelope = String.join(".", timestamp, nonce, nonce, "0".repeat(32), "0".repeat(24),
            HexFormat.of().formatHex(cipher, body.length, cipher.length));
        request.addHeader("encrypt-key", EncryptUtils.encryptBySm2(envelope, publicKey));
        request.setContent(Base64.getEncoder().encode(java.util.Arrays.copyOf(cipher, body.length)));
        return request;
    }

    @Test
    void decryptsMultiplePacketsWithStartupKey() throws Exception {
        properties.setPrivateKey(null);
        for (String method : new String[]{"POST", "PUT", "PATCH", "DELETE"}) {
            var request = encryptedRequest("secured", method, "{}".getBytes(UTF_8));
            var chain = new MockFilterChain();
            filter.doFilter(request, new MockHttpServletResponse(), chain);
            assertArrayEquals("{}".getBytes(UTF_8), chain.getRequest().getInputStream().readAllBytes());
        }
    }

    @Test
    void authenticatesEmptyDeleteAndSealsEmptySuccess() throws Exception {
        var response = new MockHttpServletResponse();
        filter.doFilter(encryptedRequest("withResponse", "DELETE", new byte[0]), response,
            (req, res) -> assertEquals(-1, req.getInputStream().read()));
        assertTrue(response.getContentAsString().startsWith("gm2."));
    }

    @Test
    void skipsCommittedAndBodylessResponses() throws Exception {
        for (int status : new int[]{204, 205, 304, 403, 302}) {
            var response = new MockHttpServletResponse();
            filter.doFilter(encryptedRequest("withResponse", "PATCH", "{}".getBytes(UTF_8)), response, (req, res) -> {
                var http = (HttpServletResponse) res;
                switch (status) {
                    case 403 -> http.sendError(status);
                    case 302 -> http.sendRedirect("/login");
                    default -> http.setStatus(status);
                }
            });
            assertEquals(status, response.getStatus());
            assertEquals(0, response.getContentAsByteArray().length);
        }
    }
}
