package vn.techcare.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    java.util.List<User> findByRoleAndActiveTrueOrderByFullNameAsc(Role role);
    java.util.List<User> findByRoleInAndActiveTrueOrderByFullNameAsc(java.util.Collection<Role> roles);
    java.util.List<User> findAllByOrderByCreatedAtDesc();
}
