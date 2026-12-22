package umastar.service.impl;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import umastar.dto.request.CreateRegulationRequest;
import umastar.dto.request.UpdateRegulationRequest;
import umastar.dto.response.PageResponse;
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
import umastar.service.RegulationService;
import umastar.util.InputNormalizer;
import umastar.util.PageableFactory;
import umastar.util.SqlLike;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class RegulationServiceImpl implements RegulationService {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("createdAt", "effectiveDate", "quarantineDays", "requirementType");

    private final RegulationRepository regulationRepository;
    private final CountryRepository countryRepository;
    private final CityRepository cityRepository;
    private final UserRepository userRepository;
    private final RegulationMapper regulationMapper;

    public RegulationServiceImpl(RegulationRepository regulationRepository,
                                 CountryRepository countryRepository,
                                 CityRepository cityRepository,
                                 UserRepository userRepository,
                                 RegulationMapper regulationMapper) {
        this.regulationRepository = regulationRepository;
        this.countryRepository = countryRepository;
        this.cityRepository = cityRepository;
        this.userRepository = userRepository;
        this.regulationMapper = regulationMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RegulationResponse> searchRegulations(Role viewerRole, UUID countryId, UUID cityId,
                                                              RequirementType requirementType, Boolean active,
                                                              String keyword, Integer page, Integer size, String sort) {
        Boolean effectiveActive = viewerRole == Role.CUSTOMER ? Boolean.TRUE : active;
        Pageable pageable = PageableFactory.of(
                page, size, sort, ALLOWED_SORT_FIELDS, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Regulation> result = regulationRepository.findAll(
                buildSearchSpec(countryId, cityId, requirementType, effectiveActive, keyword), pageable);
        return PageResponse.from(result, regulationMapper::toRegulationResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public RegulationResponse getRegulation(Role viewerRole, UUID regulationId) {
        Regulation regulation = findRegulationOrThrow(regulationId);
        if (viewerRole == Role.CUSTOMER && !regulation.isActive()) {
            throw new AppException(ErrorCode.REGULATION_NOT_FOUND);
        }
        return regulationMapper.toRegulationResponse(regulation);
    }

    /**
     * Các kiểm tra rẻ chạy trước (loại giấy tờ), sau đó quốc gia và thành phố. Quốc gia có thể đang bị vô hiệu hóa
     * (để chuẩn bị quy định trước); thành phố, nếu có, phải thuộc đúng quốc gia đã chọn.
     */
    @Override
    @Transactional
    public RegulationResponse createRegulation(UUID actorId, CreateRegulationRequest request) {
        requireDocTypes(request.requiredDocTypes());
        Country country = findCountryOrThrow(request.countryId());
        City city = resolveCity(country, request.cityId());

        Regulation saved = regulationRepository.saveAndFlush(
                regulationMapper.toNewRegulation(request, country, city, actorReference(actorId)));
        return regulationMapper.toRegulationResponse(saved);
    }

    @Override
    @Transactional
    public RegulationResponse updateRegulation(UUID actorId, UUID regulationId, UpdateRegulationRequest request) {
        Regulation regulation = findRegulationOrThrow(regulationId);
        requireDocTypes(request.requiredDocTypes());
        Country country = findCountryOrThrow(request.countryId());
        City city = resolveCity(country, request.cityId());

        regulationMapper.updateRegulation(regulation, request, country, city, actorReference(actorId));
        return regulationMapper.toRegulationResponse(regulationRepository.saveAndFlush(regulation));
    }

    @Override
    @Transactional
    public void deactivateRegulation(UUID actorId, UUID regulationId) {
        Regulation regulation = findRegulationOrThrow(regulationId);
        regulation.setActive(false);
        regulation.setUpdatedBy(actorReference(actorId));
        regulationRepository.save(regulation);
    }

    private static void requireDocTypes(Set<DocType> requiredDocTypes) {
        if (requiredDocTypes == null || requiredDocTypes.isEmpty()) {
            throw new AppException(ErrorCode.REGULATION_DOCS_REQUIRED);
        }
    }

    private Regulation findRegulationOrThrow(UUID regulationId) {
        return regulationRepository.findById(regulationId)
                .orElseThrow(() -> new AppException(ErrorCode.REGULATION_NOT_FOUND));
    }

    private Country findCountryOrThrow(UUID countryId) {
        return countryRepository.findById(countryId)
                .orElseThrow(() -> new AppException(ErrorCode.COUNTRY_NOT_FOUND));
    }

    /** Thành phố là tùy chọn (null = áp dụng toàn quốc); nếu có thì phải tồn tại và thuộc đúng quốc gia. */
    private City resolveCity(Country country, UUID cityId) {
        if (cityId == null) {
            return null;
        }
        City city = cityRepository.findById(cityId)
                .orElseThrow(() -> new AppException(ErrorCode.CITY_NOT_FOUND));
        if (!city.getCountry().getId().equals(country.getId())) {
            throw new AppException(ErrorCode.CITY_NOT_IN_COUNTRY);
        }
        return city;
    }

    private User actorReference(UUID actorId) {
        return userRepository.getReferenceById(actorId);
    }

    private static Specification<Regulation> buildSearchSpec(UUID countryId, UUID cityId,
                                                             RequirementType requirementType,
                                                             Boolean active, String keyword) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (countryId != null) {
                predicates.add(cb.equal(root.get("country").get("id"), countryId));
            }
            if (cityId != null) {
                predicates.add(cb.equal(root.get("city").get("id"), cityId));
            }
            if (requirementType != null) {
                predicates.add(cb.equal(root.get("requirementType"), requirementType));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            String cleanKeyword = InputNormalizer.blankToNull(keyword);
            if (cleanKeyword != null) {
                String pattern = SqlLike.contains(cleanKeyword);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("checkpointName")), pattern, SqlLike.ESCAPE),
                        cb.like(cb.lower(root.get("description")), pattern, SqlLike.ESCAPE)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
