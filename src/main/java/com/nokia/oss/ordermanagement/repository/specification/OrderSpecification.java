package com.nokia.oss.ordermanagement.repository.specification;

import com.nokia.oss.ordermanagement.entity.Order;
import com.nokia.oss.ordermanagement.entity.Order.OrderStatus;
import com.nokia.oss.ordermanagement.entity.Order.Priority;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OrderSpecification {

    public static Specification<Order> hasCustomerId(String customerId) {
        return (root, query, criteriaBuilder) ->
                customerId == null ? null : criteriaBuilder.equal(root.get("customerId"), customerId);
    }

    public static Specification<Order> hasCustomerNameLike(String customerName) {
        return (root, query, criteriaBuilder) ->
                customerName == null ? null :
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("customerName")),
                                "%" + customerName.toLowerCase() + "%");
    }

    public static Specification<Order> hasServiceType(String serviceType) {
        return (root, query, criteriaBuilder) ->
                serviceType == null ? null : criteriaBuilder.equal(root.get("serviceType"), serviceType);
    }

    public static Specification<Order> hasStatus(OrderStatus status) {
        return (root, query, criteriaBuilder) ->
                status == null ? null : criteriaBuilder.equal(root.get("status"), status);
    }

    public static Specification<Order> hasPriority(Priority priority) {
        return (root, query, criteriaBuilder) ->
                priority == null ? null : criteriaBuilder.equal(root.get("priority"), priority);
    }

    public static Specification<Order> createdBetween(LocalDateTime startDate, LocalDateTime endDate) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (startDate != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("createdOn"), startDate));
            }

            if (endDate != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("createdOn"), endDate));
            }

            return predicates.isEmpty() ? null :
                    criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
    public static Specification<Order> hasCreatedBy(String createdBy) {
        return (root, query, criteriaBuilder) ->
                createdBy == null ? null : criteriaBuilder.equal(root.get("createdBy"), createdBy);
    }
}