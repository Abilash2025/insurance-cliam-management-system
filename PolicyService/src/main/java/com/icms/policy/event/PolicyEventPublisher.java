package com.icms.policy.event;

import com.icms.policy.config.CorrelationIdUtil;
import com.icms.policy.entity.CustomerCache;
import com.icms.policy.entity.Policy;
import com.icms.policy.enums.PolicyStatus;
import com.icms.policy.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class PolicyEventPublisher {

    private static final String SOURCE =
            "policy-service";

    private final RabbitTemplate rabbitTemplate;

    public PolicyEventPublisher(
            RabbitTemplate rabbitTemplate
    ) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishPolicyCreated(
            Policy policy,
            CustomerCache customer
    ) {

        PolicyCreatedEvent event =
                new PolicyCreatedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("POLICY_CREATED");
        event.setSource(SOURCE);
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(
                CorrelationIdUtil.getCorrelationId()
        );

        populatePolicyData(
                event,
                policy,
                customer
        );

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.POLICY_EXCHANGE,
                RabbitMQConfig.POLICY_CREATED_ROUTING_KEY,
                event,
                new CorrelationData(
                        event.getEventId().toString()
                )
        );
    }
    
    public void publishPolicyUpdateRequested(
            Policy policy,
            CustomerCache customer
    ) {
        PolicyUpdateRequestedEvent event =
                new PolicyUpdateRequestedEvent();

        event.setEventId(UUID.randomUUID().toString());
        event.setEventType("POLICY_UPDATE_REQUESTED");
        event.setSource("policy-service");
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(
                CorrelationIdUtil.getCorrelationId()
        );

        event.setPolicyId(policy.getId());
        event.setPolicyNumber(policy.getPolicyNumber());
        event.setCustomerId(policy.getCustomerId());

        if (customer != null) {
            event.setCustomerNumber(customer.getCustomerNumber());
            event.setCustomerEmail(customer.getEmail());
            event.setCustomerName(
                    customer.getFirstName()
                            + " "
                            + customer.getLastName()
            );
        }

        event.setPolicyType(policy.getPendingPolicyType());
        event.setPremiumAmount(policy.getPendingPremiumAmount());
        event.setCoverageAmount(policy.getPendingCoverageAmount());
        event.setStartDate(policy.getPendingStartDate());
        event.setEndDate(policy.getPendingEndDate());
        event.setStatus(policy.getStatus().name());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.POLICY_EXCHANGE,
                RabbitMQConfig.POLICY_UPDATE_REQUESTED_ROUTING_KEY,
                event
        );
    }

    public void publishPolicyUpdated(
            Policy policy,
            CustomerCache customer
    ) {

        PolicyUpdatedEvent event =
                new PolicyUpdatedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("POLICY_UPDATED");
        event.setSource(SOURCE);
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(
                CorrelationIdUtil.getCorrelationId()
        );

        populatePolicyData(
                event,
                policy,
                customer
        );

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.POLICY_EXCHANGE,
                RabbitMQConfig.POLICY_UPDATED_ROUTING_KEY,
                event,
                new CorrelationData(
                        event.getEventId().toString()
                )
        );
    }

    public void publishPolicyStatusChanged(
            Policy policy,
            CustomerCache customer,
            PolicyStatus oldStatus
    ) {

        PolicyStatusChangedEvent event =
                new PolicyStatusChangedEvent();

        event.setEventId(UUID.randomUUID());
        event.setEventType("POLICY_STATUS_CHANGED");
        event.setSource(SOURCE);
        event.setTimestamp(LocalDateTime.now());
        event.setCorrelationId(
                CorrelationIdUtil.getCorrelationId()
        );

        event.setPolicyId(policy.getId());
        event.setPolicyNumber(policy.getPolicyNumber());

        event.setCustomerId(policy.getCustomerId());

        if (customer != null) {
            event.setCustomerNumber(
                    customer.getCustomerNumber()
            );
        }
        event.setCustomerEmail(customer.getEmail());
        event.setOldStatus(oldStatus.toString());
        event.setNewStatus(policy.getStatus().toString());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.POLICY_EXCHANGE,
                RabbitMQConfig.POLICY_STATUS_ROUTING_KEY,
                event,
                new CorrelationData(
                        event.getEventId().toString()
                )
        );
    }

    private void populatePolicyData(
            PolicyCreatedEvent event,
            Policy policy,
            CustomerCache customer
    ) {

        event.setPolicyId(policy.getId());
        event.setPolicyNumber(policy.getPolicyNumber());

        event.setCustomerId(policy.getCustomerId());

        if (customer != null) {
            event.setCustomerNumber(
                    customer.getCustomerNumber()
            );

            event.setCustomerEmail(
                    customer.getEmail()
            );

            event.setCustomerName(
                    customer.getFirstName()
                            + " "
                            + customer.getLastName()
            );
        }
        
        event.setPolicyType(policy.getPolicyType());
        event.setPremiumAmount(policy.getPremiumAmount());
        event.setCoverageAmount(policy.getCoverageAmount());
        event.setStartDate(policy.getStartDate());
        event.setEndDate(policy.getEndDate());
        event.setStatus(policy.getStatus().toString());
    }

    private void populatePolicyData(
            PolicyUpdatedEvent event,
            Policy policy,
            CustomerCache customer
    ) {

        event.setPolicyId(policy.getId());
        event.setPolicyNumber(policy.getPolicyNumber());

        event.setCustomerId(policy.getCustomerId());

        if (customer != null) {
            event.setCustomerNumber(
                    customer.getCustomerNumber()
            );

            event.setCustomerEmail(
                    customer.getEmail()
            );

            event.setCustomerName(
                    customer.getFirstName()
                            + " "
                            + customer.getLastName()
            );
        }
        event.setPolicyType(policy.getPolicyType());
        event.setPremiumAmount(policy.getPremiumAmount());
        event.setCoverageAmount(policy.getCoverageAmount());
        event.setStartDate(policy.getStartDate());
        event.setEndDate(policy.getEndDate());
        event.setStatus(policy.getStatus().toString());
    }
    

}