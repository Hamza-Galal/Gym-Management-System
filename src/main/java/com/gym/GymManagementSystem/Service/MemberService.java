package com.gym.GymManagementSystem.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gym.GymManagementSystem.DTO.Request.CreateMemberRequest;
import com.gym.GymManagementSystem.DTO.Request.UpdateMemberRequest;
import com.gym.GymManagementSystem.DTO.Response.MemberResponse;
import com.gym.GymManagementSystem.Exception.BusinessRuleException;
import com.gym.GymManagementSystem.Exception.DuplicateResourceException;
import com.gym.GymManagementSystem.Exception.ResourceAccessDeniedException;
import com.gym.GymManagementSystem.Exception.ResourceNotFoundException;
import com.gym.GymManagementSystem.Exception.ValidationException;
import com.gym.GymManagementSystem.Model.Member;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Model.Enums.SessionStatus;
import com.gym.GymManagementSystem.Pagination.MemberSearchCriteria;
import com.gym.GymManagementSystem.Pagination.PageResponse;
import com.gym.GymManagementSystem.Pagination.PaginationParams;
import com.gym.GymManagementSystem.Pagination.PaginationValidator;
import com.gym.GymManagementSystem.Pagination.SearchText;
import com.gym.GymManagementSystem.Pagination.SortParams;
import com.gym.GymManagementSystem.Pagination.SortWhiteLists;
import com.gym.GymManagementSystem.Repository.MemberRepository;
import com.gym.GymManagementSystem.Repository.SessionRepository;
import com.gym.GymManagementSystem.Repository.UserRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class MemberService {
    private final MemberRepository memberRepository;
    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final PaginationValidator paginationValidator;



    @Transactional
    public MemberResponse registerMember(CreateMemberRequest request){
        String email = normalizeEmail(request.getEmail());
        String phone = normalizePhoneNumber(request.getPhoneNumber());

        validatePasswordLength(request.getPassword());

        if (userRepository.existsByEmail(email)) {
            throw new   DuplicateResourceException("Email Already Exists");
        }

        if (userRepository.existsByPhoneNumber(phone)) {
            throw new DuplicateResourceException("Phone Number Already Exists");
        }
        User savedUser = userRepository.save(buildUserAccount(request, email ,phone));
        Member savedMember = memberRepository.save(buildMember(savedUser));
        return buildMemberResponse(savedMember);
    }

    @Transactional(readOnly = true)
    public MemberResponse getMemberById(Long id , User currentUser){
        Member member = memberRepository.findById(id).
        orElseThrow(()-> new ResourceNotFoundException("Member Not Found with id: " + id));

        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        boolean isOwner = member.getUser().getId().equals(currentUser.getId());

        if (!isAdmin && !isOwner) {
            throw new ResourceAccessDeniedException("you can only view your own member profile");
        }
        return buildMemberResponse(member);
    }

  @Transactional(readOnly = true)
    public PageResponse<MemberResponse> getAllMembers(MemberSearchCriteria criteria, Integer page,
                                                  Integer size, String sort) {
    PaginationParams params = paginationValidator.validate(page, size);
    Sort order = SortParams.parse(sort, SortWhiteLists.MEMBERS, Sort.by("id"));

    var result = memberRepository.search(
            SearchText.containsPattern(criteria.name()), params.toPageable(order));

    return PageResponse.from(result, params, this::buildMemberResponse);
}
    @Transactional
    public MemberResponse updateMember(Long id , UpdateMemberRequest request , User currentUser){
        validateId(id);
        Member member = findMemberOrThrow(id);
        User user = member.getUser();

        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        boolean isOwner = user.getId().equals(currentUser.getId());

        if (!isOwner && !isAdmin) {
            throw new ResourceAccessDeniedException("You can only update your own profile!");
        }
        String firstName = request.getFirstName().trim();
        String lastName = request.getLastName().trim();
        if (firstName.isEmpty() || lastName.isEmpty()) {
            throw new ValidationException("Name must not be Blank!");
        }

        String email = normalizeEmail(request.getEmail());
        String phoneNumber = normalizePhoneNumber(request.getPhoneNumber());

        if (userRepository.existsByEmailAndIdNot(email, user.getId())) {
            throw new DuplicateResourceException("Email Already Exists!");
        }
        if (userRepository.existsByPhoneNumberAndIdNot(phoneNumber, user.getId())) {
            throw new DuplicateResourceException("Phone Number is Already Exists!");
        }

        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setPhoneNumber(phoneNumber);

        member.setUpdatedAt(LocalDateTime.now());
        
        userRepository.save(user);
        Member savedMember = memberRepository.save(member);
        return buildMemberResponse(savedMember);
    }

    @Transactional
    public void deactivateMember(Long id , User currentUser){
        validateId(id);
        Member member = findMemberOrThrow(id);

        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        Boolean isOwner = member.getUser().getId().equals(currentUser.getId());
        if (!isAdmin && !isOwner) {
            throw new ResourceAccessDeniedException("You can only deactivate your own profile!");
        }

        if (!member.isActive()) {
            return ;
        }
        if (sessionRepository.existsByMemberIdAndStatusInAndEndTimeAfter(
        member.getId(),
        List.of(SessionStatus.SCHEDULED, SessionStatus.CONFIRMED),
        LocalDateTime.now())) {
    throw new BusinessRuleException("Cancel the member's upcoming sessions first");
    }
        member.setActive(false);
        member.setUpdatedAt(LocalDateTime.now());
        User user = member.getUser();
        user.setActive(false);
        user.setTokenVersion(user.getTokenVersion() + 1);

        userRepository.save(user);
        memberRepository.save(member);
    }

    @Transactional
    public MemberResponse reactivateMember(Long id){
        validateId(id);
        Member member = findMemberOrThrow(id);
        if (member.isActive()) {
            return buildMemberResponse(member);
        }

        member.setActive(true);
        member.setUpdatedAt(LocalDateTime.now());
        User user = member.getUser();
        user.setActive(true);

        userRepository.save(user);
        Member savedMember = memberRepository.save(member);
        return buildMemberResponse(savedMember);
    }
    @Transactional(readOnly = true)
    public MemberResponse getMyProfile(User currentUser) {

        Long memberId = memberRepository.findIdByUserId(currentUser.getId())
            .orElseThrow(() ->
                    new ResourceNotFoundException("Member profile not found"));

    return getMemberById(memberId, currentUser);
}

    private Member findMemberOrThrow(Long id){
        return memberRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Member Not Found with id: " + id));
    }

    private void validateId(Long id){
        if (id == 0 || id <= 0) {
            throw new ValidationException("Member Id must be positive number!");
        }
    }

    private User buildUserAccount(CreateMemberRequest request , String email , String phone){
        User user = new User();
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(email);
        user.setPhoneNumber(phone);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setGender(request.getGender());
        user.setDateOfBirth(request.getDateOfBirth());
        user.setRole(Role.MEMBER);
        user.setActive(true);
        user.setTokenVersion(0);
        return user;

    }

    private Member buildMember(User user){
        Member member = new Member();
        member.setUser(user);
        member.setActive(true);
        return  member;
    }

    private MemberResponse buildMemberResponse(Member member){
        User user = member.getUser();
        MemberResponse response = new MemberResponse();
        response.setId(member.getId());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setEmail(user.getEmail());
        response.setPhoneNumber(user.getPhoneNumber());
        response.setDateOfBirth(user.getDateOfBirth());
        response.setGender(user.getGender());
        response.setActive(member.isActive());
        response.setCreatedAt(member.getCreatedAt());
        return  response;
    }


    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePhoneNumber(String phoneNumber) {

        String normalized = phoneNumber.replaceAll("[\\s-]", "");

        if (normalized.startsWith("0020")) {
            normalized = normalized.substring(4);
        } else if (normalized.startsWith("+20")) {
            normalized = normalized.substring(3);
        }

        if (normalized.startsWith("0")) {
            normalized = normalized.substring(1);
        }

        return "+20" + normalized;
    }

    private void validatePasswordLength(String password) {

        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;

        if (byteLength > 72) {
            throw new ValidationException("Password must not exceed 72 bytes");
        }
    }
}
