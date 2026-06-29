package com.yugo.auth.spec;

import com.yugo.auth.dto.request.UserFilterRequest;
import com.yugo.auth.entity.User;
import com.yugo.common.enums.KycStatus;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public class UserSpecification {

    public static Specification<User> withFilter(UserFilterRequest filter) {
        return Specification.allOf(
                hasFullName(filter.getFullName()),
                hasPhone(filter.getPhone()),
                hasRole(filter.getRole()),
                hasUserType(filter.getUserType()),
                hasKycStatus(filter.getKycStatus()),
                hasPhoneVerified(filter.getPhoneVerified()),
                hasEmailVerified(filter.getEmailVerified()),
                hasIsActive(filter.getIsActive())
        );
    }

    private static Specification<User> hasFullName(String fullName) {
        return (root, query, cb) ->
                !StringUtils.hasText(fullName) ? null :
                        cb.like(cb.lower(root.get("fullName")), "%" + fullName.toLowerCase() + "%");
    }

    private static Specification<User> hasPhone(String phone) {
        return (root, query, cb) ->
                !StringUtils.hasText(phone) ? null :
                        cb.like(root.get("phone"), "%" + phone + "%");
    }

    private static Specification<User> hasRole(String role) {
        return (root, query, cb) ->
                !StringUtils.hasText(role) ? null :
                        cb.equal(root.get("role").as(String.class), role.toUpperCase());
    }

    private static Specification<User> hasUserType(String userType) {
        return (root, query, cb) ->
                !StringUtils.hasText(userType) ? null :
                        cb.equal(root.get("userType").as(String.class), userType.toUpperCase());
    }

    private static Specification<User> hasKycStatus(KycStatus status) {
        return (root, query, cb) ->
                status == null ? null :
                        cb.equal(root.get("kycStatus"), status);
    }

    private static Specification<User> hasPhoneVerified(Boolean phoneVerified) {
        return (root, query, cb) ->
                phoneVerified == null ? null :
                        cb.equal(root.get("phoneVerified"), phoneVerified);
    }

    private static Specification<User> hasEmailVerified(Boolean emailVerified) {
        return (root, query, cb) ->
                emailVerified == null ? null :
                        cb.equal(root.get("emailVerified"), emailVerified);
    }

    private static Specification<User> hasIsActive(Boolean isActive) {
        return (root, query, cb) ->
                isActive == null ? null :
                        cb.equal(root.get("isActive"), isActive);
    }
}
