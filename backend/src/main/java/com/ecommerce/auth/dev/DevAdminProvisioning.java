package com.ecommerce.auth.dev;

import com.ecommerce.user.entity.RoleEntity;
import com.ecommerce.user.entity.UserEntity;
import com.ecommerce.user.repository.RoleRepository;
import com.ecommerce.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashSet;

@Component
@Profile("dev")
@ConditionalOnProperty(prefix = "app.security.admin-provisioning", name = "enabled", havingValue = "true")
public class DevAdminProvisioning implements CommandLineRunner {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public DevAdminProvisioning(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder,
                                @Value("${app.security.admin-provisioning.email:}") String email,
                                @Value("${app.security.admin-provisioning.password:}") String password) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (email.isBlank() || password.length() < 8) throw new IllegalStateException("Development admin provisioning requires email and password length >= 8");
        RoleEntity adminRole = roleRepository.findByName("ADMIN").orElseThrow();
        UserEntity user = userRepository.findByEmailIgnoreCase(email.trim()).orElseGet(() -> {
            UserEntity created = new UserEntity();
            created.setEmail(email.trim().toLowerCase());
            created.setDisplayName("Development Administrator");
            created.setPasswordHash(passwordEncoder.encode(password));
            created.setRoles(new HashSet<>());
            return userRepository.save(created);
        });
        user.getRoles().add(adminRole);
        userRepository.save(user);
    }
}
