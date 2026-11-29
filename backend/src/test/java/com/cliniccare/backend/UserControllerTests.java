package com.cliniccare.backend;

import com.cliniccare.backend.auth.AuthService;
import com.cliniccare.backend.common.ForbiddenException;
import com.cliniccare.backend.user.AppUser;
import com.cliniccare.backend.user.AppUserRepository;
import com.cliniccare.backend.user.UserController;
import com.cliniccare.backend.user.UserDtos;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserControllerTests {
    private final AppUserRepository users=mock(AppUserRepository.class);
    private final AuthService auth=mock(AuthService.class);
    private final UserController controller=new UserController(users,auth,"bharatsavant");

    @Test
    void onlyMainClinicDoctorCanCreateDoctorAccounts() {
        Authentication authentication=authentication(user("otherdoctor",AppUser.Role.DOCTOR));
        UserDtos.CreateRequest request=new UserDtos.CreateRequest(
                "Another Doctor","newdoctor",null,"9876543210","temporary-password",AppUser.Role.DOCTOR);

        assertThrows(ForbiddenException.class,()->controller.create(request,authentication));
        verify(users,never()).save(any(AppUser.class));
    }

    @Test
    void mainClinicDoctorCanCreateDoctorAccounts() {
        Authentication authentication=authentication(user("bharatsavant",AppUser.Role.DOCTOR));
        UserDtos.CreateRequest request=new UserDtos.CreateRequest(
                "Another Doctor","newdoctor",null,"9876543210","temporary-password",AppUser.Role.DOCTOR);
        when(users.existsByUsernameIgnoreCase("newdoctor")).thenReturn(false);
        when(users.existsByMobile("9876543210")).thenReturn(false);
        when(auth.passwordEncoder()).thenReturn(new BCryptPasswordEncoder());
        when(users.save(any(AppUser.class))).thenAnswer(invocation->invocation.getArgument(0));

        UserDtos.Response response=controller.create(request,authentication).data();

        assertEquals(AppUser.Role.DOCTOR,response.role());
        assertEquals(false,response.clinicDoctor());
        verify(users).save(any(AppUser.class));
    }

    @Test
    void onlyMainClinicDoctorCanEditDoctorProfiles() {
        UUID doctorId=UUID.randomUUID();
        AppUser doctor=user("anotherdoctor",AppUser.Role.DOCTOR);
        when(users.findById(doctorId)).thenReturn(Optional.of(doctor));
        Authentication authentication=authentication(user("otherdoctor",AppUser.Role.DOCTOR));
        UserDtos.UpdateRequest request=new UserDtos.UpdateRequest(
                "Updated name","doctor@example.com","9876543210");

        assertThrows(ForbiddenException.class,()->controller.update(doctorId,request,authentication));
        verify(users,never()).save(any(AppUser.class));
    }

    @Test
    void mainClinicDoctorCanUpdateDoctorContactDetails() {
        UUID doctorId=UUID.randomUUID();
        AppUser doctor=user("anotherdoctor",AppUser.Role.DOCTOR);
        when(users.findById(doctorId)).thenReturn(Optional.of(doctor));
        when(users.existsByMobileAndIdNot("9876543210",doctorId)).thenReturn(false);
        when(users.existsByEmailIgnoreCaseAndIdNot("doctor@example.com",doctorId)).thenReturn(false);
        when(users.save(any(AppUser.class))).thenAnswer(invocation->invocation.getArgument(0));
        Authentication authentication=authentication(user("bharatsavant",AppUser.Role.DOCTOR));
        UserDtos.UpdateRequest request=new UserDtos.UpdateRequest(
                "Updated name","doctor@example.com","9876543210");

        UserDtos.Response response=controller.update(doctorId,request,authentication).data();

        assertEquals("Updated name",response.fullName());
        assertEquals("doctor@example.com",response.email());
        assertEquals("9876543210",response.mobile());
        verify(users).save(doctor);
    }

    private static AppUser user(String username,AppUser.Role role) {
        AppUser user=new AppUser();
        user.setUsername(username);
        user.setRole(role);
        return user;
    }

    private static Authentication authentication(AppUser user) {
        Authentication authentication=mock(Authentication.class);
        when(authentication.getDetails()).thenReturn(user);
        return authentication;
    }
}
