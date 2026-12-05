
package com.hisabkitab.backend.membership.application;

import com.hisabkitab.backend.membership.domain.MembershipRequestEntity;
import com.hisabkitab.backend.membership.domain.MembershipRequestStatus;
import com.hisabkitab.backend.membership.domain.MembershipStatus;
import com.hisabkitab.backend.membership.domain.OrganizationMemberEntity;
import com.hisabkitab.backend.membership.infrastructure.MembershipRequestRepository;
import com.hisabkitab.backend.membership.infrastructure.OrganizationMemberRepository;
import com.hisabkitab.backend.membership.interfaces.MembershipRequestRequest;
import com.hisabkitab.backend.membership.interfaces.MembershipRequestResponse;
import com.hisabkitab.backend.notification.application.NotificationService;
import com.hisabkitab.backend.notification.domain.NotificationType;
import com.hisabkitab.backend.organization.domain.OrganizationEntity;
import com.hisabkitab.backend.organization.domain.OrganizationRole;
import com.hisabkitab.backend.organization.infrastructure.OrganizationRepository;
import com.hisabkitab.backend.shared.exception.AlreadyExistsException;
import com.hisabkitab.backend.shared.exception.BadRequestException;
import com.hisabkitab.backend.shared.exception.NotFoundException;
import com.hisabkitab.backend.shared.response.ApiResponse;
import com.hisabkitab.backend.user.domain.UserEntity;
import com.hisabkitab.backend.user.infrastructure.UserRepository;
import com.hisabkitab.backend.utils.SecurityUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MembershipRequestServiceImpl
        implements MembershipRequestService {

    private final SecurityUtils securityUtils;

    private final MembershipRequestRepository membershipRequestRepository;

    private final OrganizationMemberRepository organizationMemberRepository;

    private final OrganizationRepository organizationRepository;

    private final UserRepository userRepository;

    private final NotificationService notificationService;


    // ============================================================
    // SEND REQUEST
    // ============================================================

    @Override
    @Transactional
    public ApiResponse<String> sendMembershipRequest(
            MembershipRequestRequest request) {

        UserEntity currentUser =
                securityUtils.getCurrentUser();

        // ============================================================
        // BASIC VALIDATION
        // ============================================================

        if (request == null) {
            throw new BadRequestException(
                    "Membership request is required."
            );
        }

        Long senderOrganizationId =
                request.getSenderOrganizationId();

        Long receiverUserId =
                request.getReceiverUserId();

        Long receiverOrganizationId =
                request.getReceiverOrganizationId();

        if (receiverUserId == null
                && receiverOrganizationId == null) {

            throw new BadRequestException(
                    "Either receiver user or receiver organization "
                            + "must be provided."
            );
        }

        if (receiverUserId != null
                && receiverOrganizationId != null) {

            throw new BadRequestException(
                    "Request cannot have both receiver user "
                            + "and receiver organization."
            );
        }

        // ============================================================
        // DETERMINE SENDER
        // ============================================================

        OrganizationEntity senderOrganization = null;

        if (senderOrganizationId != null) {

            senderOrganization =
                    organizationRepository
                            .findById(senderOrganizationId)
                            .orElseThrow(() ->
                                    new NotFoundException(
                                            "Sender organization not found."
                                    )
                            );

            validateOrganizationOwner(
                    senderOrganization.getId(),
                    currentUser
            );
        }

        // ============================================================
        // USER -> USER
        // ============================================================

        if (senderOrganization == null
                && receiverUserId != null) {

            UserEntity receiverUser =
                    userRepository
                            .findById(receiverUserId)
                            .orElseThrow(() ->
                                    new NotFoundException(
                                            "Receiver user not found."
                                    )
                            );

            if (currentUser.getId()
                    .equals(receiverUser.getId())) {

                throw new BadRequestException(
                        "You cannot send a request to yourself."
                );
            }

            boolean alreadyRequested =
                    membershipRequestRepository
                            .existsBySenderUserIdAndReceiverUserIdAndStatus(
                                    currentUser.getId(),
                                    receiverUser.getId(),
                                    MembershipRequestStatus.PENDING
                            );

            if (alreadyRequested) {
                throw new AlreadyExistsException(
                        "A pending request already exists for this user."
                );
            }

            MembershipRequestEntity membershipRequest =
                    MembershipRequestEntity.builder()
                            .senderUser(currentUser)
                            .senderOrganization(null)
                            .receiverUser(receiverUser)
                            .receiverOrganization(null)
                            .status(MembershipRequestStatus.PENDING)
                            .build();

            membershipRequestRepository.save(
                    membershipRequest
            );

            notificationService.sendNotification(
                    receiverUser,
                    null,
                    NotificationType.MEMBERSHIP_REQUEST,
                    "New Request",
                    currentUser.getName()
                            + " has sent you a request.",
                    membershipRequest.getId()
            );

            return successResponse(
                    "Request sent successfully."
            );
        }

        // ============================================================
        // USER -> ORGANIZATION
        // ============================================================

        if (senderOrganization == null
                && receiverOrganizationId != null) {

            OrganizationEntity receiverOrganization =
                    organizationRepository
                            .findById(receiverOrganizationId)
                            .orElseThrow(() ->
                                    new NotFoundException(
                                            "Receiver organization not found."
                                    )
                            );

            boolean alreadyMember =
                    organizationMemberRepository
                            .findByOrganizationIdAndUserIdAndStatus(
                                    receiverOrganization.getId(),
                                    currentUser.getId(),
                                    MembershipStatus.ACTIVE
                            )
                            .isPresent();

            if (alreadyMember) {

                throw new AlreadyExistsException(
                        "You are already an active member "
                                + "of this organization."
                );
            }

            boolean alreadyRequested =
                    membershipRequestRepository
                            .existsBySenderUserIdAndReceiverOrganizationIdAndStatus(
                                    currentUser.getId(),
                                    receiverOrganization.getId(),
                                    MembershipRequestStatus.PENDING
                            );

            if (alreadyRequested) {

                throw new AlreadyExistsException(
                        "You already have a pending "
                                + "request for this organization."
                );
            }

            MembershipRequestEntity membershipRequest =
                    MembershipRequestEntity.builder()
                            .senderUser(currentUser)
                            .senderOrganization(null)
                            .receiverUser(null)
                            .receiverOrganization(receiverOrganization)
                            .status(MembershipRequestStatus.PENDING)
                            .build();

            membershipRequestRepository.save(
                    membershipRequest
            );

            UserEntity organizationOwner =
                    receiverOrganization.getCreatedBy();

            if (organizationOwner != null) {

                notificationService.sendNotification(
                        organizationOwner,
                        receiverOrganization,
                        NotificationType.MEMBERSHIP_REQUEST,
                        "Organization Join Request",
                        currentUser.getName()
                                + " has requested to join "
                                + receiverOrganization
                                .getOrganizationName()
                                + ".",
                        membershipRequest.getId()
                );
            }

            return successResponse(
                    "Join request sent successfully."
            );
        }

        // ============================================================
        // ORGANIZATION -> USER
        // ============================================================

        if (senderOrganization != null
                && receiverUserId != null) {

            UserEntity receiverUser =
                    userRepository
                            .findById(receiverUserId)
                            .orElseThrow(() ->
                                    new NotFoundException(
                                            "Receiver user not found."
                                    )
                            );

            boolean alreadyMember =
                    organizationMemberRepository
                            .findByOrganizationIdAndUserIdAndStatus(
                                    senderOrganization.getId(),
                                    receiverUser.getId(),
                                    MembershipStatus.ACTIVE
                            )
                            .isPresent();

            if (alreadyMember) {

                throw new AlreadyExistsException(
                        "User is already a member "
                                + "of this organization."
                );
            }

            boolean alreadyRequested =
                    membershipRequestRepository
                            .existsBySenderOrganizationIdAndReceiverUserIdAndStatus(
                                    senderOrganization.getId(),
                                    receiverUser.getId(),
                                    MembershipRequestStatus.PENDING
                            );

            if (alreadyRequested) {

                throw new AlreadyExistsException(
                        "A pending invitation already exists "
                                + "for this user."
                );
            }

            MembershipRequestEntity membershipRequest =
                    MembershipRequestEntity.builder()
                            .senderUser(null)
                            .senderOrganization(senderOrganization)
                            .receiverUser(receiverUser)
                            .receiverOrganization(null)
                            .status(MembershipRequestStatus.PENDING)
                            .build();

            membershipRequestRepository.save(
                    membershipRequest
            );

            notificationService.sendNotification(
                    receiverUser,
                    senderOrganization,
                    NotificationType.ORGANIZATION_INVITATION,
                    "Organization Invitation",
                    senderOrganization.getOrganizationName()
                            + " has invited you "
                            + "to join their organization.",
                    membershipRequest.getId()
            );

            return successResponse(
                    "Invitation sent successfully."
            );
        }

        // ============================================================
        // ORGANIZATION -> ORGANIZATION
        // ============================================================

        if (senderOrganization != null
                && receiverOrganizationId != null) {

            OrganizationEntity receiverOrganization =
                    organizationRepository
                            .findById(receiverOrganizationId)
                            .orElseThrow(() ->
                                    new NotFoundException(
                                            "Receiver organization not found."
                                    )
                            );

            if (senderOrganization.getId()
                    .equals(receiverOrganization.getId())) {

                throw new BadRequestException(
                        "An organization cannot send a "
                                + "request to itself."
                );
            }

            boolean alreadyMember =
                    organizationMemberRepository
                            .existsByOrganizationIdAndMemberOrganizationIdAndStatus(
                                    receiverOrganization.getId(),
                                    senderOrganization.getId(),
                                    MembershipStatus.ACTIVE
                            );

            if (alreadyMember) {

                throw new AlreadyExistsException(
                        "This organization is already "
                                + "a member of the receiver organization."
                );
            }

            boolean alreadyRequested =
                    membershipRequestRepository
                            .existsBySenderOrganizationIdAndReceiverOrganizationIdAndStatus(
                                    senderOrganization.getId(),
                                    receiverOrganization.getId(),
                                    MembershipRequestStatus.PENDING
                            );

            if (alreadyRequested) {

                throw new AlreadyExistsException(
                        "A pending organization request "
                                + "already exists."
                );
            }

            MembershipRequestEntity membershipRequest =
                    MembershipRequestEntity.builder()
                            .senderUser(null)
                            .senderOrganization(senderOrganization)
                            .receiverUser(null)
                            .receiverOrganization(receiverOrganization)
                            .status(MembershipRequestStatus.PENDING)
                            .build();

            membershipRequestRepository.save(
                    membershipRequest
            );

            UserEntity receiverOrganizationOwner =
                    receiverOrganization.getCreatedBy();

            if (receiverOrganizationOwner != null) {

                notificationService.sendNotification(
                        receiverOrganizationOwner,
                        senderOrganization,
                        NotificationType.ORGANIZATION_INVITATION,
                        "Organization Request",
                        senderOrganization.getOrganizationName()
                                + " has sent a request to "
                                + receiverOrganization
                                .getOrganizationName()
                                + ".",
                        membershipRequest.getId()
                );
            }

            return successResponse(
                    "Organization request sent successfully."
            );
        }

        throw new BadRequestException(
                "Invalid membership request."
        );
    }


    // ============================================================
    // APPROVE
    // ============================================================

    @Override
    @Transactional
    public ApiResponse<String> approveMembershipRequest(
            Long requestId) {

        UserEntity currentUser =
                securityUtils.getCurrentUser();

        MembershipRequestEntity request =
                getPendingRequest(requestId);

        // ============================================================
        // USER -> USER
        // ============================================================

        if (request.getSenderUser() != null
                && request.getReceiverUser() != null) {

            UserEntity receiverUser =
                    request.getReceiverUser();

            if (!receiverUser.getId()
                    .equals(currentUser.getId())) {

                throw new BadRequestException(
                        "Only the receiver user can approve "
                                + "this request."
                );
            }

            request.setStatus(
                    MembershipRequestStatus.APPROVED
            );

            request.setProcessedBy(currentUser);

            request.setProcessedAt(
                    LocalDateTime.now()
            );

            membershipRequestRepository.save(request);

            notificationService.sendNotification(
                    request.getSenderUser(),
                    null,
                    NotificationType.MEMBERSHIP_APPROVED,
                    "Request Accepted",
                    currentUser.getName()
                            + " has accepted your request.",
                    request.getId()
            );

            return successResponse(
                    "Request approved successfully."
            );
        }

        // ============================================================
        // USER -> ORGANIZATION
        // ============================================================

        if (request.getSenderUser() != null
                && request.getReceiverOrganization() != null) {

            OrganizationEntity organization =
                    request.getReceiverOrganization();

            validateOrganizationOwner(
                    organization.getId(),
                    currentUser
            );

            UserEntity user =
                    request.getSenderUser();

            boolean alreadyMember =
                    organizationMemberRepository
                            .findByOrganizationIdAndUserIdAndStatus(
                                    organization.getId(),
                                    user.getId(),
                                    MembershipStatus.ACTIVE
                            )
                            .isPresent();

            if (alreadyMember) {

                throw new AlreadyExistsException(
                        "User is already an active member "
                                + "of this organization."
                );
            }

            OrganizationMemberEntity member =
                    OrganizationMemberEntity.builder()
                            .organization(organization)
                            .user(user)
                            .memberOrganization(null)
                            .role(OrganizationRole.WORKER)
                            .status(MembershipStatus.ACTIVE)
                            .createdBy(currentUser)
                            .joinedAt(LocalDateTime.now())
                            .build();

            organizationMemberRepository.save(member);

            request.setStatus(
                    MembershipRequestStatus.APPROVED
            );

            request.setProcessedBy(currentUser);

            request.setProcessedAt(
                    LocalDateTime.now()
            );

            membershipRequestRepository.save(request);

            notificationService.sendNotification(
                    user,
                    organization,
                    NotificationType.MEMBERSHIP_APPROVED,
                    "Membership Approved",
                    "Your request to join "
                            + organization.getOrganizationName()
                            + " has been approved.",
                    request.getId()
            );

            return successResponse(
                    "Membership request approved successfully."
            );
        }

        // ============================================================
        // ORGANIZATION -> USER
        // ============================================================

        if (request.getSenderOrganization() != null
                && request.getReceiverUser() != null) {

            OrganizationEntity organization =
                    request.getSenderOrganization();

            UserEntity invitedUser =
                    request.getReceiverUser();

            if (!invitedUser.getId()
                    .equals(currentUser.getId())) {

                throw new BadRequestException(
                        "Only the invited user can accept "
                                + "this invitation."
                );
            }

            boolean alreadyMember =
                    organizationMemberRepository
                            .findByOrganizationIdAndUserIdAndStatus(
                                    organization.getId(),
                                    invitedUser.getId(),
                                    MembershipStatus.ACTIVE
                            )
                            .isPresent();

            if (alreadyMember) {

                throw new AlreadyExistsException(
                        "User is already an active member "
                                + "of this organization."
                );
            }

            OrganizationMemberEntity member =
                    OrganizationMemberEntity.builder()
                            .organization(organization)
                            .user(invitedUser)
                            .memberOrganization(null)
                            .role(OrganizationRole.WORKER)
                            .status(MembershipStatus.ACTIVE)
                            .createdBy(currentUser)
                            .joinedAt(LocalDateTime.now())
                            .build();

            organizationMemberRepository.save(member);

            request.setStatus(
                    MembershipRequestStatus.APPROVED
            );

            request.setProcessedBy(currentUser);

            request.setProcessedAt(
                    LocalDateTime.now()
            );

            membershipRequestRepository.save(request);

            UserEntity organizationOwner =
                    organization.getCreatedBy();

            if (organizationOwner != null) {

                notificationService.sendNotification(
                        organizationOwner,
                        organization,
                        NotificationType.MEMBERSHIP_APPROVED,
                        "Invitation Accepted",
                        invitedUser.getName()
                                + " has accepted your invitation "
                                + "to join the organization.",
                        request.getId()
                );
            }

            return successResponse(
                    "Invitation accepted successfully."
            );
        }

        // ============================================================
        // ORGANIZATION -> ORGANIZATION
        // ============================================================

        if (request.getSenderOrganization() != null
                && request.getReceiverOrganization() != null) {

            OrganizationEntity senderOrganization =
                    request.getSenderOrganization();

            OrganizationEntity receiverOrganization =
                    request.getReceiverOrganization();

            validateOrganizationOwner(
                    receiverOrganization.getId(),
                    currentUser
            );

            boolean alreadyMember =
                    organizationMemberRepository
                            .existsByOrganizationIdAndMemberOrganizationIdAndStatus(
                                    receiverOrganization.getId(),
                                    senderOrganization.getId(),
                                    MembershipStatus.ACTIVE
                            );

            if (alreadyMember) {

                throw new AlreadyExistsException(
                        "Organization is already an active "
                                + "member of this organization."
                );
            }

            OrganizationMemberEntity member =
                    OrganizationMemberEntity.builder()
                            .organization(receiverOrganization)
                            .user(null)
                            .memberOrganization(senderOrganization)
                            .role(OrganizationRole.WORKER)
                            .status(MembershipStatus.ACTIVE)
                            .createdBy(currentUser)
                            .joinedAt(LocalDateTime.now())
                            .build();

            organizationMemberRepository.save(member);

            request.setStatus(
                    MembershipRequestStatus.APPROVED
            );

            request.setProcessedBy(currentUser);

            request.setProcessedAt(
                    LocalDateTime.now()
            );

            membershipRequestRepository.save(request);

            UserEntity senderOrganizationOwner =
                    senderOrganization.getCreatedBy();

            if (senderOrganizationOwner != null) {

                notificationService.sendNotification(
                        senderOrganizationOwner,
                        receiverOrganization,
                        NotificationType.MEMBERSHIP_APPROVED,
                        "Organization Request Accepted",
                        receiverOrganization.getOrganizationName()
                                + " has accepted your request to join.",
                        request.getId()
                );
            }

            return successResponse(
                    "Organization request approved successfully."
            );
        }

        throw new BadRequestException(
                "Invalid membership request."
        );
    }


    // ============================================================
    // REJECT
    // ============================================================

    @Override
    @Transactional
    public ApiResponse<String> rejectMembershipRequest(
            Long requestId) {

        UserEntity currentUser =
                securityUtils.getCurrentUser();

        MembershipRequestEntity request =
                getPendingRequest(requestId);

        // ============================================================
        // USER -> USER
        // ============================================================

        if (request.getSenderUser() != null
                && request.getReceiverUser() != null) {

            UserEntity senderUser =
                    request.getSenderUser();

            UserEntity receiverUser =
                    request.getReceiverUser();

            if (!receiverUser.getId()
                    .equals(currentUser.getId())) {

                throw new BadRequestException(
                        "Only the receiver user can reject "
                                + "this request."
                );
            }

            request.setStatus(
                    MembershipRequestStatus.REJECTED
            );

            request.setProcessedBy(currentUser);

            request.setProcessedAt(
                    LocalDateTime.now()
            );

            membershipRequestRepository.save(request);

            notificationService.sendNotification(
                    senderUser,
                    null,
                    NotificationType.MEMBERSHIP_REJECTED,
                    "Request Rejected",
                    currentUser.getName()
                            + " has rejected your request.",
                    request.getId()
            );

            return successResponse(
                    "Request rejected successfully."
            );
        }

        // ============================================================
        // USER -> ORGANIZATION
        // ============================================================

        if (request.getSenderUser() != null
                && request.getReceiverOrganization() != null) {

            UserEntity senderUser =
                    request.getSenderUser();

            OrganizationEntity receiverOrganization =
                    request.getReceiverOrganization();

            validateOrganizationOwner(
                    receiverOrganization.getId(),
                    currentUser
            );

            request.setStatus(
                    MembershipRequestStatus.REJECTED
            );

            request.setProcessedBy(currentUser);

            request.setProcessedAt(
                    LocalDateTime.now()
            );

            membershipRequestRepository.save(request);

            notificationService.sendNotification(
                    senderUser,
                    receiverOrganization,
                    NotificationType.MEMBERSHIP_REJECTED,
                    "Membership Request Rejected",
                    "Your request to join "
                            + receiverOrganization
                            .getOrganizationName()
                            + " has been rejected.",
                    request.getId()
            );

            return successResponse(
                    "Membership request rejected successfully."
            );
        }

        // ============================================================
        // ORGANIZATION -> USER
        // ============================================================

        if (request.getSenderOrganization() != null
                && request.getReceiverUser() != null) {

            OrganizationEntity senderOrganization =
                    request.getSenderOrganization();

            UserEntity receiverUser =
                    request.getReceiverUser();

            if (!receiverUser.getId()
                    .equals(currentUser.getId())) {

                throw new BadRequestException(
                        "Only the invited user can reject "
                                + "this invitation."
                );
            }

            request.setStatus(
                    MembershipRequestStatus.REJECTED
            );

            request.setProcessedBy(currentUser);

            request.setProcessedAt(
                    LocalDateTime.now()
            );

            membershipRequestRepository.save(request);

            UserEntity organizationOwner =
                    senderOrganization.getCreatedBy();

            if (organizationOwner != null) {

                notificationService.sendNotification(
                        organizationOwner,
                        senderOrganization,
                        NotificationType.MEMBERSHIP_REJECTED,
                        "Invitation Rejected",
                        receiverUser.getName()
                                + " has rejected your invitation "
                                + "to join "
                                + senderOrganization
                                .getOrganizationName()
                                + ".",
                        request.getId()
                );
            }

            return successResponse(
                    "Invitation rejected successfully."
            );
        }

        // ============================================================
        // ORGANIZATION -> ORGANIZATION
        // ============================================================

        if (request.getSenderOrganization() != null
                && request.getReceiverOrganization() != null) {

            OrganizationEntity senderOrganization =
                    request.getSenderOrganization();

            OrganizationEntity receiverOrganization =
                    request.getReceiverOrganization();

            validateOrganizationOwner(
                    receiverOrganization.getId(),
                    currentUser
            );

            request.setStatus(
                    MembershipRequestStatus.REJECTED
            );

            request.setProcessedBy(currentUser);

            request.setProcessedAt(
                    LocalDateTime.now()
            );

            membershipRequestRepository.save(request);

            UserEntity senderOrganizationOwner =
                    senderOrganization.getCreatedBy();

            if (senderOrganizationOwner != null) {

                notificationService.sendNotification(
                        senderOrganizationOwner,
                        receiverOrganization,
                        NotificationType.MEMBERSHIP_REJECTED,
                        "Organization Request Rejected",
                        receiverOrganization
                                .getOrganizationName()
                                + " has rejected your request.",
                        request.getId()
                );
            }

            return successResponse(
                    "Organization request rejected successfully."
            );
        }

        throw new BadRequestException(
                "Invalid membership request."
        );
    }


    // ============================================================
    // GET ORGANIZATION REQUESTS
    // ============================================================

    @Override
    public ApiResponse<List<MembershipRequestResponse>>
    getOrganizationRequests(
            Long organizationId) {

        UserEntity currentUser =
                securityUtils.getCurrentUser();

        validateOrganizationOwner(
                organizationId,
                currentUser
        );

        List<MembershipRequestResponse> response =
                membershipRequestRepository
                        .findAllByOrganizationIdAndStatus(
                                organizationId,
                                MembershipRequestStatus.PENDING
                        )
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return ApiResponse
                .<List<MembershipRequestResponse>>builder()
                .success(true)
                .message(
                        "Membership requests fetched successfully."
                )
                .data(response)
                .build();
    }


    // ============================================================
    // GET MY INVITATIONS
    // ============================================================

    @Override
    public ApiResponse<List<MembershipRequestResponse>> getMyInvitations() {

        UserEntity currentUser = securityUtils.getCurrentUser();

        List<Long> organizationIds =
                organizationRepository
                        .findAllByCreatedById(currentUser.getId())
                        .stream()
                        .map(OrganizationEntity::getId)
                        .toList();

        List<MembershipRequestResponse> response =
                membershipRequestRepository
                        .findAllReceivedRequests(
                                currentUser.getId(),
                                organizationIds.isEmpty()
                                        ? List.of(-1L)
                                        : organizationIds,
                                MembershipRequestStatus.PENDING
                        )
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return ApiResponse.<List<MembershipRequestResponse>>builder()
                .success(true)
                .message("Pending invitations fetched successfully.")
                .data(response)
                .build();
    }


    // ============================================================
    // GET MY JOIN REQUESTS
    // ============================================================

    @Override
    public ApiResponse<List<MembershipRequestResponse>>
    getMyJoinRequests() {

        UserEntity currentUser =
                securityUtils.getCurrentUser();

        List<MembershipRequestResponse> response =
                new ArrayList<>(
                        membershipRequestRepository
                                .findAllBySenderUser_IdAndReceiverOrganizationIsNotNull(currentUser.getId())
                                .stream()
                                .map(this::toResponse)
                                .toList()
                );

        /*
         * Also include organization-level requests
         * sent by organizations owned by this user.
         */

        List<OrganizationEntity> ownedOrganizations =
                organizationRepository
                        .findAllByCreatedById(
                                currentUser.getId()
                        );

        for (OrganizationEntity organization
                : ownedOrganizations) {

            response.addAll(
                    membershipRequestRepository
                            .findAllBySenderOrganization_IdAndReceiverOrganizationIsNotNull(organization.getId())
                            .stream()
                            .filter(request ->
                                    request.getSenderOrganization()
                                            .getId()
                                            .equals(organization.getId())
                            )
                            .map(this::toResponse)
                            .toList()
            );
        }

        return ApiResponse
                .<List<MembershipRequestResponse>>builder()
                .success(true)
                .message(
                        "Join requests fetched successfully."
                )
                .data(response)
                .build();
    }


    // ============================================================
    // HELPERS
    // ============================================================

    private MembershipRequestEntity getPendingRequest(
            Long requestId) {

        MembershipRequestEntity request =
                membershipRequestRepository
                        .findById(requestId)
                        .orElseThrow(() ->
                                new NotFoundException(
                                        "Membership request not found."
                                )
                        );

        if (request.getStatus()
                != MembershipRequestStatus.PENDING) {

            throw new AlreadyExistsException(
                    "Request has already been processed."
            );
        }

        return request;
    }


    private void validateOrganizationOwner(
            Long organizationId,
            UserEntity user) {

        OrganizationMemberEntity owner =
                organizationMemberRepository
                        .findByOrganizationIdAndUserIdAndStatus(
                                organizationId,
                                user.getId(),
                                MembershipStatus.ACTIVE
                        )
                        .orElseThrow(() ->
                                new NotFoundException(
                                        "You are not an active member "
                                                + "of this organization."
                                )
                        );

        if (owner.getRole()
                != OrganizationRole.OWNER) {

            throw new NotFoundException(
                    "Only organization owner can perform "
                            + "this operation."
            );
        }
    }


    private MembershipRequestResponse toResponse(
            MembershipRequestEntity request) {

        MembershipRequestResponse.MembershipRequestResponseBuilder builder =
                MembershipRequestResponse.builder()
                        .requestId(request.getId())
                        .status(request.getStatus())
                        .createdAt(request.getCreatedAt());

        // ============================================================
        // SENDER USER
        // ============================================================

        if (request.getSenderUser() != null) {

            builder
                    .senderUserId(
                            request.getSenderUser().getId()
                    )
                    .senderUserName(
                            request.getSenderUser().getName()
                    );
        }

        // ============================================================
        // SENDER ORGANIZATION
        // ============================================================

        if (request.getSenderOrganization() != null) {

            builder
                    .senderOrganizationId(
                            request.getSenderOrganization().getId()
                    )
                    .senderOrganizationName(
                            request.getSenderOrganization()
                                    .getOrganizationName()
                    );
        }

        // ============================================================
        // RECEIVER USER
        // ============================================================

        if (request.getReceiverUser() != null) {

            builder
                    .receiverUserId(
                            request.getReceiverUser().getId()
                    )
                    .receiverUserName(
                            request.getReceiverUser().getName()
                    );
        }

        // ============================================================
        // RECEIVER ORGANIZATION
        // ============================================================

        if (request.getReceiverOrganization() != null) {

            builder
                    .receiverOrganizationId(
                            request.getReceiverOrganization().getId()
                    )
                    .receiverOrganizationName(
                            request.getReceiverOrganization()
                                    .getOrganizationName()
                    );
        }

        return builder.build();
    }


    private ApiResponse<String> successResponse(
            String message) {

        return ApiResponse
                .<String>builder()
                .success(true)
                .message(message)
                .data(message)
                .build();
    }
}
