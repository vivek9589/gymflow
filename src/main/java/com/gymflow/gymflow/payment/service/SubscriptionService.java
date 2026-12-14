package com.gymflow.gymflow.payment.service;

import com.gymflow.gymflow.payment.entity.Subscription;
import jakarta.transaction.Transactional;

import java.time.LocalDate;
import java.util.List;

public interface SubscriptionService {

    Subscription createSubscription(
            Long memberId,
            Long planId,
            Long gymId,
            LocalDate startDate
    );

    Subscription activateSubscription(Long subscriptionId);

    Subscription getSubscriptionById(Long subscriptionId);

    List<Subscription> getSubscriptionsForMember(Long memberId);

}