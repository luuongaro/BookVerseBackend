package com.grupo3.BookVerse.features.friends.service;

import com.grupo3.BookVerse.common.exception.BadRequestException;
import com.grupo3.BookVerse.common.exception.DuplicateResourceException;
import com.grupo3.BookVerse.common.exception.ResourceNotFoundException;
import com.grupo3.BookVerse.features.friends.domain.FriendshipEntity;
import com.grupo3.BookVerse.features.friends.dto.FriendshipDto;
import com.grupo3.BookVerse.features.friends.repository.FriendshipRepository;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import com.grupo3.BookVerse.features.users.domain.UserStatus;
import com.grupo3.BookVerse.features.users.repository.UserRepository;
import com.grupo3.BookVerse.infrastructure.notifications.SocialMailRequested;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FriendshipServiceImpl {

    private final FriendshipRepository friendships;
    private final UserRepository users;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public FriendshipDto relationship(UUID userId) {
        UserEntity me = current();
        UserEntity other = target(userId);

        if (Objects.equals(me.getId(), other.getId())) {
            throw new BadRequestException(
                    "Cannot befriend yourself"
            );
        }

        long low = Math.min(me.getId(), other.getId());
        long high = Math.max(me.getId(), other.getId());

        return friendships.findPair(low, high)
                .map(friendship -> dto(friendship, me))
                .orElse(
                        new FriendshipDto(
                                null,
                                other.getIdExternal(),
                                other.getProfileUsername(),
                                "NONE",
                                null
                        )
                );
    }

    @Transactional
    public FriendshipDto request(UUID userId) {
        UserEntity me = current();
        UserEntity other = target(userId);

        if (Objects.equals(me.getId(), other.getId())) {
            throw new BadRequestException(
                    "Cannot befriend yourself"
            );
        }

        long low = Math.min(me.getId(), other.getId());
        long high = Math.max(me.getId(), other.getId());

        // Lock both users in a consistent order so simultaneous
        // reciprocal requests cannot create duplicates.
        UserEntity lower = users.lockActiveUser(low)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );

        UserEntity higher = users.lockActiveUser(high)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );

        if (friendships.findPairForUpdate(low, high).isPresent()) {
            throw new DuplicateResourceException(
                    "Friendship or request already exists"
            );
        }

        FriendshipEntity friendship = new FriendshipEntity();
        friendship.setIdExternal(UUID.randomUUID());
        friendship.setUserLow(lower);
        friendship.setUserHigh(higher);

        friendship.setRequester(
                Objects.equals(me.getId(), low)
                        ? lower
                        : higher
        );

        friendship.setStatus(
                FriendshipEntity.Status.PENDING
        );

        friendship.setCreatedAt(LocalDateTime.now());
        friendship.setUpdatedAt(friendship.getCreatedAt());

        FriendshipEntity saved =
                friendships.save(friendship);

        events.publishEvent(
                new SocialMailRequested(
                        other.getEmail(),
                        other.getProfileUsername(),
                        me.getProfileUsername(),
                        null
                )
        );

        return dto(saved, me);
    }

    @Transactional(readOnly = true)
    public List<FriendshipDto> pending() {
        UserEntity me = current();

        return friendships.findForUser(
                        me.getId(),
                        FriendshipEntity.Status.PENDING
                )
                .stream()
                .filter(friendship ->
                        !Objects.equals(
                                friendship.getRequester().getId(),
                                me.getId()
                        )
                )
                .map(friendship ->
                        dto(friendship, me)
                )
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FriendshipDto> friends() {
        UserEntity me = current();

        return friendships.findActiveFriendsForUser(
                        me.getId(),
                        FriendshipEntity.Status.ACCEPTED,
                        UserStatus.ACTIVE
                )
                .stream()
                .map(friendship -> dto(friendship, me))
                .toList();
    }

    @Transactional
    public void respond(UUID id, boolean accept) {
        UserEntity me = current();

        FriendshipEntity friendship =
                friendships.findByExternalForUpdate(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Request not found"
                                )
                        );

        boolean isParticipant =
                Objects.equals(
                        friendship.getUserLow().getId(),
                        me.getId()
                )
                        || Objects.equals(
                        friendship.getUserHigh().getId(),
                        me.getId()
                );

        boolean isRequester =
                Objects.equals(
                        friendship.getRequester().getId(),
                        me.getId()
                );

        if (!isParticipant || isRequester) {
            throw new AccessDeniedException(
                    "Only the recipient can respond"
            );
        }

        if (friendship.getStatus()
                != FriendshipEntity.Status.PENDING) {
            throw new BadRequestException(
                    "Request is no longer pending"
            );
        }

        if (accept) {
            friendship.setStatus(
                    FriendshipEntity.Status.ACCEPTED
            );
            friendship.setUpdatedAt(LocalDateTime.now());
        } else {
            friendships.delete(friendship);
        }
    }

    @Transactional
    public void remove(UUID id) {
        UserEntity me = current();

        FriendshipEntity friendship =
                friendships.findByExternalForUpdate(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Friendship not found"
                                )
                        );

        boolean isParticipant =
                Objects.equals(
                        friendship.getUserLow().getId(),
                        me.getId()
                )
                        || Objects.equals(
                        friendship.getUserHigh().getId(),
                        me.getId()
                );

        if (!isParticipant) {
            throw new AccessDeniedException(
                    "Not a participant"
            );
        }

        boolean isPending =
                friendship.getStatus()
                        == FriendshipEntity.Status.PENDING;

        boolean isRequester =
                Objects.equals(
                        friendship.getRequester().getId(),
                        me.getId()
                );

        if (isPending && !isRequester) {
            throw new AccessDeniedException(
                    "Only the sender can cancel"
            );
        }

        friendships.delete(friendship);
    }

    private UserEntity current() {
        var authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !(authentication.getPrincipal()
                instanceof UserEntity user)) {
            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        return user;
    }

    private UserEntity target(UUID id) {
        return users.findByIdExternalAndStatus(
                        id,
                        UserStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );
    }

    private FriendshipDto dto(
            FriendshipEntity friendship,
            UserEntity me
    ) {
        UserEntity other =
                Objects.equals(
                        friendship.getUserLow().getId(),
                        me.getId()
                )
                        ? friendship.getUserHigh()
                        : friendship.getUserLow();

        String state;

        if (friendship.getStatus()
                == FriendshipEntity.Status.ACCEPTED) {
            state = "FRIENDS";
        } else if (Objects.equals(
                friendship.getRequester().getId(),
                me.getId()
        )) {
            state = "OUTGOING";
        } else {
            state = "INCOMING";
        }

        return new FriendshipDto(
                friendship.getIdExternal(),
                other.getIdExternal(),
                other.getProfileUsername(),
                state,
                friendship.getCreatedAt()
        );
    }
}