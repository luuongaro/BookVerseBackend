package com.grupo3.BookVerse.features.subscriptions.service.impl;

import com.grupo3.BookVerse.common.exception.ResourceNotFoundException;
import com.grupo3.BookVerse.config.properties.PremiumSubscriptionProperties;
import com.grupo3.BookVerse.features.subscriptions.domain.SubscriptionEntity;
import com.grupo3.BookVerse.features.subscriptions.domain.SubscriptionType;
import com.grupo3.BookVerse.features.subscriptions.domain.UserSubscriptionEntity;
import com.grupo3.BookVerse.features.subscriptions.domain.UserSubscriptionStatus;
import com.grupo3.BookVerse.features.subscriptions.dto.MercadoPagoSubscriptionResponseDto;
import com.grupo3.BookVerse.features.subscriptions.dto.PremiumSubscriptionCheckoutResponseDto;
import com.grupo3.BookVerse.features.subscriptions.dto.SubscriptionResponseDto;
import com.grupo3.BookVerse.features.subscriptions.mappers.SubscriptionMapper;
import com.grupo3.BookVerse.features.subscriptions.repository.SubscriptionRepository;
import com.grupo3.BookVerse.features.subscriptions.repository.UserSubscriptionRepository;
import com.grupo3.BookVerse.features.subscriptions.service.MercadoPagoSubscriptionService;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import com.grupo3.BookVerse.features.users.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

    private static final BigDecimal PREMIUM_PRICE = new BigDecimal("1000.00");

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private SubscriptionMapper subscriptionMapper;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserSubscriptionRepository userSubscriptionRepository;

    @Mock
    private MercadoPagoSubscriptionService mercadoPagoSubscriptionService;

    @Mock
    private PremiumSubscriptionProperties premiumProperties;

    @InjectMocks
    private SubscriptionServiceImpl subscriptionService;

    private UUID subscriptionId;
    private SubscriptionEntity subscription;
    private SubscriptionResponseDto response;
    private UserEntity user;

    @BeforeEach
    void setUp() {

        subscriptionId = UUID.randomUUID();

        subscription = new SubscriptionEntity();
        subscription.setId(1L);
        subscription.setIdExternal(subscriptionId);
        subscription.setType(SubscriptionType.PREMIUM);

        response = SubscriptionResponseDto.builder()
                .idExternal(subscriptionId)
                .type("PREMIUM")
                .build();

        user = new UserEntity();
        user.setId(1L);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAllSubscriptions_shouldReturnList() {

        List<SubscriptionEntity> entities =
                List.of(subscription);

        List<SubscriptionResponseDto> responses =
                List.of(response);

        when(subscriptionRepository.findAll())
                .thenReturn(entities);

        when(subscriptionMapper.toResponseDtoList(entities))
                .thenReturn(responses);

        List<SubscriptionResponseDto> result =
                subscriptionService.getAllSubscriptions();

        assertEquals(1, result.size());
        assertEquals(response, result.get(0));

        verify(subscriptionRepository)
                .findAll();
    }

    @Test
    void getSubscriptionByIdExternal_shouldReturnResponse() {

        when(subscriptionRepository.findByIdExternal(subscriptionId))
                .thenReturn(Optional.of(subscription));

        when(subscriptionMapper.toResponseDto(subscription))
                .thenReturn(response);

        SubscriptionResponseDto result =
                subscriptionService.getSubscriptionByIdExternal(subscriptionId);

        assertEquals(response, result);

        verify(subscriptionRepository)
                .findByIdExternal(subscriptionId);
    }

    @Test
    void getSubscriptionByIdExternal_shouldThrow_whenNotFound() {

        when(subscriptionRepository.findByIdExternal(subscriptionId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> subscriptionService.getSubscriptionByIdExternal(subscriptionId)
        );

        verify(subscriptionMapper, never())
                .toResponseDto(any());
    }

    @Test
    void initiateAuthenticatedUserPremiumSubscription_shouldReusePendingCheckout() {
        String checkoutUrl = "https://example.com/checkout";
        UserSubscriptionEntity pendingSubscription = mockPendingSubscription("pending", checkoutUrl);

        PremiumSubscriptionCheckoutResponseDto result =
                subscriptionService.initiateAuthenticatedUserPremiumSubscription();

        assertEquals(pendingSubscription.getIdExternal(), result.getUserSubscriptionId());
        assertEquals(UserSubscriptionStatus.PENDING, result.getStatus());
        assertEquals(PREMIUM_PRICE, result.getAmount());
        assertEquals(pendingSubscription.getProviderSubscriptionId(), result.getProviderSubscriptionId());
        assertEquals(checkoutUrl, result.getCheckoutUrl());
        verify(mercadoPagoSubscriptionService).getSubscription(pendingSubscription.getProviderSubscriptionId());
        verifyNoMoreInteractions(mercadoPagoSubscriptionService);
        verify(userSubscriptionRepository, never()).save(any());
        verifyNoInteractions(subscriptionRepository, userRepository);
    }

    @Test
    void initiateAuthenticatedUserPremiumSubscription_shouldActivateAuthorizedSubscription() {
        UserSubscriptionEntity pendingSubscription = mockPendingSubscription("authorized", null);

        PremiumSubscriptionCheckoutResponseDto result =
                subscriptionService.initiateAuthenticatedUserPremiumSubscription();

        assertEquals(pendingSubscription.getIdExternal(), result.getUserSubscriptionId());
        assertEquals(pendingSubscription.getProviderSubscriptionId(), result.getProviderSubscriptionId());
        assertEquals(UserSubscriptionStatus.ACTIVE, result.getStatus());
        assertNull(result.getCheckoutUrl());
        assertEquals(UserSubscriptionStatus.ACTIVE, pendingSubscription.getStatus());
        assertSame(subscription, user.getSubscription());
        verify(userSubscriptionRepository).save(pendingSubscription);
        verify(userRepository).save(user);
        verify(mercadoPagoSubscriptionService, never()).createMonthlySubscription(any(), any(), any());
    }

    @ParameterizedTest
    @CsvSource({"cancelled, CANCELLED", "paused, PAUSED"})
    void initiateAuthenticatedUserPremiumSubscription_shouldCreateNewCheckoutAfterReconciliation(
            String providerStatus,
            UserSubscriptionStatus reconciledStatus
    ) {
        UserSubscriptionEntity pendingSubscription = mockPendingSubscription(providerStatus, null);
        UUID newSubscriptionId = UUID.randomUUID();
        String newProviderId = "new-subscription-id";
        String checkoutUrl = "https://example.com/new-checkout";
        user.setEmail("reader@example.com");
        when(subscriptionRepository.findByType(SubscriptionType.PREMIUM))
                .thenReturn(Optional.of(subscription));
        when(userSubscriptionRepository.save(any()))
                .thenAnswer(invocation -> {
                    UserSubscriptionEntity savedSubscription = invocation.getArgument(0);
                    if (savedSubscription.getIdExternal() == null) {
                        savedSubscription.setIdExternal(newSubscriptionId);
                    }
                    return savedSubscription;
                });
        when(mercadoPagoSubscriptionService.createMonthlySubscription(user.getEmail(), PREMIUM_PRICE, newSubscriptionId))
                .thenReturn(new MercadoPagoSubscriptionResponseDto(
                        newProviderId, newSubscriptionId.toString(), "pending", checkoutUrl
                ));

        PremiumSubscriptionCheckoutResponseDto result =
                subscriptionService.initiateAuthenticatedUserPremiumSubscription();

        assertEquals(reconciledStatus, pendingSubscription.getStatus());
        assertEquals(newSubscriptionId, result.getUserSubscriptionId());
        assertEquals(newProviderId, result.getProviderSubscriptionId());
        assertEquals(UserSubscriptionStatus.PENDING, result.getStatus());
        assertEquals(checkoutUrl, result.getCheckoutUrl());
        var reconciliationOrder = inOrder(userSubscriptionRepository, mercadoPagoSubscriptionService);
        reconciliationOrder.verify(userSubscriptionRepository).save(pendingSubscription);
        reconciliationOrder.verify(mercadoPagoSubscriptionService)
                .createMonthlySubscription(user.getEmail(), PREMIUM_PRICE, newSubscriptionId);
        verifyNoInteractions(userRepository);
    }

    @Test
    void getAuthenticatedUserSubscription_shouldReturnSubscription() {
        Authentication authentication = mock(Authentication.class);
        SecurityContext securityContext = mock(SecurityContext.class);

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(user);
        SecurityContextHolder.setContext(securityContext);

        user.setSubscription(subscription);
        when(subscriptionMapper.toResponseDto(subscription)).thenReturn(response);

        SubscriptionResponseDto result =
                subscriptionService.getAuthenticatedUserSubscription();

        assertEquals(response, result);
        verify(subscriptionMapper).toResponseDto(subscription);
    }

    @Test
    void getAuthenticatedUserSubscription_shouldThrow_whenUserNotAuthenticated() {
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(null);
        SecurityContextHolder.setContext(securityContext);

        assertThrows(
                AccessDeniedException.class,
                () -> subscriptionService.getAuthenticatedUserSubscription()
        );
    }

    @Test
    void getAuthenticatedUserSubscription_shouldThrow_whenPrincipalIsNotUserEntity() {
        Authentication authentication = mock(Authentication.class);
        SecurityContext securityContext = mock(SecurityContext.class);

        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn("not-a-user");
        SecurityContextHolder.setContext(securityContext);

        assertThrows(
                AccessDeniedException.class,
                () -> subscriptionService.getAuthenticatedUserSubscription()
        );
    }

    @Test
    void processMercadoPagoSubscriptionNotification_shouldActivateAuthorizedSubscription() {
        UUID userSubscriptionId = UUID.randomUUID();
        String providerSubscriptionId = "provider-subscription-id";

        UserSubscriptionEntity userSubscription =
                UserSubscriptionEntity.builder()
                        .idExternal(userSubscriptionId)
                        .user(user)
                        .subscription(subscription)
                        .provider("MERCADO_PAGO")
                        .providerSubscriptionId(providerSubscriptionId)
                        .status(UserSubscriptionStatus.PENDING)
                        .build();

        when(userSubscriptionRepository.findByProviderSubscriptionId(
                providerSubscriptionId
        )).thenReturn(Optional.of(userSubscription));

        when(mercadoPagoSubscriptionService.getSubscription(
                providerSubscriptionId
        )).thenReturn(
                new MercadoPagoSubscriptionResponseDto(
                        providerSubscriptionId,
                        userSubscriptionId.toString(),
                        "authorized",
                        null
                )
        );

        subscriptionService.processMercadoPagoSubscriptionNotification(
                providerSubscriptionId
        );

        assertEquals(
                UserSubscriptionStatus.ACTIVE,
                userSubscription.getStatus()
        );

        assertSame(
                subscription,
                user.getSubscription()
        );

        verify(userSubscriptionRepository)
                .save(userSubscription);

        verify(userRepository)
                .save(user);
    }
    @Test
    void processMercadoPagoSubscriptionNotification_shouldThrow_whenSubscriptionNotFound() {
        String providerSubscriptionId = "unknown-subscription-id";

        when(userSubscriptionRepository.findByProviderSubscriptionId(
                providerSubscriptionId
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> subscriptionService
                        .processMercadoPagoSubscriptionNotification(
                                providerSubscriptionId
                        )
        );

        verifyNoInteractions(mercadoPagoSubscriptionService);
        verify(userRepository, never()).save(any());
    }

    private UserSubscriptionEntity mockPendingSubscription(String providerStatus, String checkoutUrl) {
        UUID userId = UUID.randomUUID();
        UUID pendingSubscriptionId = UUID.randomUUID();
        String providerSubscriptionId = "pending-subscription-id";

        user.setIdExternal(userId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of())
        );
        UserSubscriptionEntity pendingSubscription = UserSubscriptionEntity.builder()
                .user(user)
                .subscription(subscription)
                .idExternal(pendingSubscriptionId)
                .status(UserSubscriptionStatus.PENDING)
                .providerSubscriptionId(providerSubscriptionId)
                .build();
        when(premiumProperties.getPrice()).thenReturn(PREMIUM_PRICE);
        when(premiumProperties.getBackUrl()).thenReturn("https://example.com/account");
        when(userSubscriptionRepository.findByUser_IdExternalAndStatus(userId, UserSubscriptionStatus.PENDING))
                .thenAnswer(invocation -> pendingSubscription.getStatus() == UserSubscriptionStatus.PENDING
                        ? Optional.of(pendingSubscription)
                        : Optional.empty());
        when(mercadoPagoSubscriptionService.getSubscription(providerSubscriptionId))
                .thenReturn(new MercadoPagoSubscriptionResponseDto(
                        providerSubscriptionId, pendingSubscriptionId.toString(), providerStatus, checkoutUrl
                ));
        return pendingSubscription;
    }
}
