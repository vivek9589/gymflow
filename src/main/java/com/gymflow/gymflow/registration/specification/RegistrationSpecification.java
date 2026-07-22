package com.gymflow.gymflow.registration.specification;

import com.gymflow.gymflow.registration.entity.RegistrationRequest;
import com.gymflow.gymflow.registration.enums.PaymentStatus;
import com.gymflow.gymflow.registration.enums.RegistrationStatus;
import org.springframework.data.jpa.domain.Specification;

public class RegistrationSpecification {

    private RegistrationSpecification() {}

    public static Specification<RegistrationRequest> belongsToGym(Long gymId) {

        return (root, query, cb) ->
                cb.equal(root.get("gym").get("id"), gymId);

    }

    public static Specification<RegistrationRequest> hasStatus(
            RegistrationStatus status) {

        return (root, query, cb) ->

                status == null

                        ? cb.conjunction()

                        : cb.equal(root.get("registrationStatus"), status);

    }

    public static Specification<RegistrationRequest> hasPaymentStatus(
            PaymentStatus paymentStatus) {

        return (root, query, cb) ->

                paymentStatus == null

                        ? cb.conjunction()

                        : cb.equal(root.get("paymentStatus"), paymentStatus);

    }

    public static Specification<RegistrationRequest> search(String keyword) {

        return (root, query, cb) -> {

            if (keyword == null || keyword.isBlank()) {
                return cb.conjunction();
            }

            String value = "%" + keyword.toLowerCase() + "%";

            return cb.or(

                    cb.like(
                            cb.lower(root.get("name")),
                            value
                    ),

                    cb.like(
                            cb.lower(root.get("phone")),
                            value
                    ),

                    cb.like(
                            cb.lower(root.get("email")),
                            value
                    )

            );

        };

    }

}