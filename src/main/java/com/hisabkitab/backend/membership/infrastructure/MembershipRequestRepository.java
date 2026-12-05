
package com.hisabkitab.backend.membership.infrastructure;

import com.hisabkitab.backend.membership.domain.MembershipRequestEntity;
import com.hisabkitab.backend.membership.domain.MembershipRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MembershipRequestRepository
        extends JpaRepository<MembershipRequestEntity, Long> {

    // ----------------------------------
    // RECEIVED REQUESTS
    // ----------------------------------

    // Requests received by an organization
    List<MembershipRequestEntity> findAllByReceiverOrganization_IdAndStatus(
            Long organizationId,
            MembershipRequestStatus status
    );

    // Requests received by a user
    List<MembershipRequestEntity> findAllByReceiverUser_IdAndStatus(
            Long userId,
            MembershipRequestStatus status
    );


    // ----------------------------------
    // SENT REQUESTS
    // ----------------------------------

    // Requests sent by a user
    List<MembershipRequestEntity> findAllBySenderUserIdAndStatus(
            Long userId,
            MembershipRequestStatus status
    );

    // Requests sent by an organization
    List<MembershipRequestEntity> findAllBySenderOrganizationIdAndStatus(
            Long organizationId,
            MembershipRequestStatus status
    );

    @Query("""
        SELECT request
        FROM MembershipRequestEntity request
        WHERE request.receiverOrganization.id = :organizationId
        AND request.status = :status
        """)
    List<MembershipRequestEntity> findAllByOrganizationIdAndStatus(
            @Param("organizationId") Long organizationId,
            @Param("status") MembershipRequestStatus status
    );
    // ----------------------------------
    // DUPLICATE REQUEST VALIDATION
    // ----------------------------------

    // User -> User
    boolean existsBySenderUserIdAndReceiverUserIdAndStatus(
            Long senderUserId,
            Long receiverUserId,
            MembershipRequestStatus status
    );

    // User -> Organization
    boolean existsBySenderUserIdAndReceiverOrganizationIdAndStatus(
            Long senderUserId,
            Long receiverOrganizationId,
            MembershipRequestStatus status
    );

    // Organization -> User
    boolean existsBySenderOrganizationIdAndReceiverUserIdAndStatus(
            Long senderOrganizationId,
            Long receiverUserId,
            MembershipRequestStatus status
    );

    // Organization -> Organization
    boolean existsBySenderOrganizationIdAndReceiverOrganizationIdAndStatus(
            Long senderOrganizationId,
            Long receiverOrganizationId,
            MembershipRequestStatus status
    );
    // User receives organization invitations
    List<MembershipRequestEntity>
    findAllByReceiverUser_IdAndSenderOrganizationIsNotNull(Long userId);

    // User sends organization join requests
    List<MembershipRequestEntity>
    findAllBySenderUser_IdAndReceiverOrganizationIsNotNull(Long userId);
    // Organization sends organization join requests

    List<MembershipRequestEntity>
    findAllByReceiverOrganization_IdAndSenderOrganizationIsNotNull(
            Long organizationId
    );

    List<MembershipRequestEntity>
    findAllBySenderOrganization_IdAndReceiverOrganizationIsNotNull(
            Long organizationId
    );

    @Query("""
    SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END
    FROM MembershipRequestEntity m
    WHERE m.senderOrganization.id = :organizationId
      AND m.receiverUser.id = :userId
      AND m.status = :status
    """)
    boolean existsByOrganizationIdAndUserIdAndStatus(
            @Param("organizationId") Long organizationId,
            @Param("userId") Long userId,
            @Param("status") MembershipRequestStatus status
    );

    @Query("""
    SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END
    FROM MembershipRequestEntity m
    WHERE m.senderUser.id = :userId
      AND m.receiverOrganization.id = :organizationId
      AND m.status = :status
    """)
    boolean existsByUserIdAndOrganizationIdAndStatus(
            @Param("userId") Long userId,
            @Param("organizationId") Long organizationId,
            @Param("status") MembershipRequestStatus status
    );
    @Query("""
    SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END
    FROM MembershipRequestEntity m
    WHERE m.senderOrganization.id = :organizationId
      AND m.receiverOrganization.id = :memberOrganizationId
      AND m.status = :status
    """)
    boolean existsByOrganizationIdAndMemberOrganizationIdAndStatus(
            @Param("organizationId") Long organizationId,
            @Param("memberOrganizationId") Long memberOrganizationId,
            @Param("status") MembershipRequestStatus status
    );


    // I am add single call for API call
    @Query("""
    SELECT mr
    FROM MembershipRequestEntity mr
    WHERE mr.status = :status
    AND (
        mr.receiverUser.id = :userId
        OR mr.receiverOrganization.id IN :organizationIds
    )
""")
    List<MembershipRequestEntity> findAllReceivedRequests(
            @Param("userId") Long userId,
            @Param("organizationIds") List<Long> organizationIds,
            @Param("status") MembershipRequestStatus status
    );
}
