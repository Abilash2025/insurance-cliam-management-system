package com.icms.policy.event;

import com.icms.policy.entity.CustomerCache;
import com.icms.policy.repository.CustomerCacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class CustomerEventConsumer {

    private static final Logger logger =
            LoggerFactory.getLogger(CustomerEventConsumer.class);

    private final CustomerCacheRepository customerCacheRepository;

    public CustomerEventConsumer(
            CustomerCacheRepository customerCacheRepository
    ) {
        this.customerCacheRepository =
                customerCacheRepository;
    }

    @RabbitListener(
            queues = "policy.customer.created.queue"
    )
    public void handleCustomerCreated(
            CustomerCreatedEvent event
    ) {

        logger.info(
                "Received CUSTOMER_CREATED event. eventId={}, customerId={}",
                event.getEventId(),
                event.getCustomerId()
        );

        CustomerCache customerCache =
                new CustomerCache();

        customerCache.setId(
                event.getCustomerId()
        );

        customerCache.setCustomerNumber(
                event.getCustomerNumber()
        );

        customerCache.setFirstName(
                event.getFirstName()
        );

        customerCache.setLastName(
                event.getLastName()
        );

        customerCache.setEmail(
                event.getEmail()
        );

        customerCache.setPhone(
                event.getPhone()
        );

        customerCache.setAddress(
                event.getAddress()
        );

        customerCacheRepository.save(
                customerCache
        );

        logger.info(
                "Customer cache created successfully. customerId={}",
                event.getCustomerId()
        );
    }

    @RabbitListener(
            queues = "policy.customer.updated.queue"
    )
    public void handleCustomerUpdated(
            CustomerUpdatedEvent event
    ) {

        logger.info(
                "Received CUSTOMER_UPDATED event. eventId={}, customerId={}",
                event.getEventId(),
                event.getCustomerId()
        );

        CustomerCache customerCache =
                customerCacheRepository
                        .findById(event.getCustomerId())
                        .orElseGet(CustomerCache::new);
        
        System.out.println(
        	    "Customer event address = " + event.getAddress()
        	);

        customerCache.setId(
                event.getCustomerId()
        );

        customerCache.setCustomerNumber(
                event.getCustomerNumber()
        );

        customerCache.setFirstName(
                event.getFirstName()
        );

        customerCache.setLastName(
                event.getLastName()
        );

        customerCache.setEmail(
                event.getEmail()
        );

        customerCache.setPhone(
                event.getPhone()
        );

        customerCache.setAddress(
                event.getAddress()
        );

        customerCacheRepository.save(
                customerCache
        );

        logger.info(
                "Customer cache updated successfully. customerId={}",
                event.getCustomerId()
        );
    }

    @RabbitListener(
            queues = "policy.customer.status.queue"
    )
    public void handleCustomerStatusChanged(
            CustomerStatusChangedEvent event
    ) {

        logger.info(
                "Received CUSTOMER_STATUS_CHANGED event. " +
                "eventId={}, customerId={}, oldStatus={}, newStatus={}",
                event.getEventId(),
                event.getCustomerId(),
                event.getOldStatus(),
                event.getNewStatus()
        );

    }
}