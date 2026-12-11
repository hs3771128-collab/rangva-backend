package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.APIException;
import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.model.AppRole;
import com.ecommerce.project.model.Order;
import com.ecommerce.project.model.Role;
import com.ecommerce.project.model.User;
import com.ecommerce.project.payload.AdminUserDTO;
import com.ecommerce.project.payload.AdminUserResponse;
import com.ecommerce.project.payload.OrderDTO;
import com.ecommerce.project.payload.OrderResponse;
import com.ecommerce.project.repository.OrderRepository;
import com.ecommerce.project.repository.RoleRepository;
import com.ecommerce.project.repository.UserRepository;
import com.ecommerce.project.util.AuthUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * User directory + role/status administration for the Super Admin platform.
 *
 * Every mutation is audited and the platform-owner account is protected from
 * deletion, disabling or losing its SUPER_ADMIN role. No endpoint here creates
 * a second Super Admin: that role is only granted by the startup migration.
 */
@Service
public class AdminUserService {

    private static final Set<AppRole> ASSIGNABLE = Set.of(
            AppRole.ROLE_USER, AppRole.ROLE_SELLER, AppRole.ROLE_ADMIN);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private AuthUtil authUtil;

    @Autowired
    private AuditLogService auditLogService;

    public AdminUserResponse list(String query, String role, Integer pageNumber, Integer pageSize,
                                  String sortBy, String sortOrder) {
        Pageable pageable = PageRequest.of(
                pageNumber == null ? 0 : pageNumber,
                pageSize == null ? 12 : pageSize,
                Sort.by("desc".equalsIgnoreCase(sortOrder) ? Sort.Direction.DESC : Sort.Direction.ASC,
                        sortBy == null || sortBy.isBlank() ? "userId" : sortBy));

        String q = query == null ? null : query.trim().toLowerCase(Locale.ROOT);
        AppRole filter = parseRole(role, false);

        Page<User> page = userRepository.searchUsers(
                q == null || q.isEmpty() ? null : "%" + q + "%", filter, pageable);

        List<AdminUserDTO> rows = page.getContent().stream().map(this::toDto).toList();

        AdminUserResponse response = new AdminUserResponse();
        response.setContent(rows);
        response.setPageNumber(page.getNumber());
        response.setPageSize(page.getSize());
        response.setTotalElements(page.getTotalElements());
        response.setTotalPages(page.getTotalPages());
        response.setLastPage(page.isLast());
        return response;
    }

    public AdminUserDTO get(Long userId) {
        return toDto(find(userId));
    }

    @Transactional
    public AdminUserDTO updateRoles(Long userId, List<String> roleNames) {
        User target = find(userId);

        if (isSuperAdmin(target)) {
            throw new APIException("Super Admin account ka role change nahi ho sakta.");
        }
        if (roleNames == null || roleNames.isEmpty()) {
            throw new APIException("Kam az kam ek role select karein.");
        }

        Set<Role> resolved = new HashSet<>();
        for (String raw : roleNames) {
            AppRole role = parseRole(raw, true);
            if (role == AppRole.ROLE_SUPER_ADMIN || role == null || !ASSIGNABLE.contains(role)) {
                throw new APIException("Role assign nahi ho sakta: " + raw);
            }
            resolved.add(roleRepository.findByRoleName(role)
                    .orElseThrow(() -> new APIException("Role database me nahi mila: " + role)));
        }

        String before = roleString(target);
        target.setRoles(resolved);
        userRepository.save(target);

        auditLogService.record("USER_ROLES_UPDATED", "USER", target.getUserId(),
                "Roles [" + before + "] -> [" + roleString(target) + "]");

        return toDto(target);
    }

