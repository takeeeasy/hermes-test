package com.example.macroai.market_data.application;

import static com.example.macroai.market_data.domain.service.ValueNormalizer.normalize;

import com.example.macroai.common.InvalidParameterException;
import com.example.macroai.common.ResourceNotFoundException;
import com.example.macroai.market_data.domain.model.IndicatorLatest;
import com.example.macroai.market_data.domain.model.IndicatorMaster;
import com.example.macroai.market_data.domain.model.IndicatorSeries;
import com.example.macroai.market_data.domain.repository.IndicatorLatestRepository;
import com.example.macroai.market_data.domain.repository.IndicatorMasterRepository;
import com.example.macroai.market_data.domain.repository.IndicatorSeriesRepository;
import com.example.macroai.market_data.domain.service.PeriodRange;
import com.example.macroai.market_data.domain.service.SeriesInterval;
import com.example.macroai.market_data.web.dto.DashboardGroupResponse;
import com.example.macroai.market_data.web.dto.DashboardIndicatorResponse;
import com.example.macroai.market_data.web.dto.DashboardOverviewResponse;
import com.example.macroai.market_data.web.dto.IndicatorDetailResponse;
import com.example.macroai.market_data.web.dto.IndicatorLatestResponse;
import com.example.macroai.market_data.web.dto.IndicatorListResponse;
import com.example.macroai.market_data.web.dto.IndicatorListItemResponse;
import com.example.macroai.market_data.web.dto.IndicatorSeriesResponse;
import com.example.macroai.market_data.web.dto.IndicatorSummaryItemResponse;
import com.example.macroai.market_data.web.dto.LatestSummaryResponse;
import com.example.macroai.market_data.web.dto.PageMeta;
import com.example.macroai.market_data.web.dto.SeriesPointResponse;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Map<String, String> GROUP_NAMES = Map.of(
        "RATE_MONEY", "금리/통화",
        "FX_COMMODITY", "환율/원자재",
        "MACRO", "거시경제 지표");
    private static final List<String> GROUP_ORDER = List.of("RATE_MONEY", "FX_COMMODITY", "MACRO");
    private static final Sort MASTER_SORT = Sort.by("groupCode").ascending()
        .and(Sort.by("displayOrder").ascending())
        .and(Sort.by("code").ascending());

    private final IndicatorMasterRepository masterRepository;
    private final IndicatorSeriesRepository seriesRepository;
    private final IndicatorLatestRepository latestRepository;

    public DashboardService(IndicatorMasterRepository masterRepository,
                            IndicatorSeriesRepository seriesRepository,
                            IndicatorLatestRepository latestRepository) {
        this.masterRepository = masterRepository;
        this.seriesRepository = seriesRepository;
        this.latestRepository = latestRepository;
    }

    public PagedResult<IndicatorListResponse> getIndicators(String group, String keyword, int page, int size) {
        validatePaging(page, size);
        Page<IndicatorMaster> result = masterRepository.search(
            emptyToNull(group), emptyToNull(keyword), PageRequest.of(page - 1, size, MASTER_SORT));
        List<String> codes = result.getContent().stream().map(IndicatorMaster::getCode).toList();
        Map<String, IndicatorLatest> latestByCode = latestRepository.findByIndicatorCodeIn(codes).stream()
            .collect(Collectors.toMap(IndicatorLatest::getIndicatorCode, Function.identity()));
        List<IndicatorListItemResponse> items = result.getContent().stream()
            .map(master -> new IndicatorListItemResponse(
                master.getCode(),
                master.getName(),
                master.getGroupCode(),
                master.getUnit(),
                master.getSourceCode(),
                master.isDerived(),
                master.getDescription(),
                master.getDisplayOrder(),
                toLatestResponse(latestByCode.get(master.getCode()))))
            .toList();
        return new PagedResult<>(new IndicatorListResponse(items), PageMeta.of(result));
    }

    public IndicatorDetailResponse getIndicatorDetail(String code) {
        IndicatorMaster master = requireIndicator(code);
        IndicatorLatest latest = latestRepository.findByIndicatorCode(code).orElse(null);
        return new IndicatorDetailResponse(
            master.getCode(),
            master.getName(),
            master.getGroupCode(),
            master.getUnit(),
            master.getSourceCode(),
            master.getSeriesRef(),
            master.isDerived(),
            master.getDescription(),
            toLatestResponse(latest));
    }

    public IndicatorSeriesResponse getIndicatorSeries(String code, String range, String from, String to,
                                                      String interval) {
        IndicatorMaster master = requireIndicator(code);
        PeriodRange periodRange = PeriodRange.fromCode(range);
        SeriesInterval seriesInterval = SeriesInterval.fromCode(interval);

        OffsetDateTime end;
        OffsetDateTime start;
        String rangeLabel;
        if (from != null || to != null) {
            end = to != null ? parseTimestamp(to, "to") : resolveAnchorEnd(code);
            start = from != null ? parseTimestamp(from, "from") : end.minus(periodRange.getPeriod());
            rangeLabel = "CUSTOM";
        } else {
            end = resolveAnchorEnd(code);
            start = end.minus(periodRange.getPeriod());
            rangeLabel = periodRange.getCode();
        }

        List<IndicatorSeries> points = seriesRepository
            .findByIndicatorCodeAndObservedAtBetweenOrderByObservedAtAsc(code, start, end);
        List<SeriesPointResponse> pointResponses = aggregate(points, seriesInterval).stream()
            .map(this::toSeriesPointResponse)
            .toList();
        return new IndicatorSeriesResponse(
            master.getCode(), master.getName(), master.getUnit(), rangeLabel, pointResponses);
    }

    public LatestSummaryResponse getLatestIndicators() {
        List<IndicatorMaster> masters = masterRepository.findByActiveTrueOrderByGroupCodeAscDisplayOrderAscCodeAsc();
        Map<String, IndicatorLatest> latestByCode = latestRepository
            .findByIndicatorCodeIn(masters.stream().map(IndicatorMaster::getCode).toList()).stream()
            .collect(Collectors.toMap(IndicatorLatest::getIndicatorCode, Function.identity()));
        List<IndicatorSummaryItemResponse> items = new ArrayList<>();
        for (IndicatorMaster master : masters) {
            IndicatorLatest latest = latestByCode.get(master.getCode());
            if (latest == null) {
                continue;
            }
            items.add(new IndicatorSummaryItemResponse(
                master.getCode(),
                master.getName(),
                master.getGroupCode(),
                master.getUnit(),
                normalize(latest.getLatestValue()),
                latest.getLatestObservedAt(),
                normalize(latest.getPrevValue()),
                normalize(latest.getChange()),
                normalize(latest.getChangePct()),
                normalize(latest.getChange1m()),
                normalize(latest.getChange3m()),
                normalize(latest.getChange6m()),
                normalize(latest.getChange1y()),
                normalize(latest.getChange5y())));
        }
        return new LatestSummaryResponse(OffsetDateTime.now(ZoneOffset.UTC), items);
    }

    public DashboardOverviewResponse getDashboardOverview() {
        List<IndicatorMaster> masters = masterRepository.findByActiveTrueOrderByGroupCodeAscDisplayOrderAscCodeAsc();
        Map<String, IndicatorLatest> latestByCode = latestRepository
            .findByIndicatorCodeIn(masters.stream().map(IndicatorMaster::getCode).toList()).stream()
            .collect(Collectors.toMap(IndicatorLatest::getIndicatorCode, Function.identity()));
        List<DashboardGroupResponse> groups = new ArrayList<>();
        for (String groupCode : GROUP_ORDER) {
            List<DashboardIndicatorResponse> indicators = masters.stream()
                .filter(master -> groupCode.equals(master.getGroupCode()))
                .map(master -> toDashboardIndicator(master, latestByCode.get(master.getCode())))
                .filter(Objects::nonNull)
                .toList();
            if (!indicators.isEmpty()) {
                groups.add(new DashboardGroupResponse(groupCode, GROUP_NAMES.getOrDefault(groupCode, groupCode), indicators));
            }
        }
        return new DashboardOverviewResponse(OffsetDateTime.now(ZoneOffset.UTC), groups);
    }

    private IndicatorMaster requireIndicator(String code) {        return masterRepository.findByCode(code).orElseThrow(() ->
            new ResourceNotFoundException("지표를 찾을 수 없습니다.", "code", code + " 는 존재하지 않는 지표 코드입니다."));
    }

    private OffsetDateTime resolveAnchorEnd(String code) {
        OffsetDateTime cached = latestRepository.findByIndicatorCode(code)
            .map(IndicatorLatest::getLatestObservedAt).orElse(null);
        if (cached != null) {
            return cached;
        }
        return seriesRepository.findMaxObservedAt(code)
            .orElseGet(() -> OffsetDateTime.now(ZoneOffset.UTC));
    }

    private OffsetDateTime parseTimestamp(String value, String field) {
        try {
            return OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        } catch (DateTimeParseException offsetException) {
            try {
                return OffsetDateTime.of(LocalDate.parse(value).atStartOfDay(), ZoneOffset.UTC);
            } catch (DateTimeParseException dateException) {
                throw new InvalidParameterException(
                    "요청 파라미터가 유효하지 않습니다.", field, "ISO 8601 형식(yyyy-MM-dd 또는 yyyy-MM-dd'T'HH:mm:ssZ)이어야 합니다.");
            }
        }
    }

    private List<IndicatorSeries> aggregate(List<IndicatorSeries> points, SeriesInterval interval) {
        if (interval == SeriesInterval.DAILY || points.isEmpty()) {
            return points;
        }
        Map<String, IndicatorSeries> grouped = new LinkedHashMap<>();
        for (IndicatorSeries point : points) {
            grouped.put(bucketKey(point.getObservedAt(), interval), point);
        }
        return new ArrayList<>(grouped.values());
    }

    private String bucketKey(OffsetDateTime observedAt, SeriesInterval interval) {
        LocalDate date = observedAt.withOffsetSameInstant(ZoneOffset.UTC).toLocalDate();
        if (interval == SeriesInterval.WEEKLY) {
            return date.get(IsoFields.WEEK_BASED_YEAR) + "-"
                + String.format("%02d", date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
        }
        return date.getYear() + "-" + String.format("%02d", date.getMonthValue());
    }

    private SeriesPointResponse toSeriesPointResponse(IndicatorSeries series) {
        return new SeriesPointResponse(
            series.getObservedAt(),
            normalize(series.getValue()),
            normalize(series.getPrevValue()),
            normalize(series.getChange()),
            normalize(series.getChangePct()));
    }

    private DashboardIndicatorResponse toDashboardIndicator(IndicatorMaster master, IndicatorLatest latest) {
        if (latest == null) {
            return null;
        }
        return new DashboardIndicatorResponse(
            master.getCode(),
            master.getName(),
            master.getUnit(),
            normalize(latest.getLatestValue()),
            latest.getLatestObservedAt(),
            normalize(latest.getPrevValue()),
            normalize(latest.getChange()),
            normalize(latest.getChangePct()));
    }

    private IndicatorLatestResponse toLatestResponse(IndicatorLatest latest) {
        if (latest == null) {
            return null;
        }
        return new IndicatorLatestResponse(
            normalize(latest.getLatestValue()),
            latest.getLatestObservedAt(),
            normalize(latest.getPrevValue()),
            normalize(latest.getChange()),
            normalize(latest.getChangePct()),
            normalize(latest.getChange1m()),
            normalize(latest.getChange3m()),
            normalize(latest.getChange6m()),
            normalize(latest.getChange1y()),
            normalize(latest.getChange5y()));
    }

    private void validatePaging(int page, int size) {
        if (page < 1) {
            throw new InvalidParameterException("요청 파라미터가 유효하지 않습니다.", "page", "page는 1 이상이어야 합니다.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidParameterException("요청 파라미터가 유효하지 않습니다.", "size", "size는 1 이상 100 이하이어야 합니다.");
        }
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
