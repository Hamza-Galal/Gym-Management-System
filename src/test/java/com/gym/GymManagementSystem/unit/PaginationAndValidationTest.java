package com.gym.GymManagementSystem.unit;

import com.gym.GymManagementSystem.DTO.Request.*;
import com.gym.GymManagementSystem.Exception.ValidationException;
import com.gym.GymManagementSystem.Pagination.*;
import jakarta.validation.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;

class PaginationAndValidationTest {

    private PaginationValidator validator() {
        PaginationValidator v = new PaginationValidator();
        ReflectionTestUtils.setField(v, "defaultSize", 10);
        ReflectionTestUtils.setField(v, "maxSize", 100);
        return v;
    }

    @Test
    void defaultsAreApplied() {
        assertThat(validator().validate(null, null)).isEqualTo(new PaginationParams(0, 10));
    }

    @ParameterizedTest
    @CsvSource({"-1,10", "0,0", "0,101"})
    void invalidPagingIsRejected(int page, int size) {
        assertThatThrownBy(() -> validator().validate(page, size))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void searchWildcardsAreEscaped() {
        assertThat(SearchText.containsPattern(" 50%_! ")).isEqualTo("%50!%!_!!%");
    }

    @Test
    void sortIsMappedToAllowedProperties() {
        Sort sort = SortParams.parse("name,desc", SortWhiteLists.MEMBERS, Sort.by("id"));

        assertThat(sort).extracting(Sort.Order::getProperty)
                .containsExactly("user.firstName", "user.lastName", "id");
        assertThat(sort.getOrderFor("user.firstName").isDescending()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"password", "name,up", "name,asc,x"})
    void invalidSortIsRejected(String raw) {
        assertThatThrownBy(() -> SortParams.parse(raw, SortWhiteLists.MEMBERS, Sort.by("id")))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void dtoConstraintsAreEnforced() {
        CreateMemberRequest member = new CreateMemberRequest();
        member.setPhoneNumber("12345");
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            var v = factory.getValidator();

            assertThat(v.validate(member))
                    .extracting(x -> x.getPropertyPath().toString())
                    .contains("firstName", "lastName", "email", "password",
                              "phoneNumber", "gender", "dateOfBirth");
            assertThat(v.validate(new CreatePrescriptionRequest())).hasSize(1);
        }
    }
}