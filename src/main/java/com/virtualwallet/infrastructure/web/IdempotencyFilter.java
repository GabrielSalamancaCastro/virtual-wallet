package com.virtualwallet.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.virtualwallet.application.idempotency.IdempotencyConflictException;
import com.virtualwallet.application.idempotency.IdempotencyPayloadMismatchException;
import com.virtualwallet.application.idempotency.IdempotencyService;
import com.virtualwallet.domain.idempotency.IdempotencyKey;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RequiredArgsConstructor
public class IdempotencyFilter extends OncePerRequestFilter {

    private static final String HEADER = "Idempotency-Key";
    private static final String METHOD = "POST";
    private static final String PATH = "/v1/transfers";

    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !METHOD.equalsIgnoreCase(request.getMethod())
                || !PATH.equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String rawKey = request.getHeader(HEADER);
        if (rawKey == null || rawKey.isBlank()) {
            writeProblem(response, 400, "Idempotency-Key header is required");
            return;
        }

        IdempotencyKey key;
        try {
            key = IdempotencyKey.of(rawKey);
        } catch (IdempotencyKey.InvalidIdempotencyKeyException ex) {
            writeProblem(response, 400, ex.getMessage());
            return;
        }

        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        String requestBody = readBody(wrappedRequest);
        String requestHash = IdempotencyService.hashPayload(canonicalPayload(requestBody));

        IdempotencyService.ClaimResult claim;
        try {
            claim = idempotencyService.claim(key, requestHash);
        } catch (IdempotencyConflictException ex) {
            writeProblem(wrappedResponse, 409, ex.getMessage());
            wrappedResponse.copyBodyToResponse();
            return;
        } catch (IdempotencyPayloadMismatchException ex) {
            writeProblem(wrappedResponse, 422, ex.getMessage());
            wrappedResponse.copyBodyToResponse();
            return;
        }

        if (claim instanceof IdempotencyService.ClaimResult.Replay(int status1, String body1)) {
            wrappedResponse.setStatus(status1);
            wrappedResponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
            wrappedResponse.getOutputStream().write(body1.getBytes(StandardCharsets.UTF_8));
            wrappedResponse.copyBodyToResponse();
            return;
        }

        // Proceed: execute the chain, capture the response, then store it
        filterChain.doFilter(wrappedRequest, wrappedResponse);

        int status = wrappedResponse.getStatus();
        String body = new String(wrappedResponse.getContentAsByteArray(), StandardCharsets.UTF_8);

        // Only cache successful or client-error responses with a body.
        // 5xx is not cached: the client should retry.
        if (status < 500) {
            idempotencyService.complete(key, status, body);
        } else {
            // 5xx: release the lock so the client can retry with the same key
            idempotencyService.release(key);
        }

        wrappedResponse.copyBodyToResponse();
    }

    private String readBody(ContentCachingRequestWrapper request) throws IOException {
        byte[] buf = new byte[1024];
        int read;
        var sb = new StringBuilder();
        while ((read = request.getInputStream().read(buf)) != -1) {
            sb.append(new String(buf, 0, read, StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private String canonicalPayload(String rawBody) {
        try {
            var node = objectMapper.readTree(rawBody);
            String receiver = node.path("receiverWalletNumber").asText("");
            String amount = node.path("amount").asText("");
            String description = node.path("description").asText("");
            // Normalize amount: "30" and "30.00" should hash the same
            String normalizedAmount = amount.isEmpty()
                    ? ""
                    : new java.math.BigDecimal(amount).stripTrailingZeros().toPlainString();
            return receiver + "|" + normalizedAmount + "|" + description;
        } catch (Exception ex) {
            // Malformed JSON: hash the raw body. The controller will return 400 anyway.
            return rawBody;
        }
    }

    private void writeProblem(HttpServletResponse response, int status, String detail) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        var problem = Map.of(
                "type", "about:blank",
                "title", switch (status) {
                    case 400 -> "Bad Request";
                    case 409 -> "Conflict";
                    case 422 -> "Unprocessable Entity";
                    default -> "Error";
                },
                "status", status,
                "detail", detail);
        response.getOutputStream().write(objectMapper.writeValueAsBytes(problem));
    }
}