    @Transactional
    public AdminUserDTO updateStatus(Long userId, Boolean enabled) {
        User target = find(userId);
        User actor = authUtil.loggedInUser();

        if (enabled == null) {
            throw new APIException("Enabled value required.");
        }
        if (isSuperAdmin(target) && !enabled) {
            throw new APIException("Super Admin account disable nahi ho sakta.");
        }
        if (target.getUserId().equals(actor.getUserId()) && !enabled) {
            throw new APIException("Apna hi account disable nahi kar sakte.");
        }

        target.setEnabled(enabled);
        userRepository.save(target);

        auditLogService.record(enabled ? "USER_ACTIVATED" : "USER_SUSPENDED",
                "USER", target.getUserId(), enabled ? "Account activated" : "Account suspended");

        return toDto(target);
    }

    @Transactional
    public void delete(Long userId) {
        User target = find(userId);
        User actor = authUtil.loggedInUser();

        if (isSuperAdmin(target)) {
            throw new APIException("Super Admin account delete nahi ho sakta.");
        }
        if (target.getUserId().equals(actor.getUserId())) {
            throw new APIException("Apna hi account delete nahi kar sakte.");
        }
        if (target.getProducts() != null && !target.getProducts().isEmpty()) {
            throw new APIException(
                    "Is account ke products catalogue me hain. Pehle unhe kisi doosre seller ko assign karein.");
        }

        String username = target.getUserName();
        userRepository.delete(target);
        auditLogService.record("USER_DELETED", "USER", userId, "Deleted account " + username);
    }

    @Transactional
    public OrderResponse orders(Long userId, Integer pageNumber, Integer pageSize) {
        User target = find(userId);
        Pageable pageable = PageRequest.of(
                pageNumber == null ? 0 : pageNumber,
                pageSize == null ? 10 : pageSize,
                Sort.by(Sort.Direction.DESC, "orderId"));

        Page<Order> page = orderRepository.findByEmailIgnoreCase(target.getEmail(), pageable);
        List<OrderDTO> rows = page.getContent().stream()
                .map(order -> modelMapper.map(order, OrderDTO.class))
                .toList();

        OrderResponse response = new OrderResponse();
        response.setContent(rows);
        response.setPageNumber(page.getNumber());
        response.setPageSize(page.getSize());
        response.setTotalElements(page.getTotalElements());
        response.setTotalPages(page.getTotalPages());
        response.setLastPage(page.isLast());
        return response;
    }

    private User find(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "userId", userId));
    }

    private boolean isSuperAdmin(User user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> role.getRoleName() == AppRole.ROLE_SUPER_ADMIN);
    }

    private String roleString(User user) {
        List<String> names = new ArrayList<>();
        if (user.getRoles() != null) {
            user.getRoles().forEach(role -> names.add(role.getRoleName().name()));
        }
        names.sort(String::compareTo);
        return String.join(",", names);
    }

    private AppRole parseRole(String raw, boolean strict) {
        if (raw == null || raw.isBlank()) {
            if (strict) {
                throw new APIException("Role required.");
            }
            return null;
        }
        String value = raw.trim().toUpperCase(Locale.ROOT);
        if (!value.startsWith("ROLE_")) {
            value = "ROLE_" + value;
        }
        try {
            return AppRole.valueOf(value);
        } catch (IllegalArgumentException ex) {
            if (strict) {
                throw new APIException("Unknown role: " + raw);
            }
            return null;
        }
    }

    private AdminUserDTO toDto(User user) {
        AdminUserDTO dto = new AdminUserDTO();
        dto.setUserId(user.getUserId());
        dto.setUsername(user.getUserName());
        dto.setEmail(user.getEmail());
        dto.setEnabled(user.getEnabled() == null || Boolean.TRUE.equals(user.getEnabled()));
        dto.setSuperAdmin(isSuperAdmin(user));
        dto.setProtectedAccount(isSuperAdmin(user));

        List<String> roles = new ArrayList<>();
        if (user.getRoles() != null) {
            user.getRoles().forEach(role -> roles.add(role.getRoleName().name()));
        }
        roles.sort(String::compareTo);
        dto.setRoles(roles);
        return dto;
    }
}
