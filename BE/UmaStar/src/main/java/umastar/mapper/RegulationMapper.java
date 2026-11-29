package umastar.mapper;

import org.springframework.stereotype.Component;
import umastar.dto.request.CreateRegulationRequest;
import umastar.dto.request.UpdateRegulationRequest;
import umastar.dto.response.RegulationResponse;
import umastar.entity.City;
import umastar.entity.Country;
import umastar.entity.Regulation;
import umastar.entity.User;
import umastar.enums.DocType;
import umastar.util.EnumSets;

import java.util.HashSet;

/** Chuyển đổi Entity ↔ DTO cho quy định kiểm dịch. */
@Component
public class RegulationMapper {

    public RegulationResponse toRegulationResponse(Regulation regulation) {
        Country country = regulation.getCountry();
        City city = regulation.getCity();
        User updatedBy = regulation.getUpdatedBy();
        return new RegulationResponse(
                regulation.getId(),
                country.getId(),
                country.getName(),
                country.getIsoCode(),
                city == null ? null : city.getId(),
                city == null ? null : city.getName(),
                regulation.getCheckpointName(),
                regulation.getRequirementType(),
                regulation.getDescription(),
                EnumSets.copyOf(regulation.getRequiredDocTypes(), DocType.class),
                regulation.getQuarantineDays(),
                regulation.getEffectiveDate(),
                regulation.isActive(),
                updatedBy == null ? null : updatedBy.getId(),
                updatedBy == null ? null : updatedBy.getFullName(),
                regulation.getCreatedAt(),
                regulation.getUpdatedAt()
        );
    }

    /** Quy định mới luôn ở trạng thái hiệu lực. */
    public Regulation toNewRegulation(CreateRegulationRequest request, Country country, City city, User actor) {
        Regulation regulation = new Regulation();
        regulation.setCountry(country);
        regulation.setCity(city);
        regulation.setCheckpointName(request.checkpointName());
        regulation.setRequirementType(request.requirementType());
        regulation.setDescription(request.description());
        regulation.setRequiredDocTypes(new HashSet<>(request.requiredDocTypes()));
        regulation.setQuarantineDays(request.quarantineDays());
        regulation.setEffectiveDate(request.effectiveDate());
        regulation.setActive(true);
        regulation.setUpdatedBy(actor);
        return regulation;
    }

    public void updateRegulation(Regulation regulation, UpdateRegulationRequest request,
                                 Country country, City city, User actor) {
        regulation.setCountry(country);
        regulation.setCity(city);
        regulation.setCheckpointName(request.checkpointName());
        regulation.setRequirementType(request.requirementType());
        regulation.setDescription(request.description());
        regulation.setRequiredDocTypes(new HashSet<>(request.requiredDocTypes()));
        regulation.setQuarantineDays(request.quarantineDays());
        regulation.setEffectiveDate(request.effectiveDate());
        regulation.setActive(request.active());
        regulation.setUpdatedBy(actor);
    }
}
