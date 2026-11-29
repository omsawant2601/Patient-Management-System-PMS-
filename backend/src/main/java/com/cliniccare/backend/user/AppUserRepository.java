package com.cliniccare.backend.user;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {
    Optional<AppUser> findByUsernameIgnoreCase(String username);
    List<AppUser> findAllByRoleAndActiveTrueOrderByFullNameAsc(AppUser.Role role);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByMobile(String mobile);
    boolean existsByMobileAndIdNot(String mobile, UUID id);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);
}
