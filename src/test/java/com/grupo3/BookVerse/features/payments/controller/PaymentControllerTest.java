package com.grupo3.BookVerse.features.payments.controller;

import com.grupo3.BookVerse.common.exception.BadRequestException;
import com.grupo3.BookVerse.config.mercadopago.MercadoPagoWebhookSignatureValidator;
import com.grupo3.BookVerse.features.payments.dto.MercadoPagoWebhookDto;
import com.grupo3.BookVerse.features.payments.service.PaymentService;
import com.grupo3.BookVerse.features.subscriptions.service.SubscriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class PaymentControllerTest {

    private PaymentService paymentService;
    private SubscriptionService subscriptionService;
    private MercadoPagoWebhookSignatureValidator signatureValidator;

    private PaymentController controller;

    @BeforeEach
    void setUp() {
        paymentService = mock(PaymentService.class);
        subscriptionService = mock(SubscriptionService.class);
        signatureValidator =
                mock(MercadoPagoWebhookSignatureValidator.class);

        controller = new PaymentController(
                paymentService,
                subscriptionService,
                signatureValidator
        );
    }

    @Test
    void handleMercadoPagoWebhook_shouldProcessPaymentNotification() {
        String dataId = "payment-id";

        MercadoPagoWebhookDto webhook =
                buildWebhook("payment", dataId);

        controller.handleMercadoPagoWebhook(
                "signature",
                "request-id",
                dataId,
                webhook
        );

        verify(signatureValidator).validate(
                "signature",
                "request-id",
                dataId
        );

        verify(paymentService)
                .processMercadoPagoNotification(dataId);

        verifyNoInteractions(subscriptionService);
    }

    @Test
    void handleMercadoPagoWebhook_shouldProcessSubscriptionNotification() {
        String dataId = "subscription-id";

        MercadoPagoWebhookDto webhook =
                buildWebhook(
                        "subscription_preapproval",
                        dataId
                );

        controller.handleMercadoPagoWebhook(
                "signature",
                "request-id",
                dataId,
                webhook
        );

        verify(signatureValidator).validate(
                "signature",
                "request-id",
                dataId
        );

        verify(subscriptionService)
                .processMercadoPagoSubscriptionNotification(dataId);

        verifyNoInteractions(paymentService);
    }

    @Test
    void handleMercadoPagoWebhook_shouldThrow_whenTypeUnsupported() {
        String dataId = "unknown-id";

        MercadoPagoWebhookDto webhook =
                buildWebhook("unsupported", dataId);

        assertThrows(
                BadRequestException.class,
                () -> controller.handleMercadoPagoWebhook(
                        "signature",
                        "request-id",
                        dataId,
                        webhook
                )
        );

        verify(signatureValidator).validate(
                "signature",
                "request-id",
                dataId
        );

        verifyNoInteractions(
                paymentService,
                subscriptionService
        );
    }

    private MercadoPagoWebhookDto buildWebhook(
            String type,
            String dataId
    ) {
        return MercadoPagoWebhookDto.builder()
                .type(type)
                .data(
                        MercadoPagoWebhookDto.WebhookData.builder()
                                .id(dataId)
                                .build()
                )
                .build();
    }
}