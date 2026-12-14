package com.gymflow.gymflow.payment.service.impl;



import com.gymflow.gymflow.common.exception.PlanNotFoundException;
import com.gymflow.gymflow.common.exception.SubscriptionNotFoundException;
import com.gymflow.gymflow.payment.entity.Subscription;
import com.gymflow.gymflow.payment.enums.SubscriptionStatus;
import com.gymflow.gymflow.payment.repository.SubscriptionRepository;
import com.gymflow.gymflow.payment.service.SubscriptionService;
import com.gymflow.gymflow.plan.entity.Plan;
import com.gymflow.gymflow.plan.repository.PlanRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final PlanRepository planRepository;


    @Override
    @Transactional
    public Subscription createSubscription(
            Long memberId,
            Long planId,
            Long gymId,
            LocalDate startDate
    ) {

        log.info(
                "Creating subscription for memberId={}, planId={}",
                memberId,
                planId
        );

        Plan plan = planRepository.findById(planId)
                .orElseThrow(() ->
                        new PlanNotFoundException("Selected plan not found"));

        LocalDate actualStartDate =
                startDate != null ? startDate : LocalDate.now();

        LocalDate endDate =
                actualStartDate.plusDays(plan.getDurationInDays());

        Subscription subscription = Subscription.builder()
                .memberId(memberId)
                .planId(planId)
                .gymId(gymId)
                .startDate(actualStartDate)
                .endDate(endDate)
                .totalAmount(plan.getPrice())
                .status(SubscriptionStatus.PENDING)
                .build();

        Subscription savedSubscription =
                subscriptionRepository.save(subscription);

        log.info(
                "Subscription {} created successfully with status {}",
                savedSubscription.getId(),
                savedSubscription.getStatus()
        );

        return savedSubscription;
    }

    @Override
    @Transactional
    public Subscription activateSubscription(Long subscriptionId) {

        Subscription subscription = getSubscriptionById(subscriptionId);

        subscription.setStatus(SubscriptionStatus.ACTIVE);

        return subscriptionRepository.save(subscription);
    }


    @Override
    public Subscription getSubscriptionById(Long subscriptionId) {

        return subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() ->
                        new SubscriptionNotFoundException(
                                "Subscription not found with id : "
                                        + subscriptionId
                        ));
    }

    @Override
    public List<Subscription> getSubscriptionsForMember(Long memberId) {
        log.info("Fetching subscriptions for memberId={}", memberId);

        return subscriptionRepository.findByMemberId(memberId)
                .orElseThrow(() -> new SubscriptionNotFoundException(
                        "No subscriptions found for memberId: " + memberId
                ));
    }

}
