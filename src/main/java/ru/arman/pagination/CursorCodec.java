package ru.arman.pagination;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Component
public class CursorCodec {

    public String encode(CursorPosition cursor) {
        String value = cursor.createdAt() + "|" + cursor.id();

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    public CursorPosition decode(String cursor) {
        try {
            String decoded = new String(
                    Base64.getUrlDecoder().decode(cursor),
                    StandardCharsets.UTF_8
            );

            String[] parts = decoded.split("\\|", -1);

            if (parts.length != 2) {
                throw new IllegalArgumentException("Invalid cursor format");
            }

            return new CursorPosition(
                    Instant.parse(parts[0]),
                    UUID.fromString(parts[1])
            );

        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid cursor",
                    exception
            );
        }
    }
}