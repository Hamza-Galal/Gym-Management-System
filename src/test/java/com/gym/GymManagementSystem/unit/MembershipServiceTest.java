package com.gym.GymManagementSystem.unit;

import com.gym.GymManagementSystem.DTO.Request.*;
import com.gym.GymManagementSystem.Exception.*;
import com.gym.GymManagementSystem.Model.*;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Repository.*;
import com.gym.GymManagementSystem.Service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static com.gym.GymManagementSystem.unit.TestData.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MembershipServiceTest {

    @Mock MembershipRepository memberships;
    @Mock MembershipPlanRepository plans;
    @Mock MemberRepository members;

    MembershipService service;
    final Member member = TestData.member(1, 10);
    final MembershipPlan plan = new MembershipPlan();
    final LocalDate today = NOW.toLocalDate();

    @BeforeEach
    void setUp() {
        service = new MembershipService(memberships, plans, members, CLOCK);
        plan.setId(3L);
        plan.setName("Monthly");
        plan.setPrice(new BigDecimal("500.00"));
        plan.setDurationDays(30);
        lenient().when(members.findByIdForUpdate(1L)).thenReturn(Optional.of(member));
        lenient().when(plans.findById(3L)).thenReturn(Optional.of(plan));
    }

    private PurchaseMemberShipRequest request(LocalDate start) {
        PurchaseMemberShipRequest r = new PurchaseMemberShipRequest();
        r.setPlanId(3L);
        r.setStartDate(start);
        return r;
    }

    @Test
    void purchaseDefaultsToTodayAndCalculatesEndDate() {
        when(memberships.save(any())).thenAnswer(i -> i.getArgument(0));

        var response = service.purchase(1L, request(null), member.getUser());

        assertThat(response.getStartDate()).isEqualTo(today);
        assertThat(response.getEndDate()).isEqualTo(today.plusDays(29));
        assertThat(response.getPricePaid()).isEqualByComparingTo("500");
        assertThat(response.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void futurePurchaseIsUpcoming() {
        when(memberships.save(any())).thenAnswer(i -> i.getArgument(0));

        var response = service.purchase(1L, request(today.plusDays(5)), member.getUser());

        assertThat(response.getStatus()).isEqualTo("UPCOMING");
    }

    @Test
    void pastStartDateIsRejected() {
        assertThatThrownBy(() -> service.purchase(1L, request(today.minusDays(1)), member.getUser()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void archivedPlanIsRejected() {
        plan.setActive(false);

        assertThatThrownBy(() -> service.purchase(1L, request(null), member.getUser()))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void overlappingMembershipIsRejected() {
        when(memberships.existsOverlapping(1L, today, today.plusDays(29))).thenReturn(true);

        assertThatThrownBy(() -> service.purchase(1L, request(null), member.getUser()))
                .isInstanceOf(MembershipOverlapException.class);
        verify(memberships, never()).save(any());
    }

    @Test
    void cannotPurchaseForAnotherMember() {
        assertThatThrownBy(() -> service.purchase(1L, request(null), user(99, Role.MEMBER)))
                .isInstanceOf(ResourceAccessDeniedException.class);
    }

    @Test
    void duplicatePlanNameIsRejected() {
        CreatePlanRequest r = new CreatePlanRequest();
        r.setName(" Monthly ");
        when(plans.existsByNameIgnoreCase("Monthly")).thenReturn(true);

        assertThatThrownBy(() -> new MembershipPlanService(plans).create(r))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void membersOnlySeeActivePlans() {
        when(plans.findByActiveTrue()).thenReturn(List.of(plan));

        assertThat(new MembershipPlanService(plans).getAll(member.getUser())).hasSize(1);
        verify(plans, never()).findAll();
    }

    @Test
    void archiveDeactivatesPlan() {
        assertThat(new MembershipPlanService(plans).archive(3L).isActive()).isFalse();
    }
}