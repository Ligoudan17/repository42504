package com.campus.network.service;

import com.campus.network.entity.*;
import com.campus.network.exception.BusinessException;
import com.campus.network.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class UserService implements UserDetailsService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "^1[3-9]\\d{9}$"
    );

    private static final int USERNAME_MIN_LENGTH = 3;
    private static final int USERNAME_MAX_LENGTH = 20;
    private static final int PASSWORD_MIN_LENGTH = 6;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private ResourceAllocationRepository resourceAllocationRepository;

    @Autowired
    private TrafficRecordRepository trafficRecordRepository;

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Transactional
    public User registerUser(User user) {
        validateRegistrationData(user);
        validateUniqueness(user);

        if (user.getPassword() == null || user.getPassword().isEmpty()) {
            throw new BusinessException("密码不能为空");
        }

        String rawPassword = user.getPassword();
        if (isPasswordAlreadyEncoded(rawPassword)) {
            throw new BusinessException("密码格式错误，请输入原始密码");
        }

        if (rawPassword.length() < PASSWORD_MIN_LENGTH) {
            throw new BusinessException("密码长度至少为 " + PASSWORD_MIN_LENGTH + " 位");
        }

        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setEnabled(true);

        if (user.getUserType() == null) {
            user.setUserType(UserType.STUDENT);
        }

        Role userRole = getOrCreateRole("ROLE_USER", "普通用户");
        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        user.setRoles(roles);

        return userRepository.save(user);
    }

    @Transactional
    public User registerAdmin(User user) {
        validateRegistrationData(user);
        validateUniqueness(user);

        if (user.getPassword() == null || user.getPassword().isEmpty()) {
            throw new BusinessException("密码不能为空");
        }

        String rawPassword = user.getPassword();
        if (isPasswordAlreadyEncoded(rawPassword)) {
            throw new BusinessException("密码格式错误，请输入原始密码");
        }

        if (rawPassword.length() < PASSWORD_MIN_LENGTH) {
            throw new BusinessException("密码长度至少为 " + PASSWORD_MIN_LENGTH + " 位");
        }

        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setEnabled(true);
        user.setUserType(UserType.ADMIN);

        Role userRole = getOrCreateRole("ROLE_USER", "普通用户");
        Role adminRole = getOrCreateRole("ROLE_ADMIN", "管理员");

        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        roles.add(adminRole);
        user.setRoles(roles);

        return userRepository.save(user);
    }

    private void validateRegistrationData(User user) {
        if (!StringUtils.hasText(user.getUsername())) {
            throw new BusinessException("用户名不能为空");
        }

        String username = user.getUsername().trim();
        if (username.length() < USERNAME_MIN_LENGTH) {
            throw new BusinessException("用户名长度至少为 " + USERNAME_MIN_LENGTH + " 位");
        }
        if (username.length() > USERNAME_MAX_LENGTH) {
            throw new BusinessException("用户名长度不能超过 " + USERNAME_MAX_LENGTH + " 位");
        }

        if (!username.matches("^[a-zA-Z0-9_]+$")) {
            throw new BusinessException("用户名只能包含字母、数字和下划线");
        }

        if (StringUtils.hasText(user.getEmail())) {
            String email = user.getEmail().trim();
            if (!isValidEmail(email)) {
                throw new BusinessException("邮箱格式不正确");
            }
            user.setEmail(email);
        }

        if (StringUtils.hasText(user.getPhone())) {
            String phone = user.getPhone().trim();
            if (!isValidPhone(phone)) {
                throw new BusinessException("手机号格式不正确");
            }
            user.setPhone(phone);
        }
    }

    private void validateUniqueness(User user) {
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new BusinessException("用户名已存在: " + user.getUsername());
        }

        if (StringUtils.hasText(user.getEmail())) {
            if (userRepository.existsByEmail(user.getEmail())) {
                throw new BusinessException("邮箱已被注册: " + user.getEmail());
            }
        }
    }

    private boolean isPasswordAlreadyEncoded(String password) {
        if (!StringUtils.hasText(password)) {
            return false;
        }

        if (password.startsWith("$2a$") || password.startsWith("$2b$") || 
            password.startsWith("$2y$") || password.startsWith("$2x$")) {
            if (password.length() >= 59) {
                try {
                    char versionChar = password.charAt(2);
                    if ((versionChar == 'a' || versionChar == 'b' || versionChar == 'y' || versionChar == 'x')
                            && password.charAt(3) == '$') {
                        int cost = Integer.parseInt(password.substring(4, 6));
                        if (cost >= 4 && cost <= 31 && password.charAt(6) == '$') {
                            return true;
                        }
                    }
                } catch (Exception e) {
                }
            }
        }
        return false;
    }

    private boolean isValidEmail(String email) {
        if (!StringUtils.hasText(email)) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email).matches();
    }

    private boolean isValidPhone(String phone) {
        if (!StringUtils.hasText(phone)) {
            return false;
        }
        return PHONE_PATTERN.matcher(phone).matches();
    }

    private Role getOrCreateRole(String roleName, String description) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> {
                    Role role = new Role(roleName);
                    role.setDescription(description);
                    return roleRepository.save(role);
                });
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    @Transactional
    public User updateUser(User user) {
        if (user.getId() == null) {
            throw new BusinessException("用户ID不能为空");
        }

        Optional<User> existingUserOpt = userRepository.findById(user.getId());
        if (!existingUserOpt.isPresent()) {
            throw new BusinessException("用户不存在: " + user.getId());
        }

        return userRepository.save(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        if (id == null) {
            throw new BusinessException("用户ID不能为空");
        }

        Optional<User> userOpt = userRepository.findById(id);
        if (!userOpt.isPresent()) {
            throw new BusinessException("用户不存在: " + id);
        }

        User user = userOpt.get();

        deleteUserAssociations(user);

        user.getRoles().clear();

        userRepository.save(user);
        userRepository.delete(user);
    }

    private void deleteUserAssociations(User user) {
        alertRepository.findByUserOrderByAlertTimeDesc(user).forEach(alertRepository::delete);
        trafficRecordRepository.findByUserOrderByRecordTimeDesc(user).forEach(trafficRecordRepository::delete);

        resourceAllocationRepository.findByUser(user).ifPresent(resourceAllocationRepository::delete);
    }

    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        if (!StringUtils.hasText(oldPassword) || !StringUtils.hasText(newPassword)) {
            throw new BusinessException("密码不能为空");
        }

        if (newPassword.length() < PASSWORD_MIN_LENGTH) {
            throw new BusinessException("新密码长度至少为 " + PASSWORD_MIN_LENGTH + " 位");
        }

        Optional<User> userOpt = userRepository.findById(userId);
        if (!userOpt.isPresent()) {
            throw new BusinessException("用户不存在: " + userId);
        }

        User user = userOpt.get();

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException("原密码错误");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Transactional
    public void resetPassword(Long userId, String newPassword) {
        if (!StringUtils.hasText(newPassword)) {
            throw new BusinessException("密码不能为空");
        }

        if (newPassword.length() < PASSWORD_MIN_LENGTH) {
            throw new BusinessException("密码长度至少为 " + PASSWORD_MIN_LENGTH + " 位");
        }

        Optional<User> userOpt = userRepository.findById(userId);
        if (!userOpt.isPresent()) {
            throw new BusinessException("用户不存在: " + userId);
        }

        User user = userOpt.get();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("用户不存在: " + username));

        List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(role.getName()))
                .collect(Collectors.toList());

        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                user.isEnabled(),
                true,
                true,
                true,
                authorities
        );
    }
}
