package com.cliniccare.backend.user;

import com.cliniccare.backend.common.ApiResponse;
import com.cliniccare.backend.auth.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController @RequestMapping("/api/v1/users")
public class UserController {
    private final AppUserRepository users;
    private final AuthService auth;
    private final String mainDoctorUsername;
    public UserController(AppUserRepository users, AuthService auth,
                          @Value("${cliniccare.main-doctor-username:bharatsavant}") String mainDoctorUsername){
        this.users=users;this.auth=auth;this.mainDoctorUsername=mainDoctorUsername;
    }

    @GetMapping("/me")
    public ApiResponse<UserDtos.Response> me(Authentication authentication) {
        AppUser user=(AppUser) authentication.getDetails();
        return ApiResponse.success("Current user", toResponse(user));
    }

    @GetMapping @PreAuthorize("hasRole('DOCTOR')")
    public ApiResponse<java.util.List<UserDtos.Response>> list() {
        return ApiResponse.success("Users", users.findAll().stream().map(this::toResponse).toList());
    }

    @GetMapping("/doctors")
    public ApiResponse<java.util.List<UserDtos.DoctorOption>> doctors() {
        return ApiResponse.success("Doctors", users.findAllByRoleAndActiveTrueOrderByFullNameAsc(AppUser.Role.DOCTOR)
                .stream().map(user -> new UserDtos.DoctorOption(user.getId(), user.getFullName())).toList());
    }

    @PostMapping @PreAuthorize("hasRole('DOCTOR')")
    public ApiResponse<UserDtos.Response> create(@Valid @RequestBody UserDtos.CreateRequest request,
                                                 Authentication authentication) {
        AppUser actor=(AppUser) authentication.getDetails();
        if(request.role()==AppUser.Role.DOCTOR && !isClinicDoctor(actor))
            throw new com.cliniccare.backend.common.ForbiddenException("Only the main clinic doctor can add doctors");
        if(users.existsByUsernameIgnoreCase(request.username()) || users.existsByMobile(request.mobile()))
            throw new com.cliniccare.backend.common.ConflictException("Username or mobile already exists");
        if(request.email()!=null && users.existsByEmailIgnoreCase(request.email()))
            throw new com.cliniccare.backend.common.ConflictException("Email already exists");
        AppUser user=new AppUser();
        user.setFullName(request.fullName()); user.setUsername(request.username()); user.setMobile(request.mobile());
        user.setEmail(request.email());
        user.setPasswordHash(auth.passwordEncoder().encode(request.password())); user.setRole(request.role());
        user.setActive(true);
        users.save(user);
        return ApiResponse.success("User created", toResponse(user));
    }

    @GetMapping("/{id}") @PreAuthorize("hasRole('DOCTOR')")
    public ApiResponse<UserDtos.Response> get(@PathVariable UUID id) {
        AppUser user=users.findById(id).orElseThrow(() -> new com.cliniccare.backend.common.NotFoundException("User not found"));
        return ApiResponse.success("User", toResponse(user));
    }

    @PutMapping("/{id}") @PreAuthorize("hasRole('DOCTOR')")
    public ApiResponse<UserDtos.Response> update(@PathVariable UUID id, @Valid @RequestBody UserDtos.UpdateRequest request,
                                                 Authentication authentication) {
        AppUser user=users.findById(id).orElseThrow(() -> new com.cliniccare.backend.common.NotFoundException("User not found"));
        AppUser actor=(AppUser) authentication.getDetails();
        if(user.getRole()==AppUser.Role.DOCTOR && !isClinicDoctor(actor))
            throw new com.cliniccare.backend.common.ForbiddenException("Only the main clinic doctor can edit doctor profiles");
        if(users.existsByMobileAndIdNot(request.mobile(),id))
            throw new com.cliniccare.backend.common.ConflictException("Mobile already exists");
        if(request.email()!=null && users.existsByEmailIgnoreCaseAndIdNot(request.email(),id))
            throw new com.cliniccare.backend.common.ConflictException("Email already exists");
        user.setFullName(request.fullName()); user.setMobile(request.mobile());
        if(request.email()!=null) user.setEmail(request.email());
        user.setUpdatedAt(java.time.Instant.now());
        users.save(user);
        return ApiResponse.success("User updated", toResponse(user));
    }

    @PatchMapping("/{id}/status") @PreAuthorize("hasRole('DOCTOR')")
    public ApiResponse<UserDtos.Response> status(@PathVariable UUID id, @Valid @RequestBody UserDtos.StatusRequest request) {
        AppUser user=users.findById(id).orElseThrow(() -> new com.cliniccare.backend.common.NotFoundException("User not found"));
        user.setActive(request.active()); user.setUpdatedAt(java.time.Instant.now()); users.save(user);
        return ApiResponse.success("User status updated", toResponse(user));
    }

    private UserDtos.Response toResponse(AppUser u) {
        return new UserDtos.Response(u.getId(),u.getFullName(),u.getUsername(),u.getMobile(),
                u.getRole(),u.isActive(),u.getEmail(),isClinicDoctor(u));
    }

    private boolean isClinicDoctor(AppUser user) {
        return user.getUsername().equalsIgnoreCase(mainDoctorUsername);
    }
}
