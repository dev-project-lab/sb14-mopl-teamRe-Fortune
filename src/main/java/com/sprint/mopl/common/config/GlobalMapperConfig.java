package com.sprint.mopl.common.config;

import org.mapstruct.MapperConfig;
import org.mapstruct.ReportingPolicy;

@MapperConfig(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.ERROR, // 누락된 대상 필드 조기 감지
    unmappedSourcePolicy = ReportingPolicy.IGNORE
)
public interface GlobalMapperConfig {
}
