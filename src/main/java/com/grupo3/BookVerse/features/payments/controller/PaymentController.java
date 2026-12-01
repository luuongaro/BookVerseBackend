package com.grupo3.BookVerse.features.payments.controller;

import com.grupo3.BookVerse.common.exception.BadRequestException;
import com.grupo3.BookVerse.config.mercadopago.MercadoPagoWebhookSignatureValidator;
import com.grupo3.BookVerse.features.payments.dto.MercadoPagoWebhookDto;
import com.grupo3.BookVerse.features.payments.service.PaymentService;
import com.grupo3.BookVerse.features.subscriptions.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(
        name = "Payments",
        description = "Endpoints for managing BookVerse payments and payment provider notifications"
)
public class PaymentController {

    private final PaymentService paymentService;
    private final SubscriptionService subscriptionService;
    private final MercadoPagoWebhookSignatureValidator signatureValidator;

    @PostMapping("/mercado-pago/webhook")
    @Operation(
            summary = "Receive Mercado Pago notification",
            description = "Validates a Mercado Pago webhook and processes payment or subscription notifications using the provider resource id."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Mercado Pago notification processed successfully"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid or unsupported Mercado Pago notification",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Invalid Mercado Pago webhook signature",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Associated BookVerse payment or subscription not found",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "502",
                    description = "Error communicating with Mercado Pago",
                    content = @Content
            )
    })
    public ResponseEntity<Void> handleMercadoPagoWebhook(
            @RequestHeader("x-signature") String signature,
            @RequestHeader("x-request-id") String requestId,
            @RequestParam("data.id") String dataId,
            @RequestBody MercadoPagoWebhookDto webhook
    ) {
        validateNotification(webhook, dataId);

        signatureValidator.validate(
                signature,
                requestId,
                dataId
        );

        switch (webhook.getType()) {
            case "payment" ->
                    paymentService.processMercadoPagoNotification(dataId);

            case "subscription_preapproval" ->
                    subscriptionService
                            .processMercadoPagoSubscriptionNotification(dataId);

            default ->
                    throw new BadRequestException(
                            "Unsupported Mercado Pago notification type: "
                                    + webhook.getType()
                    );
        }

        return ResponseEntity.ok().build();
    }

    private void validateNotification(
            MercadoPagoWebhookDto webhook,
            String dataId
    ) {
        if (webhook == null) {
            throw new BadRequestException(
                    "Mercado Pago notification body is required"
            );
        }

        if (webhook.getType() == null
                || webhook.getType().isBlank()) {
            throw new BadRequestException(
                    "Mercado Pago notification does not contain a type"
            );
        }

        if (webhook.getData() == null
                || webhook.getData().getId() == null
                || webhook.getData().getId().isBlank()) {
            throw new BadRequestException(
                    "Mercado Pago notification does not contain a data id"
            );
        }

        if (dataId == null || dataId.isBlank()) {
            throw new BadRequestException(
                    "Mercado Pago notification query does not contain a data id"
            );
        }

        if (!dataId.equals(webhook.getData().getId())) {
            throw new BadRequestException(
                    "Mercado Pago data id does not match notification body"
            );
        }
    }
}