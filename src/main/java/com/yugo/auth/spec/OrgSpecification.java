package com.yugo.auth.spec;

import com.yugo.auth.dto.request.OrgFilterRequest;
import com.yugo.auth.entity.Organization;
import com.yugo.auth.entity.enums.OrgType;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public class OrgSpecification {

    public static Specification<Organization> withFilter(OrgFilterRequest filter) {
        return Specification.allOf(
                hasName(filter.getName()),
                hasRegNumber(filter.getRegNumber()),
                hasType(filter.getType()),
                hasActive(filter.getActive())
        );
    }

    private static Specification<Organization> hasName(String name) {
        return (root, query, cb) ->
                !StringUtils.hasText(name) ? null :
                        cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
    }

    private static Specification<Organization> hasRegNumber(String regNumber) {
        return (root, query, cb) ->
                !StringUtils.hasText(regNumber) ? null :
                        cb.like(cb.lower(root.get("regNumber")), "%" + regNumber.toLowerCase() + "%");
    }

    private static Specification<Organization> hasType(OrgType type) {
        return (root, query, cb) ->
                type == null ? null :
                        cb.equal(root.get("type"), type);
    }

    private static Specification<Organization> hasActive(Boolean active) {
        return (root, query, cb) ->
                active == null ? null :
                        cb.equal(root.get("active"), active);
    }
}