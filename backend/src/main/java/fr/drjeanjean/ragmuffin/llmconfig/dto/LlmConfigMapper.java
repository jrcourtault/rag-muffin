package fr.drjeanjean.ragmuffin.llmconfig.dto;

import fr.drjeanjean.ragmuffin.infra.llm.dto.LlmConfigDto;
import fr.drjeanjean.ragmuffin.llmconfig.LlmConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface LlmConfigMapper {

    LlmConfigMapper INSTANCE = Mappers.getMapper(LlmConfigMapper.class);

    @Mapping(target = "apiKeyConfigured", expression = "java(llmConfig.getApiKey() != null && !llmConfig.getApiKey().isBlank())")
    LlmConfigResponse toResponse(LlmConfig llmConfig);

    LlmConfigDto toDto(LlmConfig llmConfig);
}
