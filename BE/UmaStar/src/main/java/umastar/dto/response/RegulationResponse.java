package umastar.dto.response;

import umastar.enums.DocType;
import umastar.enums.RequirementType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/** Thông tin quy định kiểm dịch. {@code cityId/cityName} là null khi quy định áp dụng toàn quốc. */
public record RegulationResponse(
        UUID id,
        UUID countryId,
        String countryName,
        String countryIsoCode,
        UUID cityId,
        String cityName,
        String checkpointName,
        RequirementType requirementType,
        String description,
        Set<DocType> requiredDocTypes,
        Integer quarantineDays,
        LocalDate effectiveDate,
        boolean active,
        UUID updatedById,
        String updatedByName,
        Instant createdAt,
        Instant updatedAt) {
}
