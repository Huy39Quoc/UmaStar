package umastar.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import umastar.dto.request.CreateRegulationRequest;
import umastar.dto.request.UpdateRegulationRequest;
import umastar.dto.response.RegulationResponse;
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Regulation;
import umastar.entity.User;
import umastar.enums.DocType;
import umastar.enums.RequirementType;
import umastar.enums.Role;
import umastar.exception.AppException;
import umastar.exception.ErrorCode;
import umastar.mapper.RegulationMapper;
import umastar.repository.CityRepository;
import umastar.repository.CountryRepository;
import umastar.repository.RegulationRepository;
import umastar.repository.UserRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegulationServiceImplTest {

    @Mock
    private RegulationRepository regulationRepository;

    @Mock
    private CountryRepository countryRepository;

    @Mock
    private CityRepository cityRepository;

    @Mock
    private UserRepository userRepository;

    private RegulationServiceImpl service() {
        return new RegulationServiceImpl(
                regulationRepository, countryRepository, cityRepository, userRepository, new RegulationMapper());
    }

    @Test
    void createRegulationRejectsEmptyDocTypesAndMismatchedCity() {
        UUID actorId = UUID.randomUUID();
        UUID jpId = UUID.randomUUID();
        UUID vnId = UUID.randomUUID();
        UUID hanoiId = UUID.randomUUID();

        AppException emptyDocs = assertThrows(AppException.class, () -> service().createRegulation(actorId,
                new CreateRegulationRequest(jpId, null, "Narita", RequirementType.QUARANTINE,
                        "Desc", Set.of(), 14, LocalDate.of(2026, 12, 1))));
        assertEquals(ErrorCode.REGULATION_DOCS_REQUIRED, emptyDocs.getErrorCode());
        verifyNoInteractions(countryRepository, cityRepository, regulationRepository);

        Country jp = country(jpId, "JP", "Japan");
        Country vn = country(vnId, "VN", "Vietnam");
        City hanoi = city(hanoiId, vn, "Hanoi");

        when(countryRepository.findById(jpId)).thenReturn(Optional.of(jp));
        when(cityRepository.findById(hanoiId)).thenReturn(Optional.of(hanoi));

        AppException mismatch = assertThrows(AppException.class, () -> service().createRegulation(actorId,
                new CreateRegulationRequest(jpId, hanoiId, "Narita", RequirementType.CUSTOMS,
                        "Desc", Set.of(DocType.IMPORT_PERMIT), 0, null)));
        assertEquals(ErrorCode.CITY_NOT_IN_COUNTRY, mismatch.getErrorCode());
        verify(regulationRepository, never()).saveAndFlush(any());
    }

    @Test
    void createUpdateAndDeactivateRegulationSuccess() {
        UUID actorId = UUID.randomUUID();
        UUID regId = UUID.randomUUID();
        UUID jpId = UUID.randomUUID();

        User specialist = new User();
        specialist.setId(actorId);
        specialist.setFullName("Chuyên viên A");
        Country jp = country(jpId, "JP", "Japan");

        when(countryRepository.findById(jpId)).thenReturn(Optional.of(jp));
        when(userRepository.getReferenceById(actorId)).thenReturn(specialist);
        when(regulationRepository.saveAndFlush(any(Regulation.class))).thenAnswer(inv -> {
            Regulation r = inv.getArgument(0);
            if (r.getId() == null) {
                r.setId(regId);
            }
            return r;
        });

        RegulationResponse created = service().createRegulation(actorId,
                new CreateRegulationRequest(jpId, null, "  Toàn quốc  ", RequirementType.QUARANTINE,
                        "Cách ly 14 ngày", Set.of(DocType.IMPORT_PERMIT, DocType.HEALTH_CERT), 14, LocalDate.of(2026, 12, 1)));

        assertEquals(regId, created.id());
        assertNull(created.cityId());
        assertEquals("Toàn quốc", created.checkpointName());
        assertTrue(created.active());
        assertEquals(actorId, created.updatedById());
        assertEquals("Chuyên viên A", created.updatedByName());

        Regulation stored = new Regulation();
        stored.setId(regId);
        stored.setCountry(jp);
        stored.setActive(false);
        when(regulationRepository.findById(regId)).thenReturn(Optional.of(stored));

        RegulationResponse reactivated = service().updateRegulation(actorId, regId,
                new UpdateRegulationRequest(jpId, null, "Narita Airport", RequirementType.HEALTH,
                        "Cập nhật", Set.of(DocType.VACCINATION_CERT), 7, LocalDate.of(2027, 1, 1), true));
        assertTrue(reactivated.active());
        assertEquals(7, reactivated.quarantineDays());

        service().deactivateRegulation(actorId, regId);
        assertFalse(stored.isActive());
        verify(regulationRepository).save(stored);

        // Specialist va Manager xem duoc quy dinh da vo hieu hoa; Customer nhan 404
        assertFalse(service().getRegulation(Role.TRANSPORT_SPECIALIST, regId).active());
        assertFalse(service().getRegulation(Role.LOGISTICS_MANAGER, regId).active());
        AppException hiddenFromCustomer = assertThrows(AppException.class,
                () -> service().getRegulation(Role.CUSTOMER, regId));
        assertEquals(ErrorCode.REGULATION_NOT_FOUND, hiddenFromCustomer.getErrorCode());
    }

    private static Country country(UUID id, String iso, String name) {
        Country c = new Country();
        c.setId(id);
        c.setIsoCode(iso);
        c.setName(name);
        return c;
    }

    private static City city(UUID id, Country country, String name) {
        City city = new City();
        city.setId(id);
        city.setCountry(country);
        city.setName(name);
        city.setTimezone("UTC");
        return city;
    }
}

