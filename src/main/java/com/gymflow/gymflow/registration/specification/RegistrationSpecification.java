package com.gymflow.gymflow.registration.specification;

import com.gymflow.gymflow.registration.entity.RegistrationRequest;
import com.gymflow.gymflow.registration.enums.PaymentStatus;
import com.gymflow.gymflow.registration.enums.RegistrationStatus;
import org.springframework.data.jpa.domain.Specification;

public final class RegistrationSpecification {

    private RegistrationSpecification() {
    }

    /**
     * Builds the complete specification used by
     * Registration Listing API.
     */
    public static Specification<RegistrationRequest> build(
            Long gymId,
            RegistrationStatus registrationStatus,
            PaymentStatus paymentStatus,
            String search
    ) {

        return Specification
                .where(notDeleted())
                .and(belongsToGym(gymId))
                .and(hasRegistrationStatus(registrationStatus))
                .and(hasPaymentStatus(paymentStatus))
                .and(search(search))
                .and(orderByNewest());

    }

    /**
     * Ignore soft deleted registrations.
     */
    public static Specification<RegistrationRequest> notDeleted() {

        return (root, query, cb) ->
                cb.isFalse(root.get("deleted"));

    }

    /**
     * Returns registrations belonging to a gym.
     */
    public static Specification<RegistrationRequest> belongsToGym(
            Long gymId
    ) {

        return (root, query, cb) ->
                cb.equal(
                        root.get("gym").get("id"),
                        gymId
                );

    }

    /**
     * Filter by registration status.
     */
    public static Specification<RegistrationRequest> hasRegistrationStatus(
            RegistrationStatus status
    ) {

        return (root, query, cb) ->

                status == null

                        ? cb.conjunction()

                        : cb.equal(
                        root.get("registrationStatus"),
                        status
                );

    }

    /**
     * Filter by payment status.
     */
    public static Specification<RegistrationRequest> hasPaymentStatus(
            PaymentStatus paymentStatus
    ) {

        return (root, query, cb) ->

                paymentStatus == null

                        ? cb.conjunction()

                        : cb.equal(
                        root.get("paymentStatus"),
                        paymentStatus
                );

    }

    /**
     * Search by name, phone or email.
     */
    public static Specification<RegistrationRequest> search(
            String keyword
    ) {

        return (root, query, cb) -> {

            if (keyword == null || keyword.isBlank()) {
                return cb.conjunction();
            }

            String value = "%" + keyword.trim().toLowerCase() + "%";

            return cb.or(

                    cb.like(
                            cb.lower(root.get("name")),
                            value
                    ),

                    cb.like(
                            root.get("phone"),
                            "%" + keyword.trim() + "%"
                    ),

                    cb.like(
                            cb.lower(
                                    cb.coalesce(
                                            root.get("email"),
                                            ""
                                    )
                            ),
                            value
                    )

            );

        };

    }

    /**
     * Always show newest registrations first.
     */
    public static Specification<RegistrationRequest> orderByNewest() {

        return (root, query, cb) -> {

            if (query != null) {
                query.orderBy(
                        cb.desc(root.get("createdAt"))
                );
            }

            return cb.conjunction();

        };

    }

}