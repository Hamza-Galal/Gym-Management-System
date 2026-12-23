package com.gym.GymManagementSystem.unit;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;

import com.gym.GymManagementSystem.Model.Member;
import com.gym.GymManagementSystem.Model.Trainer;
import com.gym.GymManagementSystem.Model.TrainerAvailability;
import com.gym.GymManagementSystem.Model.TrainingSession;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.Gender;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Model.Enums.SessionStatus;

final class TestData {

    static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 1, 9, 0); 
    static final Clock CLOCK = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    static User user(long id, Role role) {
        User u = new User();
        u.setId(id);
        u.setFirstName("First" + id);
        u.setLastName("Last" + id);
        u.setEmail("user" + id + "@gym.com");
        u.setPhoneNumber("+2010000000" + (10 + id));
        u.setPassword("hashed");
        u.setRole(role);
        u.setGender(Gender.MALE);
        u.setDateOfBirth(LocalDate.of(1995, 1, 1));
        return u;
    }

    static Member member(long id, long userId) {
        Member m = new Member();
        m.setId(id);
        m.setUser(user(userId, Role.MEMBER));
        return m;
    }

    static Trainer trainer(long id, long userId) {
        Trainer t = new Trainer();
        t.setId(id);
        t.setUser(user(userId, Role.TRAINER));
        t.setCertificationNumber("CERT-" + id);
        t.setSessionFee(new BigDecimal("250.00"));
        t.setExperienceYears(5);
        return t;
    }

    static TrainingSession session(long id, SessionStatus status, LocalDateTime start) {
        TrainingSession s = new TrainingSession();
        s.setId(id);
        s.setMember(member(1, 10));
        s.setTrainer(trainer(2, 20));
        s.setStartTime(start);
        s.setEndTime(start.plusHours(1));
        s.setFee(new BigDecimal("250.00"));
        s.setStatus(status);
        return s;
    }

    static TrainerAvailability window(Trainer t, String start, String end) {
        TrainerAvailability a = new TrainerAvailability();
        a.setAvailabilityId(1L);
        a.setTrainer(t);
        a.setDayOfWeek(DayOfWeek.MONDAY);
        a.setStartTime(LocalTime.parse(start));
        a.setEndTime(LocalTime.parse(end));
        return a;
    }
}
