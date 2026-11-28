package com.icms.claim.event;

import com.icms.claim.entity.CustomerCache;
import com.icms.claim.entity.PolicyCache;
import com.icms.claim.repository.CustomerCacheRepository;
import com.icms.claim.repository.PolicyCacheRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class CustomerPolicyEventConsumer {

    private final CustomerCacheRepository customerCacheRepository;
    private final PolicyCacheRepository policyCacheRepository;

    public CustomerPolicyEventConsumer(
            CustomerCacheRepository customerCacheRepository,
            PolicyCacheRepository policyCacheRepository
    ) {
        this.customerCacheRepository = customerCacheRepository;
        this.policyCacheRepository = policyCacheRepository;
    }

    @RabbitListener(queues = "claim.customer.created.queue")
    public void handleCustomerCreated(CustomerCreatedEvent event) {

        CustomerCache customer = new CustomerCache();

        customer.setId(event.getCustomerId());
        customer.setCustomerNumber(event.getCustomerNumber());
        customer.setFirstName(event.getFirstName());
        customer.setLastName(event.getLastName());
        customer.setEmail(event.getEmail());
        customer.setPhone(event.getPhone());

        customerCacheRepository.save(customer);
    }

    @RabbitListener(queues = "claim.customer.updated.queue")
    public void handleCustomerUpdated(CustomerUpdatedEvent event) {

        CustomerCache customer =
                customerCacheRepository
                        .findById(event.getCustomerId())
                        .orElseGet(CustomerCache::new);

        customer.setId(event.getCustomerId());
        customer.setCustomerNumber(event.getCustomerNumber());
        customer.setFirstName(event.getFirstName());
        customer.setLastName(event.getLastName());
        customer.setEmail(event.getEmail());
        customer.setPhone(event.getPhone());

        customerCacheRepository.save(customer);
    }

    @RabbitListener(queues = "claim.customer.status.queue")
    public void handleCustomerStatusChanged(
            CustomerStatusChangedEvent event
    ) {

        // Currently CustomerCache does not store customer status.
        // Status handling will be added when Claim business rules
        // require customer activation state.
    }

    @RabbitListener(queues = "claim.policy.created.queue")
    public void handlePolicyCreated(PolicyCreatedEvent event) {

        PolicyCache policy = new PolicyCache();

        policy.setId(event.getPolicyId());
        policy.setPolicyNumber(event.getPolicyNumber());
        policy.setCustomerId(event.getCustomerId());
        policy.setPolicyType(event.getPolicyType());
        policy.setPremiumAmount(event.getPremiumAmount());
        policy.setCoverageAmount(event.getCoverageAmount());
        policy.setStartDate(event.getStartDate());
        policy.setEndDate(event.getEndDate());
        policy.setStatus(event.getStatus());

        policyCacheRepository.save(policy);
    }

    @RabbitListener(queues = "claim.policy.updated.queue")
    public void handlePolicyUpdated(PolicyUpdatedEvent event) {

        PolicyCache policy =
                policyCacheRepository
                        .findById(event.getPolicyId())
                        .orElseGet(PolicyCache::new);

        policy.setId(event.getPolicyId());
        policy.setPolicyNumber(event.getPolicyNumber());
        policy.setCustomerId(event.getCustomerId());
        policy.setPolicyType(event.getPolicyType());
        policy.setPremiumAmount(event.getPremiumAmount());
        policy.setCoverageAmount(event.getCoverageAmount());
        policy.setStartDate(event.getStartDate());
        policy.setEndDate(event.getEndDate());
        policy.setStatus(event.getStatus());

        policyCacheRepository.save(policy);
    }

    @RabbitListener(queues = "claim.policy.status.queue")
    public void handlePolicyStatusChanged(
            PolicyStatusChangedEvent event
    ) {

        policyCacheRepository.findById(event.getPolicyId())
                .ifPresent(policy -> {
                    policy.setStatus(event.getNewStatus());
                    policyCacheRepository.save(policy);
                });
    }
}