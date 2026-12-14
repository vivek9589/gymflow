package com.gymflow.gymflow.registration.repository;

import com.gymflow.gymflow.registration.entity.RegistrationRequest;
import com.gymflow.gymflow.registration.enums.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.Optional;

public interface RegistrationRepository extends
        JpaRepository<RegistrationRequest, Long>,
        JpaSpecificationExecutor<RegistrationRequest> {

    Optional<RegistrationRequest> findByIdAndDeletedFalse(Long id);

    boolean existsByPhoneAndGymIdAndDeletedFalse(
            String phone,
            Long gymId
    );

    boolean existsByPhoneAndGymIdAndRegistrationStatusAndDeletedFalse(
            String phone,
            Long gymId,
            RegistrationStatus status
    );

    boolean existsByPhoneAndGymIdAndRegistrationStatusInAndDeletedFalse(
            String phone,
            Long gymId,
            Collection<RegistrationStatus> statuses
    );

    Page<RegistrationRequest> findByGymIdAndDeletedFalse(
            Long gymId,
            Pageable pageable
    );
}