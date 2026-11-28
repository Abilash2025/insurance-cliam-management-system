package com.icms.claim.event;

import com.icms.claim.entity.Claim;
import com.icms.claim.entity.CustomerCache;
import com.icms.claim.entity.PolicyCache;
import com.icms.claim.config.CorrelationIdUtil;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class ClaimEventPublisher {

    private static final String EXCHANGE = "claim.exchange";

    private final RabbitTemplate rabbitTemplate;

    public ClaimEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishClaimCreated(
            Claim claim,
            CustomerCache customer,
            PolicyCache policy
    ) {

        ClaimCreatedEvent event = new ClaimCreatedEvent();

        UUID eventId = UUID.randomUUID();

        event.setEventId(eventId);
        event.setEventType("CLAIM_CREATED");
        event.setSource("claim-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(CorrelationIdUtil.getCorrelationId());

        populateClaimData(event, claim, customer, policy);

        publish(
                "claim.created",
                eventId,
                event
        );
    }

    public void publishClaimUpdated(
            Claim claim,
            CustomerCache customer,
            PolicyCache policy
    ) {

        ClaimUpdatedEvent event = new ClaimUpdatedEvent();

        UUID eventId = UUID.randomUUID();

        event.setEventId(eventId);
        event.setEventType("CLAIM_UPDATED");
        event.setSource("claim-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(CorrelationIdUtil.getCorrelationId());

        populateClaimData(event, claim, customer, policy);

        publish(
                "claim.updated",
                eventId,
                event
        );
    }

    public void publishClaimStatusChanged(
            Claim claim,
            CustomerCache customer,
            PolicyCache policy,
            String oldStatus
    ) {

        ClaimStatusChangedEvent event = new ClaimStatusChangedEvent();

        UUID eventId = UUID.randomUUID();

        event.setEventId(eventId);
        event.setEventType("CLAIM_STATUS_CHANGED");
        event.setSource("claim-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(CorrelationIdUtil.getCorrelationId());

        event.setClaimId(claim.getId());
        event.setClaimNumber(claim.getClaimNumber());

        event.setCustomerId(customer.getId());
        event.setCustomerNumber(customer.getCustomerNumber());
        event.setCustomerName(
                customer.getFirstName() + " " + customer.getLastName()
        );
        event.setCustomerEmail(customer.getEmail());

        event.setPolicyId(policy.getId());
        event.setPolicyNumber(policy.getPolicyNumber());
        event.setPolicyType(policy.getPolicyType());

        event.setOldStatus(oldStatus);
        event.setNewStatus(claim.getStatus().name());

        publish(
                "claim.status",
                eventId,
                event
        );
    }

    private void populateClaimData(
            ClaimCreatedEvent event,
            Claim claim,
            CustomerCache customer,
            PolicyCache policy
    ) {

        event.setClaimId(claim.getId());
        event.setClaimNumber(claim.getClaimNumber());

        event.setCustomerId(customer.getId());
        event.setCustomerNumber(customer.getCustomerNumber());
        event.setCustomerName(
                customer.getFirstName() + " " + customer.getLastName()
        );
        event.setCustomerEmail(customer.getEmail());

        event.setPolicyId(policy.getId());
        event.setPolicyNumber(policy.getPolicyNumber());
        event.setPolicyType(policy.getPolicyType());

        event.setClaimType(claim.getClaimType());
        event.setClaimAmount(claim.getClaimAmount());
        event.setDescription(claim.getDescription());
        event.setIncidentDate(claim.getIncidentDate());
        event.setStatus(claim.getStatus().name());
    }

    private void populateClaimData(
            ClaimUpdatedEvent event,
            Claim claim,
            CustomerCache customer,
            PolicyCache policy
    ) {

        event.setClaimId(claim.getId());
        event.setClaimNumber(claim.getClaimNumber());

        event.setCustomerId(customer.getId());
        event.setCustomerNumber(customer.getCustomerNumber());
        event.setCustomerName(
                customer.getFirstName() + " " + customer.getLastName()
        );
        event.setCustomerEmail(customer.getEmail());

        event.setPolicyId(policy.getId());
        event.setPolicyNumber(policy.getPolicyNumber());
        event.setPolicyType(policy.getPolicyType());

        event.setClaimType(claim.getClaimType());
        event.setClaimAmount(claim.getClaimAmount());
        event.setDescription(claim.getDescription());
        event.setIncidentDate(claim.getIncidentDate());
        event.setStatus(claim.getStatus().name());
    }

    private void publish(
            String routingKey,
            UUID eventId,
            Object event
    ) {

        CorrelationData correlationData =
                new CorrelationData(eventId.toString());

        rabbitTemplate.convertAndSend(
                EXCHANGE,
                routingKey,
                event,
                correlationData
        );
    }
}