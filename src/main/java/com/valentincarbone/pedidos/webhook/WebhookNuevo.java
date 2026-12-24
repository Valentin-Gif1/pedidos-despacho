package com.valentincarbone.pedidos.webhook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WebhookNuevo(
        @NotBlank @Size(max = 300) @Pattern(regexp = "https?://\\S+", message = "tiene que empezar con http:// o https://")
        String url,
        @NotBlank @Size(min = 16, max = 100) String secreto) {
}
