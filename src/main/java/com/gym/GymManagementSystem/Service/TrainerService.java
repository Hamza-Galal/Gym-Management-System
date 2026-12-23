package com.gym.GymManagementSystem.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gym.GymManagementSystem.DTO.Request.AssignSpecializationRequest;
import com.gym.GymManagementSystem.DTO.Request.CreateTrainerRequest;
import com.gym.GymManagementSystem.DTO.Request.UpdateTrainerRequest;
import com.gym.GymManagementSystem.DTO.Response.TrainerResponse;
import com.gym.GymManagementSystem.Exception.BusinessRuleException;
import com.gym.GymManagementSystem.Exception.DuplicateResourceException;
import com.gym.GymManagementSystem.Exception.ResourceNotFoundException;
import com.gym.GymManagementSystem.Exception.ValidationException;
import com.gym.GymManagementSystem.Model.Specialization;
import com.gym.GymManagementSystem.Model.Trainer;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Model.Enums.SessionStatus;
import com.gym.GymManagementSystem.Pagination.PageResponse;
import com.gym.GymManagementSystem.Pagination.PaginationParams;
import com.gym.GymManagementSystem.Pagination.PaginationValidator;
import com.gym.GymManagementSystem.Pagination.SearchText;
import com.gym.GymManagementSystem.Pagination.SortParams;
import com.gym.GymManagementSystem.Pagination.SortWhiteLists;
import com.gym.GymManagementSystem.Pagination.TrainerSearchCriteria;
import com.gym.GymManagementSystem.Repository.SessionRepository;
import com.gym.GymManagementSystem.Repository.SpecializationRepository;
import com.gym.GymManagementSystem.Repository.TrainerRepository;
import com.gym.GymManagementSystem.Repository.UserRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class TrainerService {
    private final TrainerRepository trainerRepository;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final SpecializationRepository specializationRepository;
    private final PasswordEncoder passwordEncoder;
    private final PaginationValidator paginationValidator;


    @Transactional
    public TrainerResponse registerTrainer(CreateTrainerRequest request){
        String email = normalizeEmail(request.getEmail());
        String phoneNumber = normalizePhoneNumber(request.getPhoneNumber());
        String certificationNumber = nromalizeCertificationNumber(request.getCertificationNumber());

        validatePasswordLength(request.getPassword());

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email Already Exists!");
        }

        if (userRepository.existsByPhoneNumber(phoneNumber)) {
            throw new DuplicateResourceException("Phone Number Already Exists!");
        }

        if (trainerRepository.existsByCertificationNumber(certificationNumber)) {
            throw new DuplicateResourceException("Certification Number Already Exists!");
        }

        User saved = userRepository.save(buildUserAccount(request, email, phoneNumber));
        Trainer savedtTrainer = trainerRepository.
        save(buildTrainer(saved, certificationNumber, request.getSessionFee(), request.getExperienceYears()));
        return buildTrainerResponse(savedtTrainer, true);
    }
    
    @Transactional(readOnly = true)
    public PageResponse<TrainerResponse> getAllTrainers(TrainerSearchCriteria criteria, Integer page,
                                                    Integer size, String sort, User currentUser) {
    PaginationParams params = paginationValidator.validate(page, size);
    Sort order = SortParams.parse(sort, SortWhiteLists.TRAINERS, Sort.by("id"));
    boolean isAdmin = isAdmin(currentUser);

    var result = trainerRepository.search(
            SearchText.containsPattern(criteria.name()),
            SearchText.normalize(criteria.specialization()),
            !isAdmin,
            params.toPageable(order));

    return PageResponse.from(result, params,
            trainer -> buildTrainerResponse(trainer, isAdmin || isOwner(trainer, currentUser)));
        }
    
    @Transactional(readOnly = true)
    public TrainerResponse getTrainerById(Long id , User currentUser){
        validateId(id);
        Trainer trainer = findTrainerOrThrow(id);

        boolean isAdmin = isAdmin(currentUser);

        if (!isAdmin && !trainer.isActive()) {
            throw new ResourceNotFoundException("Trainer Not Found with id: " + id);
        }
        return buildTrainerResponse(trainer, isAdmin || isOwner(trainer, currentUser));
    }

    @Transactional
    public TrainerResponse updateTrainer(Long id , UpdateTrainerRequest request){
        validateId(id);
        Trainer trainer = findTrainerOrThrow(id);
        User user = trainer.getUser();

        String firstName = request.getFirstName().trim();
        String lastName = request.getLastName().trim();

        if (firstName.isEmpty() || lastName.isEmpty()) {
            throw new ValidationException("Name must not be blank!");
        }
        String email = normalizeEmail(request.getEmail());
        String phoneNumber = normalizePhoneNumber(request.getPhoneNumber());
        String certificationNumber = nromalizeCertificationNumber(request.getCertificationNumber());

        if (userRepository.existsByEmailAndIdNot(email,user.getId())) {
            throw new DuplicateResourceException("Email Already Exists!");
        }
        if (userRepository.existsByPhoneNumberAndIdNot(phoneNumber, user.getId())) {
            throw new DuplicateResourceException("Phone Number Already Exists!");
        }

        if (trainerRepository.existsByCertificationNumberAndIdNot(certificationNumber,trainer.getId())) {
            throw new DuplicateResourceException("Certification Number Already Exists!");
        }

        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setPhoneNumber(phoneNumber);

        trainer.setCertificationNumber(certificationNumber);
        trainer.setSessionFee(request.getSessionFee().setScale(2,RoundingMode.UNNECESSARY));
        trainer.setExperienceYears(request.getExperienceYears());
        trainer.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);
        Trainer savedtTrainer = trainerRepository.save(trainer);
        return buildTrainerResponse(savedtTrainer, true);    
    }

    @Transactional
    public void deactivateTrainer(Long id){
        validateId(id);
        Trainer trainer = findTrainerOrThrow(id);
        if (!trainer.isActive()) {
            return;
        }

        if (hasUpcomingActiveSessions(trainer)) {
            throw new BusinessRuleException("Trainer has Upcoming Active Sessions And Can't be Deleted!");
        }
        trainer.setActive(false);
        trainer.setUpdatedAt(LocalDateTime.now());
        User user = trainer.getUser();
        user.setActive(false);
        user.setTokenVersion(user.getTokenVersion() + 1);
        
        userRepository.save(user);
        trainerRepository.save(trainer);
    }

    @Transactional
    public TrainerResponse reactivateTrainer(Long id){
        validateId(id);
        Trainer trainer = findTrainerOrThrow(id);
        if (trainer.isActive()) {
            return buildTrainerResponse(trainer, true);
        }
        trainer.setActive(true);
        trainer.setUpdatedAt(LocalDateTime.now());
        
        User user = trainer.getUser();
        user.setActive(true);

        userRepository.save(user);
        Trainer savedTrainer = trainerRepository.save(trainer);
        return  buildTrainerResponse(savedTrainer, true);
    }

    @Transactional
    public TrainerResponse assignSpecialization(Long trainerId , AssignSpecializationRequest request){
        validateId(trainerId);
        Trainer trainer = findTrainerOrThrow(trainerId);
        Specialization specialization = specializationRepository.findById(request.getSpecializationId()).
        orElseThrow(()-> new ResourceNotFoundException("Specialization Not found with id: " + request.getSpecializationId()));
        trainer.setSpecialization(specialization);
        trainer.setUpdatedAt(LocalDateTime.now());
        Trainer saved = trainerRepository.save(trainer);
        return buildTrainerResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public List<TrainerResponse> getTrainersBySpecialization(Long specializationId , User currentUser){
        boolean isAdmin = isAdmin(currentUser);

        List<Trainer> trainers = isAdmin ? trainerRepository.findBySpecializationId(specializationId): trainerRepository.findBySpecializationIdAndActiveTrue(specializationId);
        
        return  trainers.stream().map(trainer -> buildTrainerResponse(trainer, isAdmin || isOwner(trainer, currentUser))).
        toList();
    }

    private boolean hasUpcomingActiveSessions(Trainer trainer) {
    return sessionRepository.existsByTrainerIdAndStatusInAndEndTimeAfter(
            trainer.getId(),
            List.of(SessionStatus.SCHEDULED, SessionStatus.CONFIRMED),
            LocalDateTime.now());
}

    private Trainer findTrainerOrThrow(Long id){
        return trainerRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Trainer Not Found with id: " + id));
    }

    private void validateId(Long id){
        if (id == 0 || id <= 0) {
            throw new ValidationException("Trainer Id must be positive number!");
        }
    }

    private boolean isAdmin(User user){
        return user.getRole() == Role.ADMIN;
    }

    private boolean isOwner(Trainer trainer , User user){
        return trainer.getUser().getId().equals(user.getId());
    }

    private User buildUserAccount(CreateTrainerRequest request , String email , String phone){
        User user = new User();
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(email);
        user.setPhoneNumber(phone);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setGender(request.getGender());
        user.setDateOfBirth(request.getDateOfBirth());
        user.setRole(Role.TRAINER);
        user.setActive(true);
        user.setTokenVersion(0);
        return user;

    }

     private Trainer buildTrainer(User user , String certificationNumber , BigDecimal sessionFee ,Integer experienceYears){
        Trainer trainer = new Trainer();
        trainer.setCertificationNumber(certificationNumber);
        trainer.setSessionFee(sessionFee.setScale(2,RoundingMode.UNNECESSARY));
        trainer.setExperienceYears(experienceYears);
        trainer.setUser(user);
        trainer.setActive(true);
        return  trainer;
    }

    private TrainerResponse buildTrainerResponse(Trainer trainer , boolean includePrivateData){
        User user = trainer.getUser();
        TrainerResponse response = new TrainerResponse();
        response.setId(trainer.getId());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setGender(user.getGender());
        response.setSessionFee(trainer.getSessionFee());
        response.setExperienceYears(trainer.getExperienceYears());
        response.setActive(trainer.isActive());

        if (trainer.getSpecialization() != null) {
            response.setSpecializationId(trainer.getSpecialization().getId());
            response.setSpecializationName(trainer.getSpecialization().getName());
            response.setSepcializationDescription(trainer.getSpecialization().getDescription());
        }
        if (includePrivateData) {
            response.setCertificationNumber(trainer.getCertificationNumber());
            response.setEmail(user.getEmail());
            response.setPhoneNumber(user.getPhoneNumber());
            response.setDateOfBirth(user.getDateOfBirth());
            response.setCreatedAt(trainer.getCreatedAt());
        }
        return  response;
    }

    private String nromalizeCertificationNumber(String certificationNumber){
        return certificationNumber.trim().toUpperCase(Locale.ROOT);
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
